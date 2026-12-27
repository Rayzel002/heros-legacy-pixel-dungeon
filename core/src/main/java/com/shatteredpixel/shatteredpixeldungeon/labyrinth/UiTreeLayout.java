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

//UI inspector: where things are inside the Tree panel, and what a tap on it means. The panel is a header row, the page's
//rows and a navigation row, each 14 ui px tall (a thumb-sized target); no ScrollPane, so no camera or pointer area of its
//own to fight the inspector's. Pure.
final class UiTreeLayout {

	private UiTreeLayout() {}

	static final float ROW = 14f;
	static final float EXPANDER = 16f;
	private static final int MIN_ROWS = 3;
	private static final int MAX_ROWS = 8;

	//page up, page down, jump to the selection, find, previous match, next match
	static final String[] NAV = { "pgup", "pgdn", "sel", "find", "prev", "next" };

	enum Kind { NONE, NAME, EXPANDER, NAV }

	static final class Hit {
		final Kind kind;
		//row on the page (0-based), or -1
		final int row;
		final String nav;

		Hit( Kind kind, int row, String nav ) {
			this.kind = kind;
			this.row = row;
			this.nav = nav;
		}
	}

	static float height( int rowsPerPage ) {
		return ( rowsPerPage + 2 ) * ROW;
	}

	//About 8 rows on a portrait phone, fewer on a short screen: the panel stays under half the height.
	static int rowsPerPage( float uiH ) {
		int rows = (int)( ( uiH / 2f - 2 * ROW ) / ROW );
		return Math.max( MIN_ROWS, Math.min( MAX_ROWS, rows ) );
	}

	static float navX( float[] panel, int i ) {
		return panel[0] + i * panel[2] / NAV.length;
	}

	//depths and hasChildren describe the rows actually on this page.
	static Hit hit( float[] panel, int rowsPerPage, int[] depths, boolean[] hasChildren, float x, float y ) {
		Hit none = new Hit( Kind.NONE, -1, null );
		if (x < panel[0] || x >= panel[0] + panel[2] || y < panel[1] || y >= panel[1] + panel[3]) return none;
		if (y >= panel[1] + panel[3] - ROW) {
			int i = Math.min( NAV.length - 1, (int)( ( x - panel[0] ) / ( panel[2] / NAV.length ) ) );
			return new Hit( Kind.NAV, -1, NAV[i] );
		}
		float top = panel[1] + ROW;
		if (y < top) return none;
		int row = (int)( ( y - top ) / ROW );
		if (row >= rowsPerPage || row >= depths.length) return none;
		float expanderX = panel[0] + UiTree.indentOf( depths[row] );
		boolean onExpander = hasChildren[row] && x >= expanderX && x < expanderX + EXPANDER;
		return new Hit( onExpander ? Kind.EXPANDER : Kind.NAME, row, null );
	}
}
