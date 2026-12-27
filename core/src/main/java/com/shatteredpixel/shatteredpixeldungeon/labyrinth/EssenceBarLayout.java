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
	//Toolbar.java: btnInventory is built 24 x 26 and the toolbar takes its height. Within BOTTOM_RESERVE_DEFAULT (51)
	//that leaves 25 for the 3 line game log above it.
	public static final float TOOLBAR_HEIGHT = 26f;
	//GameScene.create: the compact status pane is 39 tall at the bottom (lifted by the Soul Power strip); the
	//5 line log sits above it, which is the rest of BOTTOM_RESERVE_COMPACT (76).
	public static final float STATUS_HEIGHT = 39f;
	//Tag.SIZE: the attack, loot, action and resume tags are 24 wide and stack on the flipped-tags side.
	public static final float TAG_SIZE = 24f;

	//Left edge of the debug button. Default interface: on the essence bar's side (the tags take the other side, above
	//the toolbar). Compact interfaces: the status pane fills the bottom left whatever the tag side, so the button
	//stays left, and clear of the tag column when the tags are flipped onto that side. The toolbar flip does not
	//matter: the button sits above the whole toolbar row.
	public static float debugX( boolean flipTags, int interfaceSize, float screenWidth, float insetLeft, float insetRight ) {
		if (interfaceSize == 0) return xFor( flipTags, screenWidth, insetLeft, insetRight, DEBUG_WIDTH );
		return flipTags ? insetLeft + TAG_SIZE + GAP : insetLeft + MARGIN;
	}

	//Top edge of the debug button: the top of the strip between the essence column limit and the toolbar (or status
	//pane), so it covers the oldest, fading game log lines rather than the newest. Never lower than the row below.
	public static float debugTop( float screenHeight, int interfaceSize, float insetBottom, float statusLift ) {
		float rowTop = interfaceSize == 0 ? screenHeight - TOOLBAR_HEIGHT - insetBottom
				: screenHeight - STATUS_HEIGHT - statusLift - insetBottom;
		return Math.min( bottomLimit( screenHeight, interfaceSize ) + GAP, rowTop - DEBUG_HEIGHT );
	}
}
