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

//What cursed and cleansed water does to the Drowned Mother and her brood. Pure; the glue is in BroodLamprey (and
//later the Mother's behaviour).
public class CurseWater {

	//Turns in cursed water between two heals.
	public static final int HEAL_INTERVAL = 2;
	//What a brood Lamprey mends at each heal, and loses for each turn in cleansed water.
	public static final int BROOD_HEAL = 1;
	public static final int BROOD_BURN = 1;
	//Cleansed water slows what swims in it to this share of its speed.
	public static final float CLEANSED_SPEED = 0.5f;

	//Hidden: in cursed water and not holding anyone (a creature that latches on surfaces).
	public static boolean hides( boolean isWater, boolean cursed, boolean holding ) {
		return isWater && cursed && !holding;
	}

	//True on every second turn of a clock counting turns spent in cursed water.
	public static boolean heals( int clock ) {
		return clock > 0 && clock % HEAL_INTERVAL == 0;
	}

	public static boolean burns( boolean isWater, boolean cleansed ) {
		return isWater && cleansed;
	}

	public static float speedFactor( boolean isWater, boolean cleansed ) {
		return burns( isWater, cleansed ) ? CLEANSED_SPEED : 1f;
	}

	//What one action costs in cleansed water: slowed creatures act less often, so each action burns more and the
	//loss stays BROOD_BURN a turn.
	public static int burnPerAction( boolean isWater, boolean cleansed ) {
		return burns( isWater, cleansed ) ? Math.round( BROOD_BURN / CLEANSED_SPEED ) : 0;
	}
}
