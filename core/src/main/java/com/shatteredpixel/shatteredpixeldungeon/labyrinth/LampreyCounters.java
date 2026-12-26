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
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob;
import com.shatteredpixel.shatteredpixeldungeon.effects.CellEmitter;
import com.shatteredpixel.shatteredpixeldungeon.effects.Flare;
import com.shatteredpixel.shatteredpixeldungeon.effects.Speck;
import com.shatteredpixel.shatteredpixeldungeon.effects.particles.ShadowParticle;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;
import com.watabou.utils.PathFinder;
import java.util.ArrayList;
import java.util.Collection;

//The two counters to the nave's lampreys (LampreyRules): a Purity kills the ones that hold the hero, and a thrown meal pulls
//the free ones away. Glue only; the numbers and the who-qualifies are in LampreyRules.
public class LampreyCounters {

	//The lure line shows once per session.
	private static boolean toldLure = false;

	private static class PurityBurn {
	}

	//The ids of the living lampreys that hold this hero right now.
	static ArrayList<Integer> holderIds( Hero hero ) {
		ArrayList<Integer> found = new ArrayList<>();
		if (hero == null || Dungeon.level == null) return found;
		for (Mob mob : Dungeon.level.mobs.toArray( new Mob[0] )) {
			if (mob instanceof Lamprey && mob.isAlive() && HoldVerb.heldBy( mob ) == hero) found.add( mob.id() );
		}
		return found;
	}

	//DRINK: a Purity was drunk. Every lamprey in {@code ids} that is still alive burns (its hold lets go through die()).
	static void drunk( Collection<Integer> lastLook, Collection<Integer> now ) {
		for (int id : LampreyRules.drinkVictims( lastLook, now )) {
			Actor actor = Actor.findById( id );
			if (actor instanceof Lamprey && ( (Lamprey) actor ).isAlive()) burn( (Lamprey) actor );
		}
	}

	//THROW: a Purity shattered; {@code distance} is PotionOfPurity's own distance map (non-solid cells within its radius).
	public static void thrownPurity( int[] map ) {
		int[] distance = map.clone(); //a death may run code that rebuilds PathFinder's shared map
		if (Dungeon.level == null || Dungeon.hero == null) return;
		for (Mob mob : Dungeon.level.mobs.toArray( new Mob[0] )) {
			if (mob instanceof Lamprey && mob.isAlive() && LampreyRules.thrownKills( HoldVerb.heldBy( mob ) == Dungeon.hero,
					distance[mob.pos] )) {
				burn( (Lamprey) mob );
			}
		}
	}

	//The holy burst Shattered uses for a Purity strike (DrownedShrine.purityStrike): a flare and rising shadow, then it dies.
	private static void burn( Lamprey lamprey ) {
		if (lamprey.sprite != null && lamprey.sprite.visible) {
			new Flare( 6, 32 ).color( 0xFFFFCC, true ).show( lamprey.sprite, 2f );
			CellEmitter.get( lamprey.pos ).burst( ShadowParticle.UP, 8 );
		}
		lamprey.die( new PurityBurn() );
		GLog.p( Messages.get( LampreyCounters.class, "burn" ) );
	}

	//FOOD: an item was thrown and landed at {@code cell} (Item.onThrow). Food pulls every lamprey that can swim to it
	//within LURE_RADIUS (a holder lets go only within HOLDER_REACH, a turn later, in Lamprey.seekFood) (the distance runs from the cell through the water the lamprey may enter, so a shore or causeway cell
	//works and a sealed-off one reaches nobody).
	public static void thrownItem( Item item, int cell ) {
		if (item == null || Dungeon.level == null || cell < 0 || cell >= Dungeon.level.length()
				|| !LampreyRules.lureLands( Dungeon.level.water[cell] ) || !LampreyRules.isBait( item.getClass() )) {
			return;
		}
		boolean pulled = false;
		for (Mob mob : Dungeon.level.mobs.toArray( new Mob[0] )) {
			if (!( mob instanceof Lamprey ) || !mob.isAlive()) continue;
			Lamprey lamprey = (Lamprey) mob;
			PathFinder.buildDistanceMap( cell, lamprey.swimMask(), LampreyRules.LURE_RADIUS );
			if (LampreyRules.lured( PathFinder.distance[lamprey.pos], lamprey.rooted, lamprey.paralysed > 0 )) {
				lamprey.lure( cell );
				pulled = true;
			}
		}
		if (!pulled) return;
		if (Dungeon.level.heroFOV[cell]) {
			CellEmitter.get( cell ).burst( Speck.factory( Speck.BUBBLE ), 4 );
			if (!toldLure) {
				toldLure = true;
				GLog.i( Messages.get( LampreyCounters.class, "lure" ) );
			}
		}
	}
}
