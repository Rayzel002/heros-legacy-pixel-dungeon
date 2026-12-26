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

import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Disabled;
import org.junit.jupiter.api.Test;

class LeanRulesTest {

	//Power-system design: an aspect leans on accuracy or evasion, one of them, never both.
	@Test
	@Disabled( "awaiting Ray: question a" )
	void hornfatherLeanUsesAtMostOneOfAccuracyOrEvasion() {
		for (EssenceType type : new EssenceType[]{ EssenceType.HORNFATHER_CHARGING, EssenceType.HORNFATHER_BULWARK }) {
			boolean accuracy = type.lines().contains( EssenceStat.ACCURACY ) || type.penalty() == EssenceStat.ACCURACY;
			boolean evasion = type.lines().contains( EssenceStat.EVASION ) || type.penalty() == EssenceStat.EVASION;
			assertTrue( !( accuracy && evasion ), type.id() );
		}
	}
}
