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

//The curse shatters the hero's melee weapon the first time the saint is freed, unless the weapon is upgraded
//(the runes on it hold) or is the Mage's staff. Pure data.
final class BladeBreakRules {

	//What the freeing did to the blade, saved so the priest's words stay true.
	static final int NONE = 0, BROKE = 1, SPARED = 2;

	private BladeBreakRules() {}

	static int outcome( boolean saintFreedOnce, boolean isMelee, boolean isMagesStaff, int level ) {
		if (breaks( saintFreedOnce, isMelee, isMagesStaff, level )) return BROKE;
		return spared( saintFreedOnce, isMelee, isMagesStaff, level ) ? SPARED : NONE;
	}

	static boolean breaks( boolean saintFreedOnce, boolean isMelee, boolean isMagesStaff, int level ) {
		return !saintFreedOnce && isMelee && !isMagesStaff && level <= 0;
	}

	//Struck by the curse but upgraded, so it survives.
	static boolean spared( boolean saintFreedOnce, boolean isMelee, boolean isMagesStaff, int level ) {
		return !saintFreedOnce && isMelee && !isMagesStaff && level > 0;
	}
}
