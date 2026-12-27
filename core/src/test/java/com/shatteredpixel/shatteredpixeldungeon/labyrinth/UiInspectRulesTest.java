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

import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.Test;

class UiInspectRulesTest {

	// ---- bounds ----

	@Test
	void plainBoxIsItsOwnFields() {
		float[] b = UiInspectRules.bounds( 10, 20, 4, 6, 0, 0, 1, 1, 0 );
		assertArrayEquals4( b, 10, 20, 4, 6 );
	}

	@Test
	void scaleTwoAroundAnOriginGrowsAroundThatOrigin() {
		float[] b = UiInspectRules.bounds( 10, 20, 4, 6, 2, 3, 2, 2, 0 );
		assertArrayEquals4( b, 8, 17, 8, 12 );
	}

	@Test
	void negativeScaleIsNormalisedToAPositiveBox() {
		float[] b = UiInspectRules.bounds( 10, 20, 4, 6, 0, 0, -1, 1, 0 );
		assertArrayEquals4( b, 6, 20, 4, 6 );
	}

	@Test
	void ninetyDegreesAroundTheCentreSwapsWidthAndHeight() {
		float[] b = UiInspectRules.bounds( 0, 0, 10, 4, 5, 2, 1, 1, 90 );
		assertArrayEquals4( b, 3, -3, 4, 10 );
	}

	private static void assertArrayEquals4( float[] b, float x, float y, float w, float h ) {
		assertEquals( 4, b.length );
		assertEquals( x, b[0], 0.001f );
		assertEquals( y, b[1], 0.001f );
		assertEquals( w, b[2], 0.001f );
		assertEquals( h, b[3], 0.001f );
	}

	// ---- colours ----

	@Test
	void layerColoursAreStableAndNeighboursDiffer() {
		for (int layer = 0; layer < 30; layer++) {
			int a = UiInspectRules.layerColour( layer, UiRecord.Kind.VISUAL );
			assertEquals( a, UiInspectRules.layerColour( layer, UiRecord.Kind.COMPONENT ) );
			assertNotEquals( a, UiInspectRules.layerColour( layer + 1, UiRecord.Kind.VISUAL ) );
			assertEquals( 0, a >>> 24, "colour is plain RGB" );
		}
	}

	@Test
	void hitAreasAreAlwaysMagenta() {
		assertEquals( 0xFF00FF, UiInspectRules.layerColour( 3, UiRecord.Kind.HIT ) );
		assertEquals( 0xFF00FF, UiInspectRules.layerColour( 9, UiRecord.Kind.HIT ) );
	}

	// ---- filter ----

	private static UiRecord rec( int layer, boolean world, boolean effVisible, UiRecord.Kind kind ) {
		return UiRecordTestSupport.make( layer, world, effVisible, kind );
	}

	private List<UiRecord> sample() {
		List<UiRecord> all = new ArrayList<>();
		all.add( rec( 0, false, true, UiRecord.Kind.VISUAL ) );
		all.add( rec( 0, true, true, UiRecord.Kind.VISUAL ) );
		all.add( rec( 1, false, false, UiRecord.Kind.VISUAL ) );
		all.add( rec( 1, false, false, UiRecord.Kind.HIT ) );
		all.add( rec( 2, true, true, UiRecord.Kind.GROUP ) );
		return all;
	}

	@Test
	void filterByModeKeepsUiWorldOrBoth() {
		assertEquals( 3, UiInspectRules.filter( sample(), -1, UiInspectRules.Mode.UI, true ).size() );
		assertEquals( 2, UiInspectRules.filter( sample(), -1, UiInspectRules.Mode.WORLD, true ).size() );
		assertEquals( 5, UiInspectRules.filter( sample(), -1, UiInspectRules.Mode.BOTH, true ).size() );
	}

	@Test
	void hiddenElementsAreDroppedUnlessAskedForButHitAreasStay() {
		List<UiRecord> shown = UiInspectRules.filter( sample(), -1, UiInspectRules.Mode.BOTH, false );
		assertEquals( 4, shown.size() );
		boolean hit = false;
		for (UiRecord r : shown) hit |= r.kind == UiRecord.Kind.HIT;
		assertTrue( hit );
	}

	@Test
	void filterByLayerKeepsOnlyThatLayer() {
		List<UiRecord> one = UiInspectRules.filter( sample(), 0, UiInspectRules.Mode.BOTH, true );
		assertEquals( 2, one.size() );
		for (UiRecord r : one) assertEquals( 0, r.layer );
	}

	@Test
	void offScreenRecordsAreNeverShown() {
		UiRecord off = UiRecordTestSupport.offScreen( 0 );
		List<UiRecord> in = new ArrayList<>();
		in.add( off );
		assertTrue( UiInspectRules.filter( in, -1, UiInspectRules.Mode.BOTH, true ).isEmpty() );
	}

	@Test
	void layerCountsFollowTheFilter() {
		int[] counts = UiInspectRules.layerCounts( sample(), 4, UiInspectRules.Mode.UI, false );
		assertEquals( 1, counts[0] );
		assertEquals( 1, counts[1] );
		assertEquals( 0, counts[2] );
		assertEquals( 0, counts[3] );
	}

	// ---- layer stepping ----

	@Test
	void nextLayerSkipsEmptyLayersAndWrapsThroughAll() {
		int[] counts = { 2, 0, 3, 0 };
		assertEquals( 0, UiInspectRules.nextLayer( counts, -1, 1 ) );
		assertEquals( 2, UiInspectRules.nextLayer( counts, 0, 1 ) );
		assertEquals( -1, UiInspectRules.nextLayer( counts, 2, 1 ) );
		assertEquals( 2, UiInspectRules.nextLayer( counts, -1, -1 ) );
		assertEquals( -1, UiInspectRules.nextLayer( counts, 0, -1 ) );
		assertEquals( 0, UiInspectRules.nextLayer( counts, 2, -1 ) );
	}

	@Test
	void nextLayerWithNothingToStepToStaysOnAll() {
		assertEquals( -1, UiInspectRules.nextLayer( new int[]{ 0, 0 }, -1, 1 ) );
		assertEquals( -1, UiInspectRules.nextLayer( new int[0], -1, -1 ) );
	}

	// ---- strip ----

	private static final UiInspectRules.Edge BOTTOM = UiInspectRules.Edge.BOTTOM;
	private static final UiInspectRules.Edge TOP = UiInspectRules.Edge.TOP;

	private static int rowCount( UiInspectRules.Strip s ) {
		java.util.Set<Float> ys = new java.util.HashSet<>();
		for (UiInspectRules.Cell c : s.cells) ys.add( c.y );
		return ys.size();
	}

	private static List<String> ids( UiInspectRules.Strip s ) {
		List<String> out = new ArrayList<>();
		for (UiInspectRules.Cell c : s.cells) out.add( c.id );
		return out;
	}

	private static UiInspectRules.Strip strip( float w, boolean extras, int page ) {
		return UiInspectRules.stripLayout( BOTTOM, w, 355, false, extras, page );
	}

	@Test
	void portraitHasAPrimaryRowAndASecondRowOfSixToSevenButtons() {
		UiInspectRules.Strip s = strip( 160, false, 0 );
		assertEquals( 2, rowCount( s ) );
		assertEquals( java.util.Arrays.asList( "up", "exp", "label", "info", "problems", "close",
				"view", "free", "pick", "copy", "dump", "more", "collapse" ), ids( s ) );
		assertEquals( 29f, s.h, 0.001f );
	}

	@Test
	void everyButtonIsAtLeastSixteenByFourteenAndTheRowsFillTheWidth() {
		for (boolean extras : new boolean[]{ false, true }) {
			for (int page = 0; page < 3; page++) {
				UiInspectRules.Strip s = strip( 160, extras, page );
				checkInside( s, 160, 355 );
				float[] rowRight = new float[4];
				for (UiInspectRules.Cell c : s.cells) {
					assertTrue( c.w >= 16f && c.h >= 14f, c.id + " " + c.w + "x" + c.h );
					int row = Math.round( ( c.y - s.y ) / 15f );
					rowRight[row] = Math.max( rowRight[row], c.x + c.w );
				}
				for (int r = 0; r < rowCount( s ); r++) assertEquals( 160f, rowRight[r], 0.01f, "row " + r );
			}
		}
	}

	@Test
	void theOptionsOpenAsOnePagedRowSoPortraitNeverShowsMoreThanThreeRows() {
		for (int page = 0; page < 3; page++) {
			UiInspectRules.Strip s = strip( 160, true, page );
			assertEquals( 3, rowCount( s ), "page " + page );
			assertEquals( 3 * 14f + 2f, s.h, 0.001f );
		}
	}

	@Test
	void everyOptionIsOnExactlyOnePageAndEachPageHasAPager() {
		int pages = UiInspectRules.optionPageCount( 160 );
		assertTrue( pages >= 2 );
		java.util.Set<String> seen = new java.util.HashSet<>();
		for (int page = 0; page < pages; page++) {
			List<String> pageIds = ids( strip( 160, true, page ) );
			assertTrue( pageIds.contains( UiInspectRules.PAGER ), "pager on page " + page );
			for (String id : UiInspectRules.optionPage( 160, page )) assertTrue( seen.add( id ), id + " twice" );
		}
		assertEquals( UiInspectRules.OPTIONS.length, seen.size() );
	}

	@Test
	void anOutOfRangePageIsClampedAndOnAWideScreenEverythingIsOnePage() {
		assertEquals( ids( strip( 160, true, 2 ) ), ids( strip( 160, true, 99 ) ) );
		assertEquals( 1, UiInspectRules.optionPageCount( 400 ) );
		assertFalse( ids( strip( 400, true, 0 ) ).contains( UiInspectRules.PAGER ) );
	}

	@Test
	void aWideScreenKeepsTheTwoStripRowsAsOneRow() {
		UiInspectRules.Strip s = strip( 400, false, 0 );
		assertEquals( 1, rowCount( s ) );
		checkInside( s, 400, 355 );
		assertEquals( 2, rowCount( strip( 400, true, 0 ) ) );
	}

	@Test
	void aNarrowScreenMovesTheCollapseButtonIntoTheOptionsToKeepTheMinimumSizes() {
		for (float w : new float[]{ 135f, 140f, 153f }) {
			UiInspectRules.Strip s = strip( w, false, 0 );
			checkInside( s, w, 355 );
			assertFalse( ids( s ).contains( UiInspectRules.COLLAPSE ), "w " + w );
			for (UiInspectRules.Cell c : s.cells) assertTrue( c.w >= 16f && c.h >= 14f, "w " + w + " " + c.id + " " + c.w );
			boolean found = false;
			for (int page = 0; page < UiInspectRules.optionPageCount( w ); page++) {
				found |= UiInspectRules.optionPage( w, page ).contains( UiInspectRules.COLLAPSE );
				for (UiInspectRules.Cell c : strip( w, true, page ).cells) assertTrue( c.w >= 16f, "w " + w + " page " + page + " " + c.id );
			}
			assertTrue( found, "collapse is on an options page at w " + w );
		}
		assertTrue( ids( strip( 160, false, 0 ) ).contains( UiInspectRules.COLLAPSE ), "room enough at 160" );
	}

	@Test
	void collapsedStripIsATwentyByFourteenTabBottomLeftOrTopLeft() {
		UiInspectRules.Strip s = UiInspectRules.stripLayout( BOTTOM, 160, 355, true, false );
		assertEquals( 1, s.cells.size() );
		UiInspectRules.Cell tab = s.cells.get( 0 );
		assertEquals( UiInspectRules.TAB, tab.id );
		assertEquals( 20f, tab.w, 0.001f );
		assertEquals( 14f, tab.h, 0.001f );
		assertEquals( 0f, tab.x, 0.001f );
		assertEquals( 355f, tab.y + tab.h, 0.001f );
		assertEquals( 0f, UiInspectRules.stripLayout( TOP, 160, 355, true, false ).cells.get( 0 ).y, 0.001f );
	}

	@Test
	void openedStripDocksToTheChosenEdge() {
		UiInspectRules.Strip bottom = UiInspectRules.stripLayout( BOTTOM, 160, 355, false, false );
		UiInspectRules.Strip top = UiInspectRules.stripLayout( TOP, 160, 355, false, false );
		assertEquals( 355f, bottom.y + bottom.h, 0.001f );
		assertEquals( 0f, top.y, 0.001f );
	}

	@Test
	void cellsNeverOverlapOnEitherEdgeWidthOrPage() {
		for (UiInspectRules.Edge edge : UiInspectRules.Edge.values()) {
			for (float w : new float[]{ 135f, 160f, 229f, 230f, 400f }) {
				for (boolean extras : new boolean[]{ false, true }) {
					for (int page = 0; page < UiInspectRules.optionPageCount( w ); page++) {
						UiInspectRules.Strip s = UiInspectRules.stripLayout( edge, w, 355, false, extras, page );
						checkInside( s, w, 355 );
						for (int i = 0; i < s.cells.size(); i++) {
							for (int j = i + 1; j < s.cells.size(); j++) {
								assertFalse( overlap( s.cells.get( i ), s.cells.get( j ) ), edge + " w" + w + " page " + page + " " + i + "," + j );
							}
						}
					}
				}
			}
		}
	}

	@Test
	void edgesFlip() {
		assertEquals( TOP, BOTTOM.other() );
		assertEquals( BOTTOM, TOP.other() );
	}

	@Test
	void stripHitTestFindsTheCellUnderAPoint() {
		UiInspectRules.Strip s = UiInspectRules.stripLayout( TOP, 400, 180, false, false );
		UiInspectRules.Cell first = s.cells.get( 0 );
		assertEquals( first.id, s.cellAt( first.x + 1, first.y + 1 ) );
		assertEquals( null, s.cellAt( 399, 179 ) );
	}

	private static boolean overlap( UiInspectRules.Cell a, UiInspectRules.Cell b ) {
		return a.x < b.x + b.w && b.x < a.x + a.w && a.y < b.y + b.h && b.y < a.y + a.h;
	}

	private static void checkInside( UiInspectRules.Strip s, float w, float h ) {
		assertTrue( s.x >= 0 && s.y >= 0 && s.x + s.w <= w + 0.001f && s.y + s.h <= h + 0.001f, "block on screen" );
		for (UiInspectRules.Cell c : s.cells) {
			assertTrue( c.x >= s.x - 0.001f && c.x + c.w <= s.x + s.w + 0.001f, c.id + " inside block x" );
			assertTrue( c.y >= s.y - 0.001f && c.y + c.h <= s.y + s.h + 0.001f, c.id + " inside block y" );
		}
	}

	// ---- panel placement ----

	private static boolean overlaps( float[] a, float[] b ) {
		return a[0] < b[0] + b[2] && b[0] < a[0] + a[2] && a[1] < b[1] + b[3] && b[1] < a[1] + a[3];
	}

	private static float[] sel( float x, float y, float w, float h ) {
		return new float[]{ x, y, w, h };
	}

	@Test
	void portraitPanelGoesToTheBottomWhenTheSelectionIsAtTheTop() {
		float[] p = UiInspectRules.panelPlace( sel( 0, 0, 80, 40 ), 160, 355, BOTTOM, 29, 32 );
		assertEquals( 156f, p[2], 0.001f );
		assertEquals( 2f, p[0], 0.001f );
		//stacked above the strip on the bottom edge
		assertEquals( 355f - 29f - 1f - 32f, p[1], 0.001f );
		assertFalse( overlaps( p, sel( 0, 0, 80, 40 ) ) );
	}

	@Test
	void portraitPanelGoesToTheTopWhenTheSelectionIsAtTheBottom() {
		float[] p = UiInspectRules.panelPlace( sel( 0, 329, 160, 26 ), 160, 355, BOTTOM, 29, 32 );
		assertEquals( 0f, p[1], 0.001f );
		assertFalse( overlaps( p, sel( 0, 329, 160, 26 ) ) );
	}

	@Test
	void portraitPanelForAMiddleSelectionNeverCoversIt() {
		float[] s = sel( 40, 160, 80, 30 );
		float[] p = UiInspectRules.panelPlace( s, 160, 355, BOTTOM, 29, 32 );
		assertFalse( overlaps( p, s ) );
	}

	@Test
	void aTallSelectionPutsThePanelOnTheSideWithMoreRoom() {
		float[] s = sel( 0, 100, 160, 230 );
		float[] p = UiInspectRules.panelPlace( s, 160, 355, BOTTOM, 14, 32 );
		//100 free above, 25 below
		assertEquals( 0f, p[1], 0.001f );
	}

	@Test
	void landscapePanelSitsInTheOppositeQuadrant() {
		float[] topLeft = UiInspectRules.panelPlace( sel( 10, 10, 40, 20 ), 400, 180, BOTTOM, 14, 32 );
		assertTrue( topLeft[0] + topLeft[2] / 2f > 200 && topLeft[1] > 90, "bottom right" );
		assertTrue( topLeft[2] <= 200f );
		float[] topRight = UiInspectRules.panelPlace( sel( 340, 10, 40, 20 ), 400, 180, BOTTOM, 14, 32 );
		assertTrue( topRight[0] + topRight[2] / 2f < 200 && topRight[1] > 90, "bottom left" );
		float[] bottomLeft = UiInspectRules.panelPlace( sel( 10, 140, 40, 20 ), 400, 180, TOP, 14, 32 );
		assertTrue( bottomLeft[0] + bottomLeft[2] / 2f > 200 && bottomLeft[1] < 90, "top right" );
		float[] bottomRight = UiInspectRules.panelPlace( sel( 340, 140, 40, 20 ), 400, 180, TOP, 14, 32 );
		assertTrue( bottomRight[0] + bottomRight[2] / 2f < 200 && bottomRight[1] < 90, "top left" );
	}

	@Test
	void whenBothSpotsOverlapATallSelectionThePanelTakesTheOneThatCoversLess() {
		//more room below (15) than above (5), so BOTTOM is tried first; it would cover 67 rows, the top spot only 62
		float[] s = sel( 0, 5, 160, 335 );
		float[] p = UiInspectRules.panelPlace( s, 160, 355, BOTTOM, 14, 67 );
		assertEquals( 0f, p[1], 0.001f );
		//with the first choice covering less, it stays
		float[] t = sel( 0, 20, 160, 330 );
		assertEquals( 0f, UiInspectRules.panelPlace( t, 160, 355, BOTTOM, 14, 67 )[1], 0.001f );
	}

	private static float overlapArea( float[] a, float[] b ) {
		float w = Math.min( a[0] + a[2], b[0] + b[2] ) - Math.max( a[0], b[0] );
		float h = Math.min( a[1] + a[3], b[1] + b[3] ) - Math.max( a[1], b[1] );
		return w > 0 && h > 0 ? w * h : 0;
	}

	@Test
	void panelStaysOnScreen() {
		for (float y = 0; y < 330; y += 30) {
			float[] p = UiInspectRules.panelPlace( sel( 20, y, 60, 20 ), 160, 355, BOTTOM, 29, 32 );
			assertTrue( p[0] >= 0 && p[1] >= 0 && p[0] + p[2] <= 160 && p[1] + p[3] <= 355, "y=" + y );
		}
	}

	// ---- names ----

	@Test
	void classNamesMarkAnonymousClasses() {
		Object anon = new Object() {};
		assertEquals( "Object~", UiInspectRules.className( anon.getClass() ) );
		assertEquals( "String", UiInspectRules.className( String.class ) );
	}
}
