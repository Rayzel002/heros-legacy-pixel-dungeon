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

class DebugPagingTest {

	@Test
	void emptyListHasOnePage() {
		assertEquals( 1, DebugPaging.pageCount( 0, 5 ) );
	}

	@Test
	void pageCountRoundsUp() {
		assertEquals( 1, DebugPaging.pageCount( 5, 5 ) );
		assertEquals( 2, DebugPaging.pageCount( 6, 5 ) );
		assertEquals( 4, DebugPaging.pageCount( 20, 6 ) );
	}

	@Test
	void sliceBoundsOfFirstMiddleAndLastPage() {
		assertEquals( 0, DebugPaging.start( 0, 5 ) );
		assertEquals( 5, DebugPaging.end( 0, 12, 5 ) );
		assertEquals( 5, DebugPaging.start( 1, 5 ) );
		assertEquals( 10, DebugPaging.end( 1, 12, 5 ) );
		assertEquals( 12, DebugPaging.end( 2, 12, 5 ) );
	}

	@Test
	void clampKeepsPageInRange() {
		assertEquals( 0, DebugPaging.clamp( -3, 12, 5 ) );
		assertEquals( 2, DebugPaging.clamp( 9, 12, 5 ) );
		assertEquals( 0, DebugPaging.clamp( 4, 0, 5 ) );
	}

	@Test
	void navigationOnlyWhereThereIsSomewhereToGo() {
		assertFalse( DebugPaging.hasPrev( 0 ) );
		assertTrue( DebugPaging.hasNext( 0, 12, 5 ) );
		assertTrue( DebugPaging.hasPrev( 1 ) );
		assertFalse( DebugPaging.hasNext( 2, 12, 5 ) );
		assertFalse( DebugPaging.hasNext( 0, 5, 5 ) );
	}


	@Test
	void shortListsStayOnOnePageWithTheBackRow() {
		assertEquals( 6, DebugPaging.sizeFor( 6, true, 7 ) );
		assertEquals( 1, DebugPaging.pageCount( 6, DebugPaging.sizeFor( 6, true, 7 ) ) );
		assertEquals( 5, DebugPaging.sizeFor( 7, true, 7 ) );
	}

	@Test
	void theMainPageHasNoBackRowSoItMayUseEveryRow() {
		assertEquals( 7, DebugPaging.sizeFor( 7, false, 7 ) );
		assertEquals( 5, DebugPaging.sizeFor( 8, false, 7 ) );
		assertEquals( 8, DebugPaging.sizeFor( 8, false, 8 ) );
	}

	@Test
	void tallerScreensGetBiggerPages() {
		assertEquals( 9, DebugPaging.sizeFor( 20, true, 11 ) );
	}

	@Test
	void emptyListStillGetsASize() {
		assertEquals( 1, DebugPaging.sizeFor( 0, true, 7 ) );
	}

	@Test
	void backRowSharesTheSlotOfThePreviousRow() {
		assertTrue( DebugPaging.hasLeftNav( 0, true ) );
		assertFalse( DebugPaging.hasLeftNav( 0, false ) );
		assertTrue( DebugPaging.hasLeftNav( 1, false ) );
		assertTrue( DebugPaging.leftNavIsBack( 0, true ) );
		assertFalse( DebugPaging.leftNavIsBack( 1, true ) );
	}

	@Test
	void rowsThatFitFollowTheScreenHeight() {
		//frame 12 + padding 8 + title 11 = 31, then 20 per row
		assertEquals( 7, DebugPaging.rowsFitting( 180 ) );
		assertEquals( 6, DebugPaging.rowsFitting( 160 ) );
		assertEquals( 16, DebugPaging.rowsFitting( 360 ) );
	}

	@Test
	void rowsThatFitNeverDropBelowTheFloor() {
		assertEquals( DebugPaging.MIN_ROWS, DebugPaging.rowsFitting( 40 ) );
		assertEquals( DebugPaging.MIN_ROWS, DebugPaging.rowsFitting( 0 ) );
	}

	@Test
	void theWindowAlwaysFitsTheScreenItWasSizedFor() {
		for (int height = 160; height <= 400; height++) {
			int rows = DebugPaging.rowsFitting( height );
			float window = DebugPaging.FRAME + DebugPaging.PADDING + DebugPaging.TITLE_HEIGHT + 20f * rows;
			assertTrue( window <= height, height + " tall, " + rows + " rows = " + window );
		}
	}

	@Test
	void noPageEverExceedsTheRowBudget() {
		for (int maxRows = DebugPaging.MIN_ROWS; maxRows <= 16; maxRows++) {
			for (int total = 0; total <= 80; total++) {
				for (boolean back : new boolean[]{ true, false }) {
					int size = DebugPaging.sizeFor( total, back, maxRows );
					int pages = DebugPaging.pageCount( total, size );
					for (int page = 0; page < pages; page++) {
						int rows = DebugPaging.rowsOnPage( page, total, size, back );
						assertTrue( rows <= maxRows, maxRows + " budget, " + total + " entries, page " + page + ": " + rows );
					}
				}
			}
		}
	}

	@Test
	void everyEntryIsShownExactlyOnce() {
		for (int total = 0; total <= 40; total++) {
			int size = DebugPaging.sizeFor( total, true, 7 );
			int shown = 0;
			for (int page = 0; page < DebugPaging.pageCount( total, size ); page++) {
				shown += DebugPaging.end( page, total, size ) - DebugPaging.start( page, size );
			}
			assertEquals( total, shown );
		}
	}
}
