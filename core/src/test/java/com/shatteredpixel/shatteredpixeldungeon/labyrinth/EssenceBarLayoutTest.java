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

class EssenceBarLayoutTest {

	@Test
	void topIsFiftyEightForDefaultInterface() {
		assertEquals( 58, EssenceBarLayout.topFor( 0, false ), 0.001f );
	}

	@Test
	void topIsSixForOtherInterfaceSizes() {
		assertEquals( 6, EssenceBarLayout.topFor( 1, false ), 0.001f );
		assertEquals( 6, EssenceBarLayout.topFor( 2, false ), 0.001f );
	}

	@Test
	void leftEdgeIsInsetPlusTwo() {
		assertEquals( 2, EssenceBarLayout.xFor( false, 300, 0, 0, 30 ), 0.001f );
		assertEquals( 12, EssenceBarLayout.xFor( false, 300, 10, 4, 30 ), 0.001f );
	}

	@Test
	void flippedSitsOnRightEdge() {
		assertEquals( 300 - 2 - 30, EssenceBarLayout.xFor( true, 300, 0, 0, 30 ), 0.001f );
		assertEquals( 300 - 4 - 2 - 30, EssenceBarLayout.xFor( true, 300, 10, 4, 30 ), 0.001f );
	}

	@Test
	void iconRowsStackDownFromThePill() {
		float first = EssenceBarLayout.iconTop( 58, 0 );
		float second = EssenceBarLayout.iconTop( 58, 1 );
		assertEquals( 58, first, 0.001f );
		assertEquals( EssenceBarLayout.ICON_SIZE + EssenceBarLayout.GAP, second - first, 0.001f );
	}

	@Test
	void flippedSmallInterfaceClearsMenuPaneAndDanger() {
		assertEquals( 46, EssenceBarLayout.topFor( 1, true ), 0.001f );
		assertEquals( 46, EssenceBarLayout.topFor( 2, true ), 0.001f );
		assertEquals( 58, EssenceBarLayout.topFor( 0, true ), 0.001f );
	}

	@Test
	void maxIconsCountsWhatFitsAboveTheLimit() {
		float top = EssenceBarLayout.iconTop( 58, 0 );
		float limit = EssenceBarLayout.iconTop( 58, 4 ) + EssenceBarLayout.ICON_SIZE;
		assertEquals( 5, EssenceBarLayout.maxIcons( 58, limit ) );
		assertEquals( 4, EssenceBarLayout.maxIcons( 58, limit - 1 ) );
		assertTrue( top < limit );
	}

	@Test
	void maxIconsNeverBelowTwo() {
		assertEquals( 2, EssenceBarLayout.maxIcons( 58, 0 ) );
		assertEquals( 2, EssenceBarLayout.maxIcons( 58, 60 ) );
	}

	@Test
	void bottomLimitLeavesRoomForToolbarAndLog() {
		assertEquals( 160 - 51, EssenceBarLayout.bottomLimit( 160, 0 ), 0.001f );
		assertEquals( 160 - 76, EssenceBarLayout.bottomLimit( 160, 1 ), 0.001f );
		assertEquals( 160 - 76, EssenceBarLayout.bottomLimit( 160, 2 ), 0.001f );
	}

	@Test
	void extraIconsWrapIntoNextColumn() {
		assertEquals( 0, EssenceBarLayout.columnOf( 2, 3 ) );
		assertEquals( 1, EssenceBarLayout.columnOf( 3, 3 ) );
		assertEquals( 0, EssenceBarLayout.rowOf( 3, 3 ) );
		assertEquals( 2, EssenceBarLayout.rowOf( 5, 3 ) );
		assertEquals( 1, EssenceBarLayout.columnOf( 5, 3 ) );
	}

	@Test
	void secondColumnSitsInsideTheFirst() {
		float left0 = EssenceBarLayout.iconX( false, 2, 34, 0 );
		float left1 = EssenceBarLayout.iconX( false, 2, 34, 1 );
		assertEquals( 2, left0, 0.001f );
		assertEquals( EssenceBarLayout.ICON_SIZE + EssenceBarLayout.GAP, left1 - left0, 0.001f );
		float right0 = EssenceBarLayout.iconX( true, 264, 34, 0 );
		float right1 = EssenceBarLayout.iconX( true, 264, 34, 1 );
		assertEquals( 264 + 34 - EssenceBarLayout.ICON_SIZE, right0, 0.001f );
		assertEquals( EssenceBarLayout.ICON_SIZE + EssenceBarLayout.GAP, right0 - right1, 0.001f );
	}

	//Heights below are the 720px landscape phone at zoom 4: 180 game pixels tall, 320 wide.
	private static final float H = 180f;
	private static final float W = 320f;

	@Test
	void debugButtonIsOnTheEssenceBarSideOfTheDefaultInterface() {
		assertEquals( 2, EssenceBarLayout.debugX( false, 0, W, 0, 0 ), 0.001f );
		assertEquals( 12, EssenceBarLayout.debugX( false, 0, W, 10, 4 ), 0.001f );
		assertEquals( W - 2 - EssenceBarLayout.DEBUG_WIDTH, EssenceBarLayout.debugX( true, 0, W, 0, 0 ), 0.001f );
		assertEquals( W - 4 - 2 - EssenceBarLayout.DEBUG_WIDTH, EssenceBarLayout.debugX( true, 0, W, 10, 4 ), 0.001f );
	}

	@Test
	void compactInterfaceKeepsTheLeftAboveTheStatusPane() {
		assertEquals( 2, EssenceBarLayout.debugX( false, 1, W, 0, 0 ), 0.001f );
		assertEquals( 2, EssenceBarLayout.debugX( false, 2, W, 0, 0 ), 0.001f );
	}

	@Test
	void compactFlippedTagsPushTheButtonPastTheTagColumn() {
		float x = EssenceBarLayout.debugX( true, 1, W, 6, 0 );
		assertEquals( EssenceBarLayout.TAG_SIZE + 6 + EssenceBarLayout.GAP, x, 0.001f );
		assertTrue( x >= EssenceBarLayout.TAG_SIZE + 6 );
	}

	@Test
	void debugButtonSitsJustBelowTheEssenceColumnLimit() {
		for (int size = 0; size <= 2; size++) {
			assertEquals( EssenceBarLayout.bottomLimit( H, size ) + EssenceBarLayout.GAP,
					EssenceBarLayout.debugTop( H, size, 0, 0 ), 0.001f );
		}
	}

	@Test
	void debugButtonNeverReachesTheToolbarOrStatusRow() {
		for (int size = 0; size <= 2; size++) {
			for (float insetBottom : new float[]{ 0, 6, 20 }) {
				for (float lift : new float[]{ 0, 12 }) {
					float top = EssenceBarLayout.debugTop( H, size, insetBottom, lift );
					float rowTop = size == 0 ? H - EssenceBarLayout.TOOLBAR_HEIGHT - insetBottom
							: H - EssenceBarLayout.STATUS_HEIGHT - lift - insetBottom;
					assertTrue( top + EssenceBarLayout.DEBUG_HEIGHT <= rowTop,
							"size " + size + " inset " + insetBottom + " lift " + lift );
				}
			}
		}
	}

	@Test
	void debugButtonFitsInsideTheReservedStripOnAShortScreen() {
		//the smallest landscape screen the game allows is 160 tall (PixelScene.MIN_HEIGHT_L)
		float top = EssenceBarLayout.debugTop( 160, 0, 0, 0 );
		assertTrue( top >= EssenceBarLayout.bottomLimit( 160, 0 ) );
		assertTrue( top + EssenceBarLayout.DEBUG_HEIGHT <= 160 - EssenceBarLayout.TOOLBAR_HEIGHT );
	}

	@Test
	void reservedStripsMatchTheirParts() {
		assertEquals( 51f, H - EssenceBarLayout.bottomLimit( H, 0 ), 0.001f );
		assertTrue( EssenceBarLayout.TOOLBAR_HEIGHT < 51f );
		assertTrue( EssenceBarLayout.STATUS_HEIGHT < 76f );
	}
}
