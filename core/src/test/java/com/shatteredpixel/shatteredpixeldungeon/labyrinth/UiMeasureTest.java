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

import org.junit.jupiter.api.Test;

class UiMeasureTest {

	private static float[] r( float x, float y, float w, float h ) {
		return new float[]{ x, y, w, h };
	}

	@Test
	void sideBySideBoxesHaveAHorizontalGap() {
		UiMeasure.Result m = UiMeasure.between( r( 0, 0, 10, 10 ), r( 15, 3, 10, 10 ) );
		assertEquals( UiMeasure.Kind.GAP, m.dx.kind );
		assertEquals( 5f, m.dx.value, 0.001f );
		assertEquals( "gap 5", m.dx.text() );
		assertEquals( UiMeasure.Kind.OVERLAP, m.dy.kind );
		assertEquals( 7f, m.dy.value, 0.001f );
		assertEquals( "overlap 7", m.dy.text() );
	}

	@Test
	void boxesThatShareAnEdgeAreTouching() {
		UiMeasure.Result m = UiMeasure.between( r( 0, 0, 10, 10 ), r( 10, 20, 5, 5 ) );
		assertEquals( UiMeasure.Kind.TOUCH, m.dx.kind );
		assertEquals( "touching", m.dx.text() );
		assertEquals( "gap 10", m.dy.text() );
	}

	@Test
	void theOrderOfTheTwoBoxesDoesNotChangeTheGap() {
		assertEquals( 5f, UiMeasure.between( r( 15, 0, 10, 10 ), r( 0, 0, 10, 10 ) ).dx.value, 0.001f );
	}

	@Test
	void overlappingBoxesReportHowFar() {
		UiMeasure.Result m = UiMeasure.between( r( 0, 0, 10, 10 ), r( 6, 4, 10, 10 ) );
		assertEquals( "overlap 4", m.dx.text() );
		assertEquals( "overlap 6", m.dy.text() );
	}

	@Test
	void aBoxInsideAnotherReportsTheMarginsOnBothSides() {
		UiMeasure.Result m = UiMeasure.between( r( 0, 0, 100, 100 ), r( 10, 20, 30, 30 ) );
		assertEquals( UiMeasure.Kind.B_IN_A, m.dx.kind );
		assertEquals( "B in A (10 | 60)", m.dx.text() );
		assertEquals( "B in A (20 | 50)", m.dy.text() );
		UiMeasure.Result swapped = UiMeasure.between( r( 10, 20, 30, 30 ), r( 0, 0, 100, 100 ) );
		assertEquals( "A in B (10 | 60)", swapped.dx.text() );
	}

	@Test
	void identicalRangesCountAsInsideWithZeroMargins() {
		assertEquals( "A in B (0 | 0)", UiMeasure.between( r( 0, 0, 10, 10 ), r( 0, 5, 10, 10 ) ).dx.text() );
	}

	@Test
	void aGapGetsOneRulerBetweenTheFacingEdgesAtTheMiddleOfTheSharedSpan() {
		UiMeasure.Result m = UiMeasure.between( r( 0, 0, 10, 10 ), r( 15, 3, 10, 10 ) );
		float[] ruler = m.rulers.get( 0 );
		assertEquals( 10f, ruler[0], 0.001f );
		assertEquals( 6.5f, ruler[1], 0.001f );
		assertEquals( 15f, ruler[2], 0.001f );
		assertEquals( 6.5f, ruler[3], 0.001f );
	}

	@Test
	void aContainedBoxGetsTwoRulersPerAxis() {
		UiMeasure.Result m = UiMeasure.between( r( 0, 0, 100, 100 ), r( 10, 20, 30, 30 ) );
		assertEquals( 4, m.rulers.size() );
	}

	@Test
	void distancesToTheScreenEdgesAreLeftRightTopBottom() {
		float[] e = UiMeasure.edges( r( 114, 0, 46, 21 ), 160, 355 );
		assertEquals( 114f, e[0], 0.001f );
		assertEquals( 0f, e[1], 0.001f );
		assertEquals( 0f, e[2], 0.001f );
		assertEquals( 334f, e[3], 0.001f );
	}

	@Test
	void theEdgeLineShowsInsetRelativeNumbersOnlyWhenThereAreInsets() {
		assertEquals( "L114 R0 T0 B334", UiMeasure.edgeLine( r( 114, 0, 46, 21 ), 160, 355, new float[]{ 0, 0, 0, 0 } ) );
		assertEquals( "L114 R0 T6 B334 | in insets L110 R0 T0 B334",
				UiMeasure.edgeLine( r( 114, 6, 46, 15 ), 160, 355, new float[]{ 4, 6, 0, 0 } ) );
	}
}
