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

import com.shatteredpixel.shatteredpixeldungeon.levels.Terrain;

//The deer heals on his sacred grass and nowhere else. Pure, so it is unit-tested.
public class GrassRules {

	//Shattered's grass kinds (the lair has plain grass; fire turns it to embers, which are not grass).
	public static boolean isGrass( int terrain ) {
		return terrain == Terrain.GRASS || terrain == Terrain.HIGH_GRASS || terrain == Terrain.FURROWED_GRASS;
	}

	//How much he heals this turn standing on this terrain with hp of ht: GRASS_HEAL at most, never above ht, nothing when dead.
	public static int heal( int terrain, int hp, int ht ) {
		if (!isGrass( terrain ) || hp <= 0 || hp >= ht) return 0;
		return Math.min( DeerRules.GRASS_HEAL, ht - hp );
	}
}
