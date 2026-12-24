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
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class FootprintRulesTest {

	private static final float SIZE = 16f;
	private static final float EPS = 0.001f;

	//Ray, 2026-12-23: a step leaves both feet, like the walking hero, not one foot per cell
	@Test
	void aStepLeavesTwoPrints() {
		assertEquals( 2, FootprintRules.pair( 1, 0, SIZE ).length );
	}

	@Test
	void walkingEastPutsTheRightFootSouthAndTheLeftFootNorth() {
		float[][] feet = FootprintRules.pair( 1, 0, SIZE );
		float[] left = feet[0], right = feet[1];

		assertTrue( right[1] > 0f );
		assertTrue( left[1] < 0f );
		assertEquals( -right[1], left[1], EPS );
	}

	@Test
	void walkingNorthPutsTheRightFootEast() {
		float[][] feet = FootprintRules.pair( 0, -1, SIZE );

		assertTrue( feet[1][0] > 0f );
		assertTrue( feet[0][0] < 0f );
	}

	@Test
	void theRightFootIsAHalfStrideAheadOfTheLeft() {
		float[][] east = FootprintRules.pair( 1, 0, SIZE );
		assertTrue( east[1][0] > east[0][0] );

		float[][] south = FootprintRules.pair( 0, 1, SIZE );
		assertTrue( south[1][1] > south[0][1] );
	}

	@Test
	void bothFeetStayInsideTheCellTheHeroLeft() {
		int[][] steps = { {1,0}, {-1,0}, {0,1}, {0,-1}, {1,1}, {-1,1}, {1,-1}, {-1,-1} };
		for (int[] st : steps) {
			for (float[] foot : FootprintRules.pair( st[0], st[1], SIZE )) {
				//print half-length is 2.5 px, so the centre stays 2.5 px from the edge
				assertTrue( Math.abs( foot[0] ) <= SIZE / 2f - 2.5f, "x " + foot[0] );
				assertTrue( Math.abs( foot[1] ) <= SIZE / 2f - 2.5f, "y " + foot[1] );
			}
		}
	}

	@Test
	void feetAreAsFarApartOnDiagonalsAsOnStraightSteps() {
		float[][] straight = FootprintRules.pair( 1, 0, SIZE );
		float[][] diagonal = FootprintRules.pair( 1, 1, SIZE );

		float straightGap = (float) Math.hypot( straight[1][0] - straight[0][0], straight[1][1] - straight[0][1] );
		float diagonalGap = (float) Math.hypot( diagonal[1][0] - diagonal[0][0], diagonal[1][1] - diagonal[0][1] );
		assertEquals( straightGap, diagonalGap, EPS );
	}

	@Test
	void aStandingStepGivesNoNan() {
		for (float[] foot : FootprintRules.pair( 0, 0, SIZE )) {
			assertEquals( 0f, foot[0], EPS );
			assertEquals( 0f, foot[1], EPS );
		}
	}

	@Test
	void angleFollowsTheHeading() {
		assertEquals( 0f, FootprintRules.angle( 1, 0 ), EPS );
		assertEquals( 90f, FootprintRules.angle( 0, 1 ), EPS );
		assertEquals( 180f, Math.abs( FootprintRules.angle( -1, 0 ) ), EPS );
		assertEquals( -90f, FootprintRules.angle( 0, -1 ), EPS );
	}

	@Test
	void onlyRealWalksOnSnowLeavePrints() {
		assertTrue( FootprintRules.leavesPrint( 10, 11, false ) );
		assertFalse( FootprintRules.leavesPrint( -1, 11, false ) );
		assertFalse( FootprintRules.leavesPrint( 11, 11, false ) );
		assertFalse( FootprintRules.leavesPrint( 10, 11, true ) ); //left a road cell: nothing to press into
	}

	@Test
	void printsHoldBrieflyThenFadeToNothing() {
		assertEquals( FootprintRules.START_ALPHA, FootprintRules.alpha( FootprintRules.LIFETIME ), EPS );
		assertEquals( FootprintRules.START_ALPHA, FootprintRules.alpha( FootprintRules.LIFETIME - FootprintRules.HOLD / 2f ), EPS );
		float fade = FootprintRules.LIFETIME - FootprintRules.HOLD;
		assertEquals( FootprintRules.START_ALPHA, FootprintRules.alpha( fade ), EPS );
		assertEquals( FootprintRules.START_ALPHA / 2f, FootprintRules.alpha( fade / 2f ), EPS );
		assertEquals( 0f, FootprintRules.alpha( 0f ), EPS );
		assertEquals( 0f, FootprintRules.alpha( -0.5f ), EPS );
		//Ray 2026-12-23: lingered too long
		assertTrue( FootprintRules.LIFETIME >= 2f && FootprintRules.LIFETIME <= 2.5f );
		assertTrue( FootprintRules.HOLD > 0f && FootprintRules.HOLD < FootprintRules.LIFETIME / 2f );
	}

	//Ray, 2026-12-23: the prints looked like hard rectangles. The stamp is a small foot-shaped mask.
	@Test
	void theStampHasTransparentCornersAndADarkCentre() {
		float[][] m = FootprintRules.stampMask();
		assertEquals( FootprintRules.STAMP_WIDTH, m.length );
		assertEquals( FootprintRules.STAMP_LENGTH, m[0].length );
		int w = m.length - 1, l = m[0].length - 1;
		assertEquals( 0f, m[0][0], EPS );
		assertEquals( 0f, m[0][l], EPS );
		assertEquals( 0f, m[w][0], EPS );
		assertEquals( 0f, m[w][l], EPS );

		float max = 0f;
		for (float[] row : m) for (float v : row) {
			assertTrue( v >= 0f && v <= 1f );
			max = Math.max( max, v );
		}
		assertEquals( 1f, max, EPS );
		//the middle row holds the darkest pixels, the outer rows are lighter
		for (int x = 0; x <= l; x++) {
			assertTrue( m[1][x] >= m[0][x] );
			assertTrue( m[1][x] >= m[w][x] );
		}
	}

	@Test
	void theStampIsSymmetricAcrossTheHeading() {
		float[][] m = FootprintRules.stampMask();
		for (int x = 0; x < m[0].length; x++) assertEquals( m[0][x], m[m.length - 1][x], EPS );
	}

	@Test
	void theStampMaskIsACopy() {
		FootprintRules.stampMask()[1][1] = 0f;
		assertEquals( 1f, FootprintRules.stampMask()[1][1], EPS );
	}

	//Ray, 2026-12-23: the 0x3E4860 prints were too dark. A fresh print on the town snow (0xA9B1B8)
	//should land about one shade under the snow's own shading (0x929AA2): a dent, not a hole.
	@Test
	void aFreshPrintIsASoftDentInTheSnow() {
		int snow = FootprintRules.SNOW;
		for (int shift = 0; shift <= 16; shift += 8) {
			int s = (snow >> shift) & 0xFF;
			int c = (FootprintRules.COLOR >> shift) & 0xFF;
			float shown = c * FootprintRules.START_ALPHA + s * (1f - FootprintRules.START_ALPHA);
			float darker = s - shown;
			assertTrue( darker >= 18f && darker <= 40f, "channel " + shift + " darker by " + darker );
		}
	}

	@Test
	void thePrintIsACoolerShadeThanTheSnow() {
		int r = (FootprintRules.COLOR >> 16) & 0xFF, b = FootprintRules.COLOR & 0xFF;
		assertTrue( b > r );
	}
}
