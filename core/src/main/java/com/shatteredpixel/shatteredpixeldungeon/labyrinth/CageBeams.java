/*
 * Pixel Dungeon
 * Copyright (C) 2012-2015 Oleg Dolya
 *
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
 * Labyrinth PD, a fork of Shattered Pixel Dungeon
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 *
 * This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 * GNU General Public License for more details.
 *
 * You should have received a copy of the GNU General Public License
 * along with this program.  If not, see <http://www.gnu.org/licenses/>
 */
package com.shatteredpixel.shatteredpixeldungeon.labyrinth;

import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Blindness;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob;
import com.shatteredpixel.shatteredpixeldungeon.effects.Beam;
import com.shatteredpixel.shatteredpixeldungeon.effects.CellEmitter;
import com.shatteredpixel.shatteredpixeldungeon.effects.Flare;
import com.shatteredpixel.shatteredpixeldungeon.effects.Speck;
import com.shatteredpixel.shatteredpixeldungeon.effects.TargetedCell;
import com.shatteredpixel.shatteredpixeldungeon.effects.particles.ShadowParticle;
import com.shatteredpixel.shatteredpixeldungeon.levels.Level;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.sprites.CharSprite;
import com.shatteredpixel.shatteredpixeldungeon.tiles.DungeonTilemap;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;
import com.watabou.noosa.audio.Sample;
import com.watabou.utils.PointF;
import com.watabou.utils.Random;

//The glue of the caged mother (phase one): what a broken seal does, and her corrupted beam (the warning, the
//ray and the hit). The rules are in CageRules and BeamClock; MotherBehaviour owns one CageBeams and calls turn() on every turn
//she spends caged. Slices 3 and 4 of the plan add the other two uses of the beam here.
class CageBeams {

	private static final int LAIR = 1;
	//The glow of a beam's warning (violet: the beam is drawn in additive light, so a dark colour would not show).
	private static final int BEAM_COLOR = 0x9944FF;
	//Every this many cells along the ray a puff of curse rises.
	private static final int PUFF_EVERY = 2;
	//Light motes on the safe tile of the area beam.
	private static final int SAFE_SPARKLES = 3;

	//Which uses have been told in the log this load (one bit per Use), so the log is not a wall of the same line.
	private int told;
	//Where the area beam was aimed (the hero's cell) and its safe tile; not saved (a reload drops a pending beam anyway).
	private int aim = -1;
	private int safeCell = -1;

	// ---- the seals ----

	//Phase one, caged: the lit seal broke. A beam of light flies to her and lashes her one chunk, a cage bar goes out, and any
	//beam she had told is cancelled. The new curse set and the next light follow once the lash has been felt (MotherBehaviour).
	static void onSealBroken( MotherSeal seal ) {
		SacredBeast mother = DrownedShrine.mother();
		MotherBehaviour behaviour = mother == null ? null : mother.motherBehaviour();
		if (behaviour == null || behaviour.awake()) return;
		behaviour.cancelBeam( mother );
		if (mother.sprite != null && mother.sprite.parent != null) {
			mother.sprite.parent.add( new Beam.LightRay( DungeonTilemap.raisedTileCenterToWorld( seal.pos ), mother.sprite.center() ) );
			final CharSprite hers = mother.sprite;
			Runnable flare = () -> { if (hers.parent != null) new Flare( 6, 32 ).color( 0xFFFFCC, true ).show( hers, 2f ); };
			//the seal's orb flies to her first and the flare goes off when it arrives
			if (seal.sprite instanceof SealSprite) ( (SealSprite) seal.sprite ).flyTo( hers.center(), flare );
			else flare.run();
		}
		GLog.p( Messages.get( CageBeams.class, "seal_breaks" ) );
		behaviour.lash( mother );
	}

	//The seals now on the level.
	private static java.util.List<MotherSeal> seals() {
		java.util.ArrayList<MotherSeal> seals = new java.util.ArrayList<>();
		for (Mob mob : Dungeon.level.mobs) {
			if (mob instanceof MotherSeal) seals.add( (MotherSeal) mob );
		}
		return seals;
	}

	//Her cage opens for good: whatever seals are left go.
	static void clearSeals() {
		for (MotherSeal seal : seals()) {
			seal.destroy();
			if (seal.sprite != null) seal.sprite.killAndErase();
		}
	}

	//The light has moved on: each seal takes the side that matches it.
	static void refreshSeals() {
		for (MotherSeal seal : seals()) seal.refresh();
	}

	//The first set of hidden curse tiles was laid (DrownedShrine.layCurse): her beam waits until its flash is over.
	static void onCurseLaid( int set ) {
		SacredBeast mother = DrownedShrine.mother();
		MotherBehaviour behaviour = mother == null ? null : mother.motherBehaviour();
		if (set == 0 && behaviour != null) behaviour.beamClock().afterFirstCurse();
	}

	//The damage source of a seal's lash.
	static class HolyLash {
	}

	// ---- the corrupted beam ----

	//The beam's picture: the Cleric's Sunray in violet.
	static class CorruptRay extends Beam.SunRay {

		CorruptRay( PointF from, PointF to ) {
			super( from, to );
			tint( 0.6f, 0.25f, 1f, 1f );
		}
	}

	//The damage source of the beam.
	static class CorruptBeam implements Hero.Doom {

		@Override
		public void onDeath() {
			Dungeon.fail( this );
			GLog.n( Messages.get( this, "ondeath" ) );
		}
	}

	//One turn of her beam while she is caged: a told beam lands when its time has come; otherwise the quiet turns count down
	//and, when the clock is ready, the hero is looked at: held on a hidden curse tile (HELD), at the lit seal (AREA) or walking
	//toward it (BLOCK). CageRules.chooseUse decides; the cells are chosen now and stored with the warning.
	void turn( SacredBeast mother, BeamClock clock ) {
		Hero hero = Dungeon.hero;
		if (hero == null || !hero.isAlive()) {
			clock.tick();
			return;
		}
		float now = Actor.now();
		if (clock.dueToLand( now )) {
			land( mother, clock, hero );
			return;
		}
		if (clock.pending()) return;
		clock.tick();
		PoolState pool = DrownedShrine.pool();
		if (pool == null || !clock.ready()) return;
		Level level = Dungeon.level;
		boolean inArena = SanctuaryLayout.inArena( LAIR, hero.pos );
		boolean onCurse = rootedOnCurse( hero );
		boolean helpless = hero.rooted || hero.paralysed > 0 || HoldVerb.holdOn( hero ) != null;
		boolean blind = hero.buff( Blindness.class ) != null;
		int seal = pool.litCell( LAIR );
		boolean near = seal >= 0 && level.adjacent( hero.pos, seal );
		java.util.Random random = new java.util.Random();
		int[] block = new int[0], area = new int[0];
		int safe = -1;
		if (inArena && !blind && !helpless) {
			if (near) {
				safe = !CageRules.warningFits( hero.cooldown() ) ? -1 : safeTileFor( hero, mother, seal, random );
				if (safe >= 0) area = CageRules.area( hero.pos, safe, areaOpen( level, mother, seal ), level.width(), level.height(),
						CageRules.AREA_RADIUS, random );
			} else {
				int[] fronts = CageRules.frontCandidates( hero.pos, seal, DrownedShrine.puddleFloor( level ), level.width(), random );
				block = CageRules.blockPath( mother.pos, hero.pos, fronts, level.width(), level.height(), solidCells( level ) );
			}
		}
		CageRules.Use use = CageRules.chooseUse( inArena, onCurse, helpless, blind, false, near, block.length > 0, area.length > 0, true );
		switch (use) {
			case HELD:
				tell( mother, clock, hero, now, use, CageRules.ray( mother.pos, hero.pos, level.width(), level.height(), solidCells( level ) ) );
				break;
			case BLOCK:
				tell( mother, clock, hero, now, use, block );
				break;
			case AREA:
				aim = hero.pos;
				safeCell = safe;
				tell( mother, clock, hero, now, use, area );
				break;
			default:
		}
	}

	//The hero is rooted on one of the hidden curse tiles (never merely rooted by something else).
	private static boolean rootedOnCurse( Hero hero ) {
		return hero.rooted && Dungeon.level.traps.get( hero.pos ) instanceof CursedPuddle;
	}

	private static boolean[] solidCells( Level level ) {
		boolean[] stops = new boolean[level.length()];
		for (int c = 0; c < stops.length; c++) stops[c] = level.solid[c];
		return stops;
	}

	//The stone of her arena a patch may cover: not the seal, not her, never water or wall.
	private static boolean[] areaOpen( Level level, SacredBeast mother, int seal ) {
		boolean[] open = new boolean[level.length()];
		for (int c = 0; c < open.length; c++) open[c] = isStone( level, c );
		if (seal >= 0) open[seal] = false;
		if (mother.pos >= 0 && mother.pos < open.length) open[mother.pos] = false;
		return open;
	}

	private static boolean isStone( Level level, int cell ) {
		return SanctuaryLayout.pickableStone( LAIR, cell, level.solid[cell], level.water[cell] );
	}

	//The patch's one safe tile, a clean stone neighbour of the hero (or -1).
	private static int safeTileFor( Hero hero, SacredBeast mother, int seal, java.util.Random random ) {
		Level level = Dungeon.level;
		boolean[] stone = new boolean[level.length()], cursed = new boolean[level.length()], occupied = new boolean[level.length()];
		for (int offset : com.watabou.utils.PathFinder.NEIGHBOURS8) {
			int cell = hero.pos + offset;
			if (cell < 0 || cell >= stone.length || !level.adjacent( hero.pos, cell )) continue;
			stone[cell] = isStone( level, cell );
			cursed[cell] = level.traps.get( cell ) instanceof CursedPuddle;
			occupied[cell] = Actor.findChar( cell ) != null;
		}
		return CageRules.safeTile( hero.pos, stone, cursed, occupied, mother.pos, seal, level.width(), level.height(), random );
	}

	//Her warning: violet light gathers on her and the cells glow for as long as the hero's last action takes.
	private void tell( SacredBeast mother, BeamClock clock, Hero hero, float now, CageRules.Use use, int[] cells ) {
		Level level = Dungeon.level;
		int warn = Math.min( CageRules.MAX_WARN_TURNS, MotherRules.warnTurns( hero.cooldown() ) );
		if (cells.length == 0 || !clock.tell( use, cells, now, warn )) return;
		//a hero walking a saved path stops now, so the warning is seen before the cells are stepped on (as DM300 does)
		hero.interrupt();
		for (int cell : cells) {
			if (!level.heroFOV[cell]) continue;
			TargetedCell glow = GameScene.targetedCell( cell, warn );
			if (glow != null) glow.hardlight( BEAM_COLOR );
		}
		if (use == CageRules.Use.AREA && safeCell >= 0 && level.heroFOV[safeCell]) {
			CellEmitter.get( safeCell ).burst( Speck.factory( Speck.LIGHT ), SAFE_SPARKLES );
		}
		if (mother.sprite instanceof MotherSprite) ( (MotherSprite) mother.sprite ).charge( true );
		//the ward's bars beside the beam strain (its end is where the beam will land)
		MotherView.publishBeam( use == CageRules.Use.AREA && aim >= 0 ? aim : cells[cells.length - 1] );
		String line = use == CageRules.Use.HELD ? "held_tell" : use == CageRules.Use.BLOCK ? "block_tell" : "area_tell";
		int bit = 1 << use.ordinal();
		if (( told & bit ) == 0) {
			told |= bit;
			GLog.w( Messages.get( CageBeams.class, line ) );
		} else {
			GLog.w( Messages.get( CageBeams.class, "charge" ) );
		}
	}

	//The beam lands on the cells it showed: whoever stands on them takes the damage and goes blind for a moment.
	private void land( SacredBeast mother, BeamClock clock, Hero hero ) {
		int[] cells = clock.cells;
		CageRules.Use use = clock.use;
		clock.fire();
		if (mother.sprite instanceof MotherSprite) ( (MotherSprite) mother.sprite ).fire();
		stopCharging( mother );
		if (cells.length == 0) return;
		Level level = Dungeon.level;
		int end = use == CageRules.Use.AREA && aim >= 0 ? aim : cells[cells.length - 1];
		boolean seen = level.heroFOV[mother.pos] || level.heroFOV[end];
		if (seen && mother.sprite != null && mother.sprite.parent != null) {
			Sample.INSTANCE.play( Assets.Sounds.RAY );
			mother.sprite.parent.add( new CorruptRay( mother.sprite.center(), DungeonTilemap.raisedTileCenterToWorld( end ) ) );
		}
		boolean hit = false;
		for (int i = 0; i < cells.length; i++) {
			int cell = cells[i];
			if (cell == hero.pos) hit = true;
			boolean puff = use == CageRules.Use.AREA || i % PUFF_EVERY == 0;
			if (puff && level.heroFOV[cell]) CellEmitter.get( cell ).burst( ShadowParticle.CURSE, Random.IntRange( 1, 2 ) );
		}
		aim = -1;
		safeCell = -1;
		if (!hit) return;
		hero.sprite.flash();
		hero.damage( CageRules.BEAM_DAMAGE, new CorruptBeam() );
		if (!hero.isAlive()) return;
		Buff.prolong( hero, Blindness.class, CageRules.BEAM_BLIND_TURNS );
		GLog.n( Messages.get( CageBeams.class, "beam_hit" ) );
	}

	//No beam is gathering any more (it landed, or a seal broke).
	static void stopCharging( SacredBeast mother ) {
		MotherView.clearBeam();
		if (mother.sprite instanceof MotherSprite) ( (MotherSprite) mother.sprite ).charge( false );
	}
}
