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

//The Sewer Lamprey's numbers. Pure.
public class LampreyRules {

	//Turns after a hold ends before it can latch again (counted only while it holds nothing).
	public static final int LATCH_COOLDOWN = 3;

	//HP a lamprey's hold takes from its victim each turn.
	public static final int DRAIN = 3;
	//Struggle turns a lamprey's hold lasts at most: the grab turn and these two drain three times in all (about 9 HP).
	public static final int HOLD_TURNS = 2;
	//Every lamprey moves at half the usual pace (the brood chains its water speed through this).
	public static final float SPEED = 0.5f;

	//What a hit on a lamprey that holds you adds to your next struggle (other holds use HoldRules.HIT_BONUS).
	public static final float HIT_BONUS = 0.35f;
	//A lamprey notices food lying in water within this many cells of swimming (Ray 2026-12-26: more should swarm it).
	public static final int FOOD_RANGE = 6;
	//A holder lets go only for food within this many swimming steps of itself, so the wide swarm radius never frees the
	//hero from across the pool.
	public static final int HOLDER_REACH = 2;

	//Whether a holder lets go (after RELEASE_TURNS) for food this many swimming steps away (MAX_VALUE: no way there).
	public static boolean holderLetsGoFor( int distance ) {
		return distance >= 0 && distance <= HOLDER_REACH;
	}
	//A meal lasts this many turns; the item stays on the heap, visible, until the last of them, then one comes off.
	public static final int MEAL_TURNS = 6;
	//A holder with food in reach keeps its hold this many of its turns, letting go on the last (never the turn food lands).
	public static final int RELEASE_TURNS = 2;

	//The release countdown after one more turn with food in reach; 0 or less means it has not started yet.
	public static int letGoTick( int letGoLeft ) {
		return letGoLeft <= 0 ? RELEASE_TURNS - 1 : letGoLeft - 1;
	}

	//Whether the countdown just ticked to its end.
	public static boolean letsGoNow( int letGoLeft ) {
		return letGoLeft <= 0;
	}

	//A lamprey eats from food on its own cell or a cell beside it (distance in cells), so a few can share one meal.
	public static boolean eatsFrom( int distance ) {
		return distance >= 0 && distance <= 1;
	}

	//Whether a meal with this many turns left carries on: only while the food is still there.
	public static boolean mealGoesOn( int eatLeft, boolean foodThere ) {
		return eatLeft > 0 && foodThere;
	}

	//Whether this turn (eatLeft before it counts down) is the meal's last, the one that takes the item.
	public static boolean finishesMeal( int eatLeft ) {
		return eatLeft == 1;
	}

	//Any food item (Shattered's items.food.Food and its subclasses) is bait.
	public static boolean isBait( Class<?> itemClass ) {
		return itemClass != null && com.shatteredpixel.shatteredpixeldungeon.items.food.Food.class.isAssignableFrom( itemClass );
	}

	//Whether food this many swimming steps away (negative or MAX_VALUE for no way there) is within reach.
	public static boolean baitInRange( int distance ) {
		return distance >= 0 && distance <= FOOD_RANGE;
	}

	//The index of the nearest bait within reach (the first on a tie), or -1 when none is.
	public static int nearestBait( int[] distances ) {
		int best = -1;
		for (int i = 0; i < distances.length; i++) {
			if (baitInRange( distances[i] ) && ( best < 0 || distances[i] < distances[best] )) best = i;
		}
		return best;
	}

	//A thrown meal pulls every lamprey within this many swimming steps of where it lands, and keeps the brood from
	//lurking back to the causeway for this many of their turns.
	public static final int LURE_RADIUS = FOOD_RANGE;
	public static final int LURE_TURNS = 6;

	//Whether a lamprey this many swimming steps from a landed meal (MAX_VALUE or negative for no way there) is pulled to it.
	public static boolean lured( int distance, boolean rooted, boolean paralysed ) {
		return seeksFood( rooted, paralysed ) && distance >= 0 && distance <= LURE_RADIUS;
	}

	//The lampreys a drunk Purity burns: those that held the hero at the last look and those that hold it now, each once.
	public static java.util.List<Integer> drinkVictims( java.util.Collection<Integer> atLastLook, java.util.Collection<Integer> now ) {
		java.util.LinkedHashSet<Integer> all = new java.util.LinkedHashSet<>( atLastLook );
		all.addAll( now );
		return new java.util.ArrayList<>( all );
	}

	//A thrown meal only lures when it lands in water, where the lampreys can actually eat it (seekFood).
	public static boolean lureLands( boolean inWater ) {
		return inWater;
	}

	//A Purity thrown kills a lamprey that holds the hero when it lies in the shatter's distance map (the potion's own radius).
	public static boolean thrownKills( boolean holdsHero, int distance ) {
		return holdsHero && distance >= 0 && distance != Integer.MAX_VALUE;
	}

	//The brood lurk within this many cells (Chebyshev) of the causeway while no hero wades the cursed water.
	public static final int LURK_RADIUS = 2;

	//A lamprey never starts a hold on a hero standing on safe ground: a stone island or a cell of the causeway.
	public static boolean latchAllowed( boolean heroOnSafeGround ) {
		return !heroOnSafeGround;
	}

	//Only a free, awake lamprey goes for food: one pinned by the hero's hold stays put.
	public static boolean seeksFood( boolean rooted, boolean paralysed ) {
		return !rooted && !paralysed;
	}

	//It may start a hold only when its cooldown is spent and no thrown meal is pulling it.
	public static boolean mayLatch( int latchCooldown, int lureLeft ) {
		return latchCooldown <= 0 && lureLeft <= 0;
	}

	//A lamprey that holds something lets go (after RELEASE_TURNS) only when food is within its own reach (HOLDER_REACH).
	public static boolean releasesHold( boolean holding, boolean baitInReach ) {
		return holding && baitInReach;
	}

	//Whether a lamprey may swim into a cell: open, enterable water that is not forbidden to it.
	public static boolean swimsIn( boolean water, boolean passable, boolean forbidden ) {
		return water && passable && !forbidden;
	}

	//The cells a lamprey of the Mother's lair never enters, whatever the water flags say: the nave's causeway and her own room
	//(the pond is hers; a brood lamprey in it would block her swim and latch the hero there).
	public static boolean forbiddenCell( boolean causeway, boolean inHerRoom ) {
		return causeway || inHerRoom;
	}

	//A lamprey's bite does no damage: its only harm is the blood it drains once latched.
	public static int biteDamage() {
		return 0;
	}

	//A lamprey's attack is the latch itself: no blow, no damage text, no hit sound or blood.
	public static boolean latchesInsteadOfStriking() {
		return true;
	}

	//The damage a latch carries into the defender's on-hit effects (glyphs, essence hooks).
	public static int latchDamage() {
		return 0;
	}

	//Like Char.attack: a negative defence result cancels the on-hit logic (the latch).
	public static boolean latchProceeds( int defended ) {
		return defended >= 0;
	}

	//HP a lamprey mends for {@code drained} HP it took from its victim, never past its max health.
	public static int drainHeal( int drained, int hp, int ht ) {
		return Math.max( 0, Math.min( drained, ht - hp ) );
	}

	//What a Lamprey out of water takes each turn.
	public static int landDamage( int ht ) {
		return Math.max( 1, ht / 5 );
	}
}
