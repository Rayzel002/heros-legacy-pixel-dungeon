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

//Pure rules for the corruption front. No engine imports, so they are unit-tested.
//The front climbs from the deepest floor reached toward the town over a fixed number of deaths.
public class CorruptionRules {

	//Deaths from a clean start until the town falls.
	public static final int STEPS = 5;
	//A corrupted monster has this much of its max HP, and hits this much harder.
	public static final float HP_MULT = 1.5f;
	public static final float DMG_MULT = 1.25f;

	//How many floors, counted up from the deepest, the front covers at this step.
	public static int coveredCount( int step, int deepest ) {
		if (step <= 0 || deepest <= 0) return 0;
		if (step >= STEPS) return deepest;
		return Math.min( deepest, ( step * deepest + STEPS - 1 ) / STEPS );
	}

	//The town and every branch floor are never covered.
	public static boolean isCovered( int depth, int branch, int step, int deepest ) {
		return branch == 0 && depth >= 1 && depth <= deepest
				&& depth > deepest - coveredCount( step, deepest );
	}

	public static int afterDeath( int step ) {
		return Math.min( STEPS, step + 1 );
	}

	public static int afterCorruptedBossKill( int step ) {
		return Math.max( 0, step - 1 );
	}

	public static boolean townFallen( int step ) {
		return step >= STEPS;
	}

	public static int deathsLeft( int step ) {
		return Math.max( 0, STEPS - step );
	}

	//The Sanctuary and its lairs are free: dying there costs nothing and never ends a run.
	public static boolean countsDeath( int depth, int branch ) {
		return !SanctuaryRules.isSanctuary( depth, branch );
	}

	//Once the town has fallen, any counted death ends the run.
	public static boolean endsRun( int step, int depth, int branch ) {
		return townFallen( step ) && countsDeath( depth, branch );
	}

	public static int hpBonus( int maxHp ) {
		return Math.round( maxHp * ( HP_MULT - 1f ) );
	}

	//Rounds up, so a marked monster always hits harder than an unmarked one.
	public static int hitDamage( int damage, boolean marked ) {
		if (!marked || damage <= 0) return damage;
		return (int) Math.ceil( damage * DMG_MULT );
	}

	public enum Mark {
		NONE,
		ADD,
		REMOVE
	}

	//What to do with a mob: a covered floor marks every eligible mob, any other floor clears marks.
	public static Mark markAction( boolean covered, boolean eligible, boolean marked ) {
		if (marked && !( covered && eligible )) return Mark.REMOVE;
		if (!marked && covered && eligible) return Mark.ADD;
		return Mark.NONE;
	}

	//Clearing the bonus keeps the mob alive and within its own max HP.
	public static int hpAfterUnmark( int hp, int maxHp ) {
		return Math.max( 1, Math.min( hp, maxHp ) );
	}

	public static boolean bossKillPushesBack( boolean boss, boolean marked ) {
		return boss && marked;
	}

	//The shallowest floor the front covers, or 0 when it covers none.
	public static int firstCovered( int step, int deepest ) {
		int count = coveredCount( step, deepest );
		return count == 0 ? 0 : deepest - count + 1;
	}

	//The clerk's message key: a pending unlock hint first, then the corruption, else the usual line.
	public static String clerkLineKey( boolean vials, boolean forge, int step ) {
		if (vials || forge || step <= 0) return TownUnlocks.clerkLineKey( vials, forge );
		return townFallen( step ) ? "line_fallen" : "line_corruption";
	}
}
