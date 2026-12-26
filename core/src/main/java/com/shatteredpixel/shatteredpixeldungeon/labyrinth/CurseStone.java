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

//The cursed stone of the Mother's room (phase two): violet veins along the joints of the room's floor. The sheet
//(tools/pixelart/export_mother.py) holds, for each of the floor's 16 sub-tiles, 16 copies whose cracks thin out on the sides
//that border clean stone, then 16 one-turn warning frames. Pure rules, no scene.
final class CurseStone {

	private CurseStone() {}

	static final String TEXTURE = "environment/custom_tiles/labyrinth_cursed_stone.png";

	//Taper mask bits: set when that side borders clean stone (or the map's edge).
	static final int LEFT = 1, RIGHT = 2, TOP = 4, BOTTOM = 8;
	private static final int MASKS = 16, SUBS = 16;
	static final int WARN_BASE = SUBS * MASKS;
	static final int FRAMES = WARN_BASE + SUBS;

	//The warning's pulse (build B, paused): weaker than the curse tile itself.
	static final float WARN_MIN = 0.25f, WARN_MAX = 0.6f;
	private static final float WARN_PERIOD = 0.8f;

	//The cursed frame for the cell at x, y with this taper mask.
	static int frame( int x, int y, int cleanMask ) {
		return MotherRoomTiles.floorFrame( x, y ) * MASKS + ( cleanMask & ( MASKS - 1 ) );
	}

	//The warning frame for the cell at x, y (no taper: hairlines only).
	static int warnFrame( int x, int y ) {
		return WARN_BASE + MotherRoomTiles.floorFrame( x, y );
	}

	//Which sides of this cell border stone that is not cursed; rows never wrap.
	static int cleanMask( boolean[] cursed, int width, int cell ) {
		int x = cell % width;
		int mask = 0;
		if (x == 0 || !cursed[cell - 1]) mask |= LEFT;
		if (x == width - 1 || !cursed[cell + 1]) mask |= RIGHT;
		if (cell - width < 0 || !cursed[cell - width]) mask |= TOP;
		if (cell + width >= cursed.length || !cursed[cell + width]) mask |= BOTTOM;
		return mask;
	}

	//The frame of every cell (-1 where the stone is clean).
	static int[] frames( boolean[] cursed, int width ) {
		int[] frames = new int[cursed.length];
		for (int cell = 0; cell < cursed.length; cell++) {
			frames[cell] = cursed[cell] ? frame( cell % width, cell / width, cleanMask( cursed, width, cell ) ) : -1;
		}
		return frames;
	}

	//The warning's alpha at time t: a sine between WARN_MIN and WARN_MAX.
	static float warnAlpha( float t ) {
		float wave = 0.5f + 0.5f * (float) Math.sin( 2 * Math.PI * t / WARN_PERIOD );
		return WARN_MIN + ( WARN_MAX - WARN_MIN ) * wave;
	}
}
