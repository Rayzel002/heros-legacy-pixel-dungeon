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

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.blobs.Blob;
import com.shatteredpixel.shatteredpixeldungeon.actors.blobs.Fire;
import com.shatteredpixel.shatteredpixeldungeon.effects.CellEmitter;
import com.shatteredpixel.shatteredpixeldungeon.effects.FloatingText;
import com.shatteredpixel.shatteredpixeldungeon.effects.Speck;
import com.shatteredpixel.shatteredpixeldungeon.effects.particles.FlameParticle;
import com.shatteredpixel.shatteredpixeldungeon.effects.particles.LeafParticle;
import com.shatteredpixel.shatteredpixeldungeon.items.Heap;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.PotionOfLiquidFlame;
import com.shatteredpixel.shatteredpixeldungeon.levels.Level;
import com.shatteredpixel.shatteredpixeldungeon.levels.Terrain;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.sprites.CharSprite;
import com.shatteredpixel.shatteredpixeldungeon.ui.BossHealthBar;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;
import com.watabou.noosa.Camera;
import com.watabou.utils.Bundle;

//The Sacred Deer's phase two, the antler grove: the actor-thread glue between GroveClock and GrassRules (the pure rules) and the level.
//At half health he sheds an antler that takes root (as Goo enrages at half health); sacred grass (Terrain.GRASS) grows ring by ring from
//his cell and heals him a point a turn while it touches him (Goo regenerates in water: HP += n, a green number over him). Shattered's
//Fire burns the grass to embers (it is Fire.evolve that spreads and burns; living grass is GRASS with no Fire on it) and the grove
//grows back from the antler. An altar in the corner lights one sacred Liquid Flame (the Mother's altar heap idiom: Level.drop, no
//identify; PotionOfLiquidFlame.shatter names it on the first visible throw). Everything here runs in the deer's own turn on the actor
//thread, and nothing opens a window.
class DeerGrove {

	private static final int TOLD_HEAL = 1;
	private static final int TOLD_ALTAR = 2;
	private static final int TOLD_BURNS = 4;
	private static final int TOLD_REGROWS = 8;
	private static final int TOLD_RELIT = 16;
	//The embers on the altar while it counts down show this often (deer turns)
	private static final int EMBER_EVERY = 3;

	private final GroveClock clock = new GroveClock();
	//Which lines have been told this load (not saved)
	private int told;
	//Fire burned in the grove on the last turn, and the grove burned since it last grew back (not saved)
	private boolean burningBefore;
	private boolean burntSince;
	private int emberTurns;
	//He is scorched this turn (read by DeerBehaviour for his thrust)
	private boolean scorched;
	//Only used to read whether the potion is known; never put anywhere
	private PotionOfLiquidFlame probe;

	boolean scorched() {
		return scorched;
	}

	boolean shifted() {
		return clock.shifted();
	}

	//Debug: the altar lights at his next turn when no flame exists.
	void refill() {
		clock.refill();
	}

	//One deer turn, in the plan's order: shift, grow, heal, altar, notice.
	void turn( SacredBeast deer, GazeArena arena ) {
		Level level = Dungeon.level;
		if (!deer.isAlive() || level == null) return;
		boolean justShifted = shiftIfDue( deer, arena );
		if (!clock.shifted()) return;
		boolean[] growable = growableMask( level, arena );
		boolean fire = fireInGrove( level, arena );
		if (!justShifted) growTurn( level, arena, growable, fire );
		scorchTurn( deer, level, arena, fire );
		//the altar step runs before the heal, so the first light never shares a turn with the first heal
		altarTurn( level, arena );
		healTurn( deer, level, arena, fire );
		if (clock.noticeKnown( flameKnown() )) GLog.p( Messages.get( DeerBehaviour.class, "flame_known" ) );
	}

	// ---- the shift ----

	private boolean shiftIfDue( SacredBeast deer, GazeArena arena ) {
		if (!clock.shouldShift( deer.HP, deer.HT )) return false;
		Level level = Dungeon.level;
		clock.shift();
		//an old map has no altar: the cell becomes one now
		int altar = SanctuaryLayout.flameCell( DeerRules.LAIR );
		if (altar >= 0 && level.map[altar] != Terrain.PEDESTAL && !level.solid[altar]) {
			Level.set( altar, Terrain.PEDESTAL );
			GameScene.updateMap( altar );
		}
		growRing( level, arena, 0 );
		if (deer.sprite != null) {
			deer.sprite.flash();
			deer.sprite.showStatus( CharSprite.WARNING, Messages.get( DeerBehaviour.class, "rooted_status" ) );
		}
		if (level.heroFOV[deer.pos]) {
			Camera.main.shake( 3f, 0.3f );
			CellEmitter.get( deer.pos ).burst( Speck.factory( Speck.LIGHT ), 12 );
		}
		BossHealthBar.bleed( true );
		GLog.w( Messages.get( DeerBehaviour.class, "rooted" ) );
		return true;
	}

	// ---- the grass ----

	//Where grass may grow now: his room, bare floor, embers or grass (never the altar, a wall or high grass).
	private static boolean[] growableMask( Level level, GazeArena arena ) {
		boolean[] mask = new boolean[level.length()];
		for (int c = 0; c < mask.length; c++) mask[c] = arena.inRoom[c] && GrassRules.growable( level.map[c] );
		return mask;
	}

	private static boolean[] livingMask( Level level ) {
		Blob fire = level.blobs.get( Fire.class );
		boolean[] living = new boolean[level.length()];
		for (int c = 0; c < living.length; c++) {
			living[c] = GrassRules.living( level.map[c], fire != null && fire.cur != null && fire.cur[c] > 0 );
		}
		return living;
	}

	//The scorched window: no thrust while his grove burns or ring 0 is bare. Says so when it starts, and smoulders on him while it lasts.
	private void scorchTurn( SacredBeast deer, Level level, GazeArena arena, boolean fire ) {
		int grown = GrassRules.grown( livingMask( level ), growableMask( level, arena ), arena.deer, arena.width, DeerRules.GROVE_RADIUS );
		boolean now = clock.scorched( fire, grown );
		if (now && !scorched && deer.sprite != null && level.heroFOV[deer.pos]) {
			deer.sprite.showStatus( CharSprite.NEGATIVE, Messages.get( DeerBehaviour.class, "grove_burns_status" ) );
		}
		scorched = now;
		if (now && level.heroFOV[deer.pos] && ++emberTurns % 2 == 0) CellEmitter.get( deer.pos ).burst( FlameParticle.FACTORY, 1 );
	}

	//Fire on any cell of the grove (the rings up to the radius, in his room).
	private static boolean fireInGrove( Level level, GazeArena arena ) {
		Blob fire = level.blobs.get( Fire.class );
		if (fire == null || fire.volume <= 0 || fire.cur == null) return false;
		for (int c = 0; c < arena.inRoom.length; c++) {
			if (fire.cur[c] > 0 && arena.inRoom[c] && GrassRules.ring( arena.deer, c, arena.width ) <= DeerRules.GROVE_RADIUS) return true;
		}
		return false;
	}

	private void growTurn( Level level, GazeArena arena, boolean[] growable, boolean fire ) {
		if (fire) {
			burntSince = true;
			if (!burningBefore) teach( TOLD_BURNS, "grove_burns" );
		}
		burningBefore = fire;
		int grown = GrassRules.grown( livingMask( level ), growable, arena.deer, arena.width, DeerRules.GROVE_RADIUS );
		int ring = clock.growTurn( fire, grown );
		if (ring < 0) return;
		growRing( level, arena, ring );
		if (burntSince) {
			burntSince = false;
			teach( TOLD_REGROWS, "grove_regrows" );
		}
	}

	//One ring of grass at once: each cell becomes GRASS (embers too), a few leaves where the hero sees.
	private static void growRing( Level level, GazeArena arena, int ring ) {
		boolean[] growable = growableMask( level, arena );
		int[] cells = GrassRules.ringCells( arena.deer, ring, arena.width, arena.height, arena.inRoom, growable );
		for (int c : cells) {
			Level.set( c, Terrain.GRASS );
			GameScene.updateMap( c );
			if (level.heroFOV[c]) CellEmitter.get( c ).burst( LeafParticle.GENERAL, 2 );
		}
	}

	// ---- the heal ----

	private void healTurn( SacredBeast deer, Level level, GazeArena arena, boolean fire ) {
		int n = clock.healTurn( GrassRules.heal( GrassRules.touchesStand( livingMask( level ), arena.deer, arena.width ), fire, deer.HP,
				DeerRules.GROVE_HEAL_CAP ) );
		if (n <= 0) return;
		deer.HP += n;
		clock.noteHeal();
		if (!level.heroFOV[deer.pos] || deer.sprite == null) return;
		deer.sprite.showStatusWithIcon( CharSprite.POSITIVE, Integer.toString( n ), FloatingText.HEALING );
		CellEmitter.get( deer.pos ).burst( Speck.factory( Speck.HEALING ), 1 );
		teach( TOLD_HEAL, "grove_heal" );
	}

	// ---- the altar ----

	//The altar lights (or relights) one sacred flame when the clock says so; embers show on it while it counts down.
	private void altarTurn( Level level, GazeArena arena ) {
		int altar = SanctuaryLayout.flameCell( DeerRules.LAIR );
		if (altar < 0) return;
		if (clock.altarTurn( flames( level ) )) {
			Heap heap = level.drop( StartItems.make( "PotionOfLiquidFlame" ), altar );
			if (heap != null && heap.sprite != null) heap.sprite.drop();
			if (level.heroFOV[altar]) CellEmitter.get( altar ).burst( FlameParticle.FACTORY, 8 );
			if (( told & TOLD_ALTAR ) == 0) teach( TOLD_ALTAR, "altar_lit" );
			else teach( TOLD_RELIT, "altar_relit" );
			emberTurns = 0;
		} else if (clock.relighting() && level.heroFOV[altar] && ++emberTurns % EMBER_EVERY == 0) {
			CellEmitter.get( altar ).burst( FlameParticle.FACTORY, 1 );
		}
	}

	//Sacred Liquid Flames anywhere in the lair: in the hero's bags and in every heap on the floor.
	private static int flames( Level level ) {
		int count = 0;
		if (Dungeon.hero != null) {
			for (PotionOfLiquidFlame flame : Dungeon.hero.belongings.getAllItems( PotionOfLiquidFlame.class )) count += flame.quantity();
		}
		for (Heap heap : level.heaps.valueList()) {
			for (Item item : heap.items) if (item instanceof PotionOfLiquidFlame) count += item.quantity();
		}
		return count;
	}

	private boolean flameKnown() {
		if (probe == null) probe = new PotionOfLiquidFlame();
		return probe.isKnown();
	}

	// ---- words ----

	//One line of each kind, the first time only.
	private void teach( int flag, String key ) {
		if (( told & flag ) != 0) return;
		told |= flag;
		GLog.i( Messages.get( DeerBehaviour.class, key ) );
	}

	void storeInBundle( Bundle bundle ) {
		clock.storeInBundle( bundle );
	}

	void restoreFromBundle( Bundle bundle ) {
		clock.restoreFromBundle( bundle );
		told = 0;
		burningBefore = false;
		burntSince = false;
	}
}
