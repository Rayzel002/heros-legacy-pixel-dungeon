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
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.Test;

class UiAnchorsTest {

	@Test
	void theMenuPaneAtSixtyWideIsAnchoredToTheRightEdge() {
		assertEquals( "x = W - w (right)", UiAnchors.xAnchor( 114, 46, 160, 0, 0 ) );
		assertEquals( "y = 0 (top)", UiAnchors.yAnchor( 0, 21, 355, 0, 0 ) );
	}

	@Test
	void aBoxCentredWithinOnePixelSaysCentred() {
		assertEquals( "x = (W - w) / 2 (centred)", UiAnchors.xAnchor( 48, 64, 160, 0, 0 ) );
		assertEquals( "x = (W - w) / 2 (centred)", UiAnchors.xAnchor( 47.5f, 64, 160, 0, 0 ) );
		assertEquals( "y = (H - h) / 2 (centred)", UiAnchors.yAnchor( 170, 15, 355, 0, 0 ) );
	}

	@Test
	void theToolbarIsAnchoredToTheBottomWithTheInsetTermWhenThereIsOne() {
		assertEquals( "y = H - h (bottom)", UiAnchors.yAnchor( 329, 26, 355, 0, 0 ) );
		assertEquals( "y = H - iB - h (bottom)", UiAnchors.yAnchor( 323, 26, 355, 0, 6 ) );
	}

	@Test
	void nonZeroInsetsAppearInTheFormula() {
		assertEquals( "x = iL", UiAnchors.xAnchor( 10, 30, 160, 10, 4 ) );
		assertEquals( "x = iL + 5", UiAnchors.xAnchor( 15, 30, 160, 10, 4 ) );
		assertEquals( "x = W - iR - w - 26 (right)", UiAnchors.xAnchor( 100, 30, 160, 0, 4 ) );
		assertEquals( "y = iT + 3 (top)", UiAnchors.yAnchor( 13, 20, 355, 10, 0 ) );
	}

	@Test
	void aRightAnchorPrintsTheGapFromTheRightEdge() {
		assertEquals( "x = W - w - 5 (right)", UiAnchors.xAnchor( 105, 50, 160, 0, 0 ) );
		assertEquals( "y = H - h - 4 (bottom)", UiAnchors.yAnchor( 300, 51, 355, 0, 0 ) );
	}

	@Test
	void aFullWidthOrFullHeightBoxSaysSoBeforeTheCentreCheck() {
		assertEquals( "x = 0, full width", UiAnchors.xAnchor( 0, 160, 160, 0, 0 ) );
		assertEquals( "x = iL, full width", UiAnchors.xAnchor( 6, 150, 160, 6, 4 ) );
		assertEquals( "y = 0, full height", UiAnchors.yAnchor( 0, 355, 355, 0, 0 ) );
	}

	@Test
	void aNegativeOffsetIsWrittenWithAMinus() {
		assertEquals( "x = iL - 3", UiAnchors.xAnchor( 7, 30, 160, 10, 4 ) );
		assertEquals( "y = iT - 2 (top)", UiAnchors.yAnchor( 8, 20, 355, 10, 0 ) );
		assertEquals( "x = -3", UiAnchors.xAnchor( -3, 30, 160, 0, 0 ) );
	}

	@Test
	void aPlainLeftOffsetNeedsNoInsetTerm() {
		assertEquals( "x = 2", UiAnchors.xAnchor( 2, 40, 160, 0, 0 ) );
	}

	@Test
	void briefDropsTheParenthesis() {
		assertEquals( "x = W - w - 3", UiAnchors.brief( "x = W - w - 3 (right)" ) );
		assertEquals( "x = 2", UiAnchors.brief( "x = 2" ) );
		assertEquals( "x = (W - w) / 2", UiAnchors.brief( "x = (W - w) / 2 (centred)" ) );
		assertEquals( "y = (H - h) / 2", UiAnchors.brief( "y = (H - h) / 2 (centred)" ) );
	}

	private static UiAnchors.Rect rect( String name, float x, float y, float w, float h ) {
		return new UiAnchors.Rect( name, x, y, w, h );
	}

	@Test
	void theLogSitsTwoPixelsAboveTheToolbar() {
		List<UiAnchors.Rect> others = new ArrayList<>();
		others.add( rect( "Toolbar", 0, 329, 160, 26 ) );
		assertEquals( "above Toolbar (gap 2)", UiAnchors.neighbours( new float[]{ 0, 302, 160, 25 }, others ) );
	}

	@Test
	void sideBySideBoxesReportLeftAndRight() {
		List<UiAnchors.Rect> others = new ArrayList<>();
		others.add( rect( "Toolbar: search", 38, 329, 20, 26 ) );
		assertEquals( "right of Toolbar: search (gap 1)", UiAnchors.neighbours( new float[]{ 59, 329, 20, 26 }, others ) );
		assertEquals( "left of Toolbar: search (gap 1)", UiAnchors.neighbours( new float[]{ 17, 329, 20, 26 }, others ) );
	}

	@Test
	void anIsolatedBoxHasNoNeighbours() {
		List<UiAnchors.Rect> others = new ArrayList<>();
		others.add( rect( "Far", 100, 200, 20, 20 ) );
		assertEquals( "", UiAnchors.neighbours( new float[]{ 0, 0, 10, 10 }, others ) );
	}

	@Test
	void aBoxNeedsToShareASpanToTouch() {
		List<UiAnchors.Rect> others = new ArrayList<>();
		others.add( rect( "Diagonal", 50, 12, 20, 20 ) );
		assertEquals( "", UiAnchors.neighbours( new float[]{ 0, 0, 49, 10 }, others ) );
	}

	@Test
	void atMostTwoClosestNeighboursAreListed() {
		List<UiAnchors.Rect> others = new ArrayList<>();
		others.add( rect( "A", 0, 12, 50, 5 ) );
		others.add( rect( "B", 0, -6, 50, 5 ) );
		others.add( rect( "C", 51, 0, 5, 10 ) );
		assertTrue( UiAnchors.neighbours( new float[]{ 0, 0, 50, 10 }, others ).split( ", " ).length <= 2 );
	}
}
