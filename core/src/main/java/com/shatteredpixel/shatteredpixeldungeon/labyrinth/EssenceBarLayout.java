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

//Where the essence bar sits on the screen. Pure numbers, tested without the game.
public final class EssenceBarLayout {

	public static final float ICON_SIZE = 16f;
	public static final float PILL_WIDTH = 40f;
	public static final float GAP = 2f;
	public static final float MARGIN = 2f;

	private EssenceBarLayout() {
	}

	//Rows reserved above the toolbar for the game log (3 lines of 7) and the toolbar itself (28).
	static final float BOTTOM_RESERVE_DEFAULT = 51f;
	//The compact interface keeps the status pane (39) at the bottom with a 5 line log above it.
	static final float BOTTOM_RESERVE_COMPACT = 76f;
	static final int MIN_PER_COLUMN = 2;

	//Top edge: under the status pane for the default interface. Otherwise near the top, or lower
	//on the right (flipped tags) so it clears the menu pane and its danger indicator.
	public static float topFor( int interfaceSize, boolean flipTags ) {
		if (interfaceSize == 0) return 58f;
		return flipTags ? 46f : 6f;
	}

	//The lowest y an icon may reach before it would run under the toolbar or the log.
	public static float bottomLimit( float screenHeight, int interfaceSize ) {
		return screenHeight - ( interfaceSize == 0 ? BOTTOM_RESERVE_DEFAULT : BOTTOM_RESERVE_COMPACT );
	}

	//How many icons fit in one column between the bar top and the limit; never fewer than two.
	public static int maxIcons( float barTop, float bottomLimit ) {
		int fit = (int) Math.floor( ( bottomLimit - iconTop( barTop, 0 ) + GAP ) / ( ICON_SIZE + GAP ) );
		return Math.max( MIN_PER_COLUMN, fit );
	}

	public static int columnOf( int index, int perColumn ) {
		return index / perColumn;
	}

	public static int rowOf( int index, int perColumn ) {
		return index % perColumn;
	}

	//Left edge of an icon in a column; later columns sit inward from the screen edge.
	public static float iconX( boolean flipTags, float barX, float barWidth, int column ) {
		float step = column * ( ICON_SIZE + GAP );
		return flipTags ? barX + barWidth - ICON_SIZE - step : barX + step;
	}

	//Left edge of a bar of this width: the left side, or the right side when the tags are flipped.
	public static float xFor( boolean flipTags, float screenWidth, float insetLeft, float insetRight, float width ) {
		return flipTags ? screenWidth - insetRight - MARGIN - width : insetLeft + MARGIN;
	}

	//Top edge of icon number index (0 based) in a bar whose top is barTop.
	public static float iconTop( float barTop, int index ) {
		return barTop + index * ( ICON_SIZE + GAP );
	}

	public static final float DEBUG_WIDTH = 30f;
	public static final float DEBUG_HEIGHT = 14f;
	//The boss bar's buff block (interface size > 0) ends at W/2 + 69; the button starts a little right of that.
	private static final float DEBUG_RIGHT_OF_CENTER = 76f;
	//The menu pane with a depth or challenge icon starts at about W - insetRight - 46 (GameScene.java:388, MenuPane).
	private static final float MENU_PANE_REACH = 46f;
	private static final float TOP_GAP = 2f;

	//Portrait spot P1: the right edge, just under the danger indicator (MenuPane.java:210: y 22..38 from screentop, in the
	//24 wide right column). The portrait boss bar is 64 wide at W/2 +- 32 and y 26..42 (GameScene.java:487), its buffs end near
	//W/2 + 30, so x >= W - 32 clears them when W >= 128 (PixelScene.MIN_WIDTH_P is 135). With flipped tags the essence bar
	//starts at y 58 (topFor), below this button's bottom edge at 54. Tags stack up from the bottom.
	private static final float PORTRAIT_FROM_RIGHT = 32f;
	private static final float PORTRAIT_TOP = 41f;

	//PixelScene.landscape(): a wide screen or any compact interface. Everything else is portrait.
	public static boolean isPortrait( float screenWidth, float screenHeight, int interfaceSize ) {
		return !( interfaceSize > 0 || screenWidth > screenHeight );
	}

	//Left edge of the debug button. Landscape (spot T1): right of the boss bar and its buffs, never past the menu pane;
	//the same for every interface size, flipped tags or toolbar. Portrait: spot P1 above.
	public static float debugX( float screenWidth, float screenHeight, int interfaceSize, float insetRight ) {
		if (isPortrait( screenWidth, screenHeight, interfaceSize )) return screenWidth - insetRight - PORTRAIT_FROM_RIGHT;
		return Math.min( screenWidth / 2f + DEBUG_RIGHT_OF_CENTER,
				screenWidth - insetRight - MENU_PANE_REACH - DEBUG_WIDTH );
	}

	//Top edge. screentop is what GameScene.create gives the menu pane (the large top inset, one higher on interface size 0
	//when there is no inset). Landscape sits just under it; portrait sits under the danger indicator (41 below it = 40).
	public static float debugTop( float screenWidth, float screenHeight, float largeInsetTop, int interfaceSize ) {
		float screentop = largeInsetTop;
		if (screentop == 0 && interfaceSize == 0) screentop--;
		return screentop + ( isPortrait( screenWidth, screenHeight, interfaceSize ) ? PORTRAIT_TOP : TOP_GAP );
	}
}
