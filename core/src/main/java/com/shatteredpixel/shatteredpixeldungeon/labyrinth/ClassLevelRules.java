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

//The class level (power-system-design section 9): talent tiers fill by the levels gained since the class was
//inherited, not by hero level. Hero level still owns HP, accuracy, evasion and essence slots. Pure.
public final class ClassLevelRules {

	private ClassLevelRules() {}

	//The level talent counts use. grantLevel is the hero level when the class was inherited; 0 (classless, or a save
	//from before this rule) means no offset, so the hero level stands and no earned point is lost. Never below 1.
	public static int talentLevel( int heroLevel, int grantLevel ) {
		if (grantLevel <= 0) return Math.max( 1, heroLevel );
		return Math.max( 1, heroLevel - grantLevel + 1 );
	}
}
