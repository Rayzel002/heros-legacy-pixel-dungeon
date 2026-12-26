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

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class SacredRulesTest {

	@Test
	void theQuarryHoldsHealingAndRageTheMothersLairPurityAndRemoveCurseAndNoOtherLairHoldsAnything() {
		assertArrayEquals( new String[]{ "PotionOfHealing", "ScrollOfRage" }, SacredRules.itemKeys( 0 ) );
		assertArrayEquals( new String[]{ "PotionOfPurity", "ScrollOfRemoveCurse" }, SacredRules.itemKeys( 1 ) );
		assertTrue( SacredRules.hasSacred( 0 ) );
		assertTrue( SacredRules.hasSacred( 1 ) );
		//the Sacred Deer's lair holds one sacred Liquid Flame
		assertArrayEquals( new String[]{ "PotionOfLiquidFlame" }, SacredRules.itemKeys( 4 ) );
		assertTrue( SacredRules.hasSacred( 4 ) );
		for (int lair : new int[]{ 2, 3, 5 }) {
			assertEquals( 0, SacredRules.itemKeys( lair ).length );
			assertFalse( SacredRules.hasSacred( lair ) );
		}
		assertFalse( SacredRules.hasSacred( -1 ) );
		assertEquals( 0, SacredRules.itemKeys( -1 ).length );
	}

	@Test
	void sacredItemsCrumbleWhenTheHeroLeavesTheLair() {
		assertTrue( SacredRules.purges( 0, -1 ) );
		assertTrue( SacredRules.purges( 0, 3 ) );
		assertFalse( SacredRules.purges( 0, 0 ) );
	}

	@Test
	void nothingCrumblesWhenNothingSacredIsHeld() {
		assertFalse( SacredRules.purges( -1, -1 ) );
		assertFalse( SacredRules.purges( -1, 0 ) );
		assertFalse( SacredRules.purges( -1, 4 ) );
	}

	@Test
	void arrivingInASacredLairHoldsItAndAnywhereElseHoldsNothing() {
		assertEquals( 0, SacredRules.heldAfter( 0 ) );
		assertEquals( -1, SacredRules.heldAfter( -1 ) );
		assertEquals( -1, SacredRules.heldAfter( 3 ) );
	}

	@Test
	void sacredRageLastsThreeTimesAsLongInTheQuarryOnly() {
		assertEquals( 5, SacredRules.SHATTERED_AMOK_TURNS );
		assertEquals( 15, SacredRules.SACRED_AMOK_TURNS );
		assertEquals( 3f, SacredRules.amokFactor( 0 ), 0.0001f );
		assertEquals( 1f, SacredRules.amokFactor( -1 ), 0.0001f );
		assertEquals( 1f, SacredRules.amokFactor( 3 ), 0.0001f );
		assertEquals( SacredRules.SACRED_AMOK_TURNS,
				Math.round( SacredRules.SHATTERED_AMOK_TURNS * SacredRules.amokFactor( 0 ) ) );
	}
}
