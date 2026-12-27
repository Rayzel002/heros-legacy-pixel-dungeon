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

import org.junit.jupiter.api.Test;

class UiTreeLayoutTest {

	private static final float[] PANEL = { 2, 100, 156, 140 };

	@Test
	void thePanelHasAHeaderRowsAndANavigationRowOfFourteenPixels() {
		assertEquals( ( 8 + 2 ) * 14f, UiTreeLayout.height( 8 ), 0.001f );
	}

	@Test
	void portraitGetsEightRowsAndLandscapeFewer() {
		assertEquals( 8, UiTreeLayout.rowsPerPage( 355 ) );
		assertEquals( 4, UiTreeLayout.rowsPerPage( 180 ) );
		assertTrue( UiTreeLayout.rowsPerPage( 100 ) >= 3 );
	}

	@Test
	void aTapOnTheNameSelectsAndATapOnTheExpanderToggles() {
		//row 0 is below the header: y 114..128; depth 0 so the expander is x 2..18
		UiTreeLayout.Hit name = UiTreeLayout.hit( PANEL, 8, new int[]{ 0, 0, 0 }, new boolean[]{ true, true, false }, 60, 120 );
		assertEquals( UiTreeLayout.Kind.NAME, name.kind );
		assertEquals( 0, name.row );
		UiTreeLayout.Hit expander = UiTreeLayout.hit( PANEL, 8, new int[]{ 0, 0, 0 }, new boolean[]{ true, true, false }, 8, 120 );
		assertEquals( UiTreeLayout.Kind.EXPANDER, expander.kind );
	}

	@Test
	void theExpanderMovesWithTheIndentAndLeavesSmallRowsAlone() {
		//row 1 at depth 2: the expander is x 14..30
		UiTreeLayout.Hit inside = UiTreeLayout.hit( PANEL, 8, new int[]{ 0, 2, 0 }, new boolean[]{ true, true, false }, 20, 135 );
		assertEquals( UiTreeLayout.Kind.EXPANDER, inside.kind );
		assertEquals( 1, inside.row );
		UiTreeLayout.Hit left = UiTreeLayout.hit( PANEL, 8, new int[]{ 0, 2, 0 }, new boolean[]{ true, true, false }, 5, 135 );
		assertEquals( UiTreeLayout.Kind.NAME, left.kind );
	}

	@Test
	void aRowWithoutChildrenHasNoExpander() {
		UiTreeLayout.Hit h = UiTreeLayout.hit( PANEL, 8, new int[]{ 0, 0, 0 }, new boolean[]{ true, true, false }, 8, 148 );
		assertEquals( UiTreeLayout.Kind.NAME, h.kind );
		assertEquals( 2, h.row );
	}

	@Test
	void theHeaderAndEmptyRowsAndOutsideHitNothing() {
		int[] depth = { 0, 0 };
		boolean[] kids = { false, false };
		assertEquals( UiTreeLayout.Kind.NONE, UiTreeLayout.hit( PANEL, 8, depth, kids, 50, 105 ).kind );
		assertEquals( UiTreeLayout.Kind.NONE, UiTreeLayout.hit( PANEL, 8, depth, kids, 50, 190 ).kind );
		assertEquals( UiTreeLayout.Kind.NONE, UiTreeLayout.hit( PANEL, 8, depth, kids, 300, 120 ).kind );
	}

	@Test
	void theNavigationRowHasSixButtonsAcrossTheWidth() {
		float navTop = PANEL[1] + PANEL[3] - 14f;
		String[] ids = UiTreeLayout.NAV;
		assertEquals( 6, ids.length );
		for (int i = 0; i < ids.length; i++) {
			float x = UiTreeLayout.navX( PANEL, i ) + 1;
			UiTreeLayout.Hit h = UiTreeLayout.hit( PANEL, 8, new int[0], new boolean[0], x, navTop + 3 );
			assertEquals( UiTreeLayout.Kind.NAV, h.kind );
			assertEquals( ids[i], h.nav );
		}
	}
}
