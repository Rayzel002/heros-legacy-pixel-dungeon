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

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.shatteredpixel.shatteredpixeldungeon.levels.Terrain;

import org.junit.jupiter.api.Test;

//The deer heals on his sacred grass, and only on grass.
class GrassRulesTest {

	@Test
	void healsOnGrassKindsOnly() {
		assertEquals( DeerRules.GRASS_HEAL, GrassRules.heal( Terrain.GRASS, 10, 40 ) );
		assertEquals( DeerRules.GRASS_HEAL, GrassRules.heal( Terrain.HIGH_GRASS, 10, 40 ) );
		assertEquals( DeerRules.GRASS_HEAL, GrassRules.heal( Terrain.FURROWED_GRASS, 10, 40 ) );
		assertEquals( 0, GrassRules.heal( Terrain.EMPTY, 10, 40 ) );
		assertEquals( 0, GrassRules.heal( Terrain.EMPTY_SP, 10, 40 ) );
	}

	@Test
	void capsAtHT() {
		assertEquals( 1, GrassRules.heal( Terrain.GRASS, 39, 40 ) );
		assertEquals( 0, GrassRules.heal( Terrain.GRASS, 40, 40 ) );
		assertEquals( 0, GrassRules.heal( Terrain.GRASS, 41, 40 ) );
	}

	@Test
	void embersNoHeal() {
		assertEquals( 0, GrassRules.heal( Terrain.EMBERS, 10, 40 ) );
		assertFalse( GrassRules.isGrass( Terrain.EMBERS ) );
		assertTrue( GrassRules.isGrass( Terrain.GRASS ) );
	}

	@Test
	void aDeadDeerIsNotHealed() {
		assertEquals( 0, GrassRules.heal( Terrain.GRASS, 0, 40 ) );
	}
}
