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

	//Game-pixel screens: 400x180 is a 21:9 phone at interface size 0 (zoom 6), 480x216 is the compact interface.
	private static final float[][] LANDSCAPE = { { 400, 180 }, { 480, 216 }, { 360, 160 } };

	@Test
	void portraitIsAWindowTallerThanWideOnTheDefaultInterface() {
		assertTrue( EssenceBarLayout.isPortrait( 160, 355, 0 ) );
		assertFalse( EssenceBarLayout.isPortrait( 400, 180, 0 ) );
		assertFalse( EssenceBarLayout.isPortrait( 180, 400, 1 ) );
		//a square screen is not wider than tall, so PixelScene.landscape() is false
		assertTrue( EssenceBarLayout.isPortrait( 160, 160, 0 ) );
	}

	@Test
	void landscapeButtonSitsRightOfTheBossBarAtTheTop() {
		assertEquals( 400 / 2f + 76, EssenceBarLayout.debugX( 400, 180, 0, 0 ), 0.001f );
		assertEquals( 480 / 2f + 76, EssenceBarLayout.debugX( 480, 216, 1, 0 ), 0.001f );
		//a tall, narrow screen at the compact interface still counts as landscape; the menu pane clamp wins there
		assertEquals( 180 - 46 - EssenceBarLayout.DEBUG_WIDTH, EssenceBarLayout.debugX( 180, 400, 1, 0 ), 0.001f );
	}

	@Test
	void landscapeButtonStopsBeforeTheMenuPane() {
		float x = EssenceBarLayout.debugX( 400, 180, 0, 60 );
		assertEquals( 400 - 60 - 46 - EssenceBarLayout.DEBUG_WIDTH, x, 0.001f );
		assertEquals( 400 / 2f + 76, EssenceBarLayout.debugX( 400, 180, 0, 10 ), 0.001f );
	}

	@Test
	void landscapeTopIsTwoBelowTheMenuPaneTop() {
		//GameScene: screentop is the large top inset, minus 1 on interface size 0 when it is 0
		assertEquals( -1 + 2, EssenceBarLayout.debugTop( 400, 180, 0, 0 ), 0.001f );
		assertEquals( 0 + 2, EssenceBarLayout.debugTop( 480, 216, 0, 1 ), 0.001f );
		assertEquals( 9 + 2, EssenceBarLayout.debugTop( 400, 180, 9, 0 ), 0.001f );
	}

	@Test
	void portraitButtonHugsTheRightEdgeBelowTheDangerIndicator() {
		assertEquals( 160 - 0 - 32, EssenceBarLayout.debugX( 160, 355, 0, 0 ), 0.001f );
		assertEquals( 160 - 6 - 32, EssenceBarLayout.debugX( 160, 355, 0, 6 ), 0.001f );
		//screentop is -1 here; the danger indicator (MenuPane: y 22 + 16 high, from screentop) ends at 37
		float top = EssenceBarLayout.debugTop( 160, 355, 0, 0 );
		assertEquals( 40, top, 0.001f );
		assertTrue( top >= -1 + 21 + 1 + 16 );
	}

	@Test
	void portraitButtonClearsTheBossBarAndItsBuffs() {
		//the size 0 boss bar is 64 wide centred at y screentop+26 (GameScene:487); its buffs end near W/2 + 30
		for (float width : new float[]{ 135, 160, 180 }) {
			for (float insetRight : new float[]{ 0, 6 }) {
				float x = EssenceBarLayout.debugX( width, 355, 0, insetRight );
				if (insetRight == 0) assertTrue( x >= width / 2f + 32, "W " + width );
				assertTrue( x + EssenceBarLayout.DEBUG_WIDTH <= width - insetRight );
			}
		}
	}

	@Test
	void portraitButtonClearsTheFlippedEssenceBar() {
		//flipped tags put the bar on the right from y 58 (topFor size 0); the button ends at 40 + 14 = 54
		float top = EssenceBarLayout.debugTop( 160, 355, 0, 0 );
		assertTrue( top + EssenceBarLayout.DEBUG_HEIGHT <= EssenceBarLayout.topFor( 0, true ) );
		assertTrue( top + EssenceBarLayout.DEBUG_HEIGHT <= EssenceBarLayout.topFor( 0, false ) );
	}

	@Test
	void landscapeButtonNeverOverlapsTheBossBarItsBuffsOrTheMenuBox() {
		for (float[] screen : LANDSCAPE) {
			for (float insetRight : new float[]{ 0, 6, 20 }) {
				float x = EssenceBarLayout.debugX( screen[0], screen[1], 0, insetRight );
				//size>0 boss buff block ends at W/2 + 69; the size 0 boss bar ends at W/2 + 32
				assertTrue( x >= screen[0] / 2f + 69, screen[0] + " inset " + insetRight );
				//the menu pane with a challenge icon starts at W - iR - 46
				assertTrue( x + EssenceBarLayout.DEBUG_WIDTH <= screen[0] - insetRight - 46,
						screen[0] + " inset " + insetRight );
			}
		}
	}
}
