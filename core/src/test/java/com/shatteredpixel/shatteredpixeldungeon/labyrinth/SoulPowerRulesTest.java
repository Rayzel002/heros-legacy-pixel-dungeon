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

import org.junit.jupiter.api.Test;

class SoulPowerRulesTest {

	@Test
	void smallPaneStripEndsWhereHpBottomEdgeEnds() {
		float fill = SoulPowerRules.spWidth( 50f, false );
		assertEquals( 41f, fill, 0.001f );
		//trough right end = fill + cap = 43 = the HP art's bottom row width (47) minus Ray's 4 px
		assertEquals( 43f, fill + SoulPowerRules.CAP, 0.001f );
		assertTrue( fill + SoulPowerRules.CAP * 2 < 50f + SoulPowerRules.CAP );
	}

	@Test
	void largePaneKeepsItsFullWidth() {
		assertEquals( 128f, SoulPowerRules.spWidth( 128f, true ), 0.001f );
	}

	@Test
	void spWidthIsNeverNegative() {
		assertEquals( 0f, SoulPowerRules.spWidth( 0f, false ), 0.001f );
		assertEquals( 0f, SoulPowerRules.spWidth( 3f, false ), 0.001f );
		assertEquals( 0f, SoulPowerRules.spWidth( -10f, false ), 0.001f );
	}

	@Test
	void fractionIsPointsOverMax() {
		assertEquals( 0.5f, SoulPowerRules.fraction( 5, 10 ), 0.001f );
		assertEquals( 0f, SoulPowerRules.fraction( 0, 10 ), 0.001f );
		assertEquals( 1f, SoulPowerRules.fraction( 10, 10 ), 0.001f );
	}

	@Test
	void fractionIsClamped() {
		assertEquals( 1f, SoulPowerRules.fraction( 14, 10 ), 0.001f );
		assertEquals( 0f, SoulPowerRules.fraction( -3, 10 ), 0.001f );
	}

	@Test
	void fractionWithNoMaxIsZero() {
		assertEquals( 0f, SoulPowerRules.fraction( 5, 0 ), 0.001f );
		assertEquals( 0f, SoulPowerRules.fraction( 5, -2 ), 0.001f );
	}

	@Test
	void buffsShiftOnlyOnTheSmallPaneOnceUnlocked() {
		assertEquals( SoulPowerRules.SMALL_SHIFT, SoulPowerRules.buffShift( false, true ), 0.001f );
		assertEquals( 0f, SoulPowerRules.buffShift( false, false ), 0.001f );
		assertEquals( 0f, SoulPowerRules.buffShift( true, true ), 0.001f );
		assertEquals( 0f, SoulPowerRules.buffShift( true, false ), 0.001f );
		assertEquals( 6f, SoulPowerRules.SMALL_SHIFT, 0.001f );
	}

	@Test
	void paneLiftsOnlyOnTheLargePaneOnceUnlocked() {
		assertEquals( SoulPowerRules.LARGE_LIFT, SoulPowerRules.paneLift( true, true ), 0.001f );
		assertEquals( 0f, SoulPowerRules.paneLift( true, false ), 0.001f );
		assertEquals( 0f, SoulPowerRules.paneLift( false, true ), 0.001f );
		assertEquals( 0f, SoulPowerRules.paneLift( false, false ), 0.001f );
		assertEquals( 9f, SoulPowerRules.LARGE_LIFT, 0.001f );
	}

	@Test
	void cardIsDueOnlyWhenUnlockedUnseenReadyAndNoWindow() {
		for (int bits = 0; bits < 16; bits++) {
			boolean unlocked = ( bits & 1 ) != 0;
			boolean seen = ( bits & 2 ) != 0;
			boolean ready = ( bits & 4 ) != 0;
			boolean window = ( bits & 8 ) != 0;
			boolean expected = unlocked && !seen && ready && !window;
			assertEquals( expected, SoulPowerRules.cardDue( unlocked, seen, ready, window ), "bits " + bits );
		}
		assertTrue( SoulPowerRules.cardDue( true, false, true, false ) );
		assertFalse( SoulPowerRules.cardDue( true, true, true, false ) );
	}
}
