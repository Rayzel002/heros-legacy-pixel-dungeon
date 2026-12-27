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

//Page arithmetic for the debug lists, so a long list never runs off a phone screen. Pure.
final class DebugPaging {

	//How many rows a debug window may show, from the real window code:
	//- Window puts a frame round the content: Chrome.Type.WINDOW is NinePatch(.., margin 6), so 6 + 6 = 12 (FRAME);
	//- WndOptions lays out MARGIN 2, the title, 2*MARGIN, the body (empty here), 2*MARGIN, the rows, and resizes to
	//  pos - MARGIN: 2 + 4 + 4 - 2 = 8 (PADDING) plus the title block;
	//- the title is a size 9 text block, taken as 11 tall (TITLE_HEIGHT; one line, the heading is kept short);
	//- a row is BUTTON_HEIGHT 18 + MARGIN 2 = 20, and N rows add 20N (the last margin is inside PADDING's -2).
	//So the window is FRAME + PADDING + TITLE_HEIGHT + 20N tall and must fit the screen height in game pixels
	//(PixelScene.uiCamera.height): 180 tall gives 7 rows, 160 (PixelScene.MIN_HEIGHT_L) gives 6, desktop gives many.
	static final float FRAME = 12f;
	static final float PADDING = 8f;
	static final float TITLE_HEIGHT = 11f;
	static final float ROW = 20f;
	static final int MIN_ROWS = 4;

	static int rowsFitting( float screenHeight ) {
		return Math.max( MIN_ROWS, (int) Math.floor( ( screenHeight - FRAME - PADDING - TITLE_HEIGHT ) / ROW ) );
	}

	private DebugPaging() {}

	static int pageCount( int total, int size ) {
		return Math.max( 1, ( total + size - 1 ) / size );
	}

	static int clamp( int page, int total, int size ) {
		return Math.max( 0, Math.min( page, pageCount( total, size ) - 1 ) );
	}

	static int start( int page, int size ) {
		return page * size;
	}

	static int end( int page, int total, int size ) {
		return Math.min( total, ( page + 1 ) * size );
	}

	static boolean hasPrev( int page ) {
		return page > 0;
	}

	static boolean hasNext( int page, int total, int size ) {
		return page < pageCount( total, size ) - 1;
	}

	//A list that fits in one page with its Back row is shown whole; a longer one is cut into pages of maxRows - 2
	//entries (the left row and Next take the other two). The main page has no Back row, so it may use every row.
	static int sizeFor( int total, boolean hasBack, int maxRows ) {
		int single = hasBack ? maxRows - 1 : maxRows;
		return total <= single ? Math.max( 1, total ) : maxRows - 2;
	}

	//The left navigation row: Back on the first page of a list that has one, Previous on every later page.
	static boolean hasLeftNav( int page, boolean hasBack ) {
		return page > 0 || hasBack;
	}

	static boolean leftNavIsBack( int page, boolean hasBack ) {
		return page == 0 && hasBack;
	}

	//Entry rows plus navigation rows on one page.
	static int rowsOnPage( int page, int total, int size, boolean hasBack ) {
		int entries = end( page, total, size ) - start( page, size );
		return entries + ( hasLeftNav( page, hasBack ) ? 1 : 0 ) + ( hasNext( page, total, size ) ? 1 : 0 );
	}
}
