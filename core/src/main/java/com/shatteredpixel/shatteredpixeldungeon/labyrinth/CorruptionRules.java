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
//The front climbs region by region from the halls toward the town, one region per death, whatever the
//hero's deepest floor. Regions are the five-floor blocks of RegionRules; floors below the last count as it.
public class CorruptionRules {

	//Regions that can be covered (sewers 0 .. halls 4).
	public static final int LAST_REGION = 4;
	//Deaths from a clean start until the town falls: one per region, then the town.
	public static final int STEPS = LAST_REGION + 2;
	//A corrupted monster has this much of its max HP, and hits this much harder.
	public static final float HP_MULT = 1.5f;
	public static final float DMG_MULT = 1.25f;

	//The town and every branch floor are never covered.
	public static boolean isCovered( int depth, int branch, int step ) {
		if (branch != 0 || depth < 1) return false;
		int region = Math.min( LAST_REGION, RegionRules.regionOf( depth ) );
		return region >= LAST_REGION + 1 - step;
	}

	//The shallowest covered region, or -1 when none is.
	public static int frontRegion( int step ) {
		return step <= 0 ? -1 : Math.max( 0, LAST_REGION + 1 - step );
	}

	//The region the front takes next, or -1 when only the town is left.
	public static int nextRegion( int step ) {
		return frontRegion( step ) - 1;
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

	//The clerk's message keys, in the order he says them: the corruption first when there is any,
	//then the usual line or unlock hint.
	public static String[] clerkLineKeys( boolean vials, boolean forge, int step ) {
		String usual = TownUnlocks.clerkLineKey( vials, forge );
		if (step <= 0) return new String[]{ usual };
		String corruption = townFallen( step ) ? "line_fallen" : "line_corruption";
		if (!vials && !forge) return new String[]{ corruption };
		return new String[]{ corruption, usual };
	}
}
