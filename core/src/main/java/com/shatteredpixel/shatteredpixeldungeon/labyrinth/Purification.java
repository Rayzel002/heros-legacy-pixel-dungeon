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
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob;
import com.shatteredpixel.shatteredpixeldungeon.effects.Beam;
import com.shatteredpixel.shatteredpixeldungeon.effects.CellEmitter;
import com.shatteredpixel.shatteredpixeldungeon.effects.Flare;
import com.shatteredpixel.shatteredpixeldungeon.effects.Speck;
import com.shatteredpixel.shatteredpixeldungeon.levels.Level;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.tiles.DungeonTilemap;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;

//The glue of phase two, "the purification": the three holy braziers, the prayer that lights them, the patch of stone each
//lighting cleanses for good, and the stun that hauls her to the pond's edge. The rules are in PurifyRules and PoolState.
class Purification {

	private static final int LAIR = 1;
	private static final int PRAYER_SPARKLES = 2;
	private static final int BLESS_SPARKLES = 2;

	//The water of her pond (her room's water only).
	static boolean[] pondMask( Level level ) {
		boolean[] pond = new boolean[level.length()];
		for (int c = 0; c < pond.length; c++) pond[c] = level.water[c] && SanctuaryLayout.inBeastRoom( LAIR, c );
		return pond;
	}

	//The stone of her arena: not water, not wall, not a room prop.
	private static boolean[] stoneMask( Level level ) {
		boolean[] stone = new boolean[level.length()];
		for (int c = 0; c < stone.length; c++) {
			stone[c] = SanctuaryLayout.pickableStone( LAIR, c, level.solid[c], level.water[c] );
		}
		return stone;
	}

	// ---- the braziers ----

	//The cage is gone: a brazier kindles on each empty stand. The Ticker asks again every turn, so one whose stand the hero was
	//standing on appears as soon as they step off.
	static void placeBraziers() {
		Level level = Dungeon.level;
		int[] stands = SanctuaryLayout.lightSpots( LAIR );
		boolean[] blocked = new boolean[stands.length];
		for (int i = 0; i < stands.length; i++) blocked[i] = Actor.findChar( stands[i] ) != null;
		for (int index : PurifyRules.braziersToPlace( true, true, braziersPresent( level ), blocked )) {
			if (index >= stands.length) continue;
			HolyBrazier brazier = new HolyBrazier( index );
			brazier.pos = stands[index];
			GameScene.add( brazier );
		}
	}

	private static boolean[] braziersPresent( Level level ) {
		boolean[] present = new boolean[PurifyRules.BRAZIER_COUNT];
		for (Mob mob : level.mobs) {
			if (mob instanceof HolyBrazier && ( (HolyBrazier) mob ).index() < present.length) present[( (HolyBrazier) mob ).index()] = true;
		}
		return present;
	}

	//The brazier standing for this index, or null.
	private static HolyBrazier brazier( int index ) {
		for (Mob mob : Dungeon.level.mobs) {
			if (mob instanceof HolyBrazier && ( (HolyBrazier) mob ).index() == index) return (HolyBrazier) mob;
		}
		return null;
	}

	// ---- the prayer ----

	//One turn (the Ticker's): the hero beside an unlit brazier prays, and two quiet turns light it. Returns true when the prayer
	//moved on this turn (so the first one can be told in the log).
	static boolean prayerTick( PoolState pool, Hero hero, SacredBeast mother ) {
		MotherBehaviour behaviour = mother == null ? null : mother.motherBehaviour();
		if (behaviour == null || !behaviour.awake() || hero == null || !hero.isAlive()) {
			pool.prayerAt = -1;
			pool.prayerTurns = 0;
			return false;
		}
		int[] stands = SanctuaryLayout.lightSpots( LAIR );
		int target = PurifyRules.prayerTarget( hero.pos, stands, pool.braziersLit, Dungeon.level.width() );
		if (target != pool.prayerAt) {
			pool.prayerAt = target;
			pool.prayerTurns = 0;
		}
		int before = pool.prayerTurns;
		pool.prayerTurns = PurifyRules.prayer( before, target >= 0, HoldVerb.holdOn( hero ) != null, hero.paralysed > 0,
				mother.buff( MotherStunned.class ) != null );
		boolean moved = pool.prayerTurns > before;
		if (moved && Dungeon.level.heroFOV[stands[target]]) {
			CellEmitter.get( stands[target] ).burst( Speck.factory( Speck.LIGHT ), PRAYER_SPARKLES );
		}
		if (target >= 0 && PurifyRules.lights( pool.prayerTurns )) {
			pool.prayerTurns = 0;
			lightBrazier( target );
		}
		return moved;
	}

	//The brazier flares: it burns for good, the stone round it is cleansed for good, and the light hauls her out of the pond to
	//the water beside it, stunned.
	static void lightBrazier( int index ) {
		PoolState pool = DrownedShrine.pool();
		SacredBeast mother = DrownedShrine.mother();
		int[] stands = SanctuaryLayout.lightSpots( LAIR );
		if (pool == null || mother == null || index < 0 || index >= stands.length || pool.lit( index )) return;
		Level level = Dungeon.level;
		int stand = stands[index];
		pool.light( index );
		int[] patch = PoolRules.patch( stand, level.width(), level.height(), stoneMask( level ), PurifyRules.CLEANSE_RADIUS );
		pool.bless( patch );
		for (int cell : patch) {
			if (level.heroFOV[cell]) CellEmitter.get( cell ).burst( Speck.factory( Speck.LIGHT ), BLESS_SPARKLES );
		}
		HolyBrazier lit = brazier( index );
		if (lit != null) {
			if (lit.sprite instanceof BrazierSprite && mother.sprite != null) ( (BrazierSprite) lit.sprite ).surge( mother.sprite.center() );
			lit.refresh();
		}
		if (mother.sprite != null && mother.sprite.parent != null) {
			new Flare( 8, 40 ).color( 0xFFFFCC, true ).show( mother.sprite.parent, DungeonTilemap.tileCenterToWorld( stand ), 2f );
		}
		GLog.p( Messages.get( Purification.class, "lit" ) );
		stun( mother, stand );
	}

	//The light hauls her out of the pond to the water beside the stand: every hold of hers lets go, her beam is cancelled and she
	//lies stunned, surfaced, for PurifyRules.STUN_TURNS turns.
	private static void stun( SacredBeast mother, int stand ) {
		MotherBehaviour behaviour = mother.motherBehaviour();
		if (behaviour == null) return;
		Level level = Dungeon.level;
		HoldVerb.releaseAllBy( mother );
		behaviour.cancelBeam( mother );
		Buff.detach( mother, Submerged.class );
		boolean[] occupied = new boolean[level.length()];
		for (Char ch : Actor.chars()) {
			if (ch != mother && ch.pos >= 0 && ch.pos < occupied.length) occupied[ch.pos] = true;
		}
		Hero hero = Dungeon.hero;
		int cell = PurifyRules.stunCell( pondMask( level ), stand, hero == null ? stand : hero.pos, occupied, level.width() );
		if (cell >= 0 && cell != mother.pos) {
			if (mother.sprite != null && mother.sprite.parent != null) {
				mother.sprite.parent.add( new Beam.LightRay( DungeonTilemap.raisedTileCenterToWorld( stand ),
						DungeonTilemap.raisedTileCenterToWorld( cell ) ) );
			}
			mother.placeAt( cell );
		}
		PoolState pool = DrownedShrine.pool();
		Buff.prolong( mother, MotherStunned.class, PurifyRules.stunTurns( pool != null && PurifyRules.allLit( pool.braziersLit ) ) );
		GLog.w( Messages.get( Purification.class, "stunned" ) );
	}
}
