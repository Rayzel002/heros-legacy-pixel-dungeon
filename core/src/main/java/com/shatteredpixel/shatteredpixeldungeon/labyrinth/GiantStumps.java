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

import com.shatteredpixel.shatteredpixeldungeon.levels.Terrain;

//The giant stump picture (lair 0, NW and SE pillars): one drawing over a giant's 2x2 cells. Pure frame rules.
//Sheet labyrinth_grove_giant.png, 16x16 frames, 4 columns (quarters NW, NE, SW, SE) by 5 rows: 0 whole, 1 cracked,
//2 split (see-through quarters over the floor and rings, picked by each cell's terrain), 3 whole top, 4 cracked
//top (the tall top drawn above characters in the two cells over the giant's top row, NW/NE columns only). Row 5
//is unused (64x96); the roots around the giant come from the separate spill sheet.
public class GiantStumps {

	static final String SHEET = "environment/custom_tiles/labyrinth_grove_giant.png";
	static final int COLUMNS = 4;

	static final int NW = 0, NE = 1, SW = 2, SE = 3;

	private static final int ROW_WHOLE = 0, ROW_CRACKED = 1, ROW_SPLIT = 2, ROW_WHOLE_OVER = 3, ROW_CRACKED_OVER = 4;

	//Which quarter of the giant at topLeft this cell is, or -1 when it is outside the giant.
	static int quarter( int topLeft, int width, int cell ) {
		int dx = cell % width - topLeft % width, dy = cell / width - topLeft / width;
		if (dx < 0 || dx > 1 || dy < 0 || dy > 1) return -1;
		return dy * 2 + dx;
	}

	static int groundFrame( int quarter, int terrain ) {
		if (quarter < 0 || quarter >= COLUMNS) return -1;
		switch (terrain) {
			case Terrain.STATUE: return ROW_WHOLE * COLUMNS + quarter;
			case Terrain.STATUE_SP: return ROW_CRACKED * COLUMNS + quarter;
			case Terrain.EMPTY_DECO: return ROW_SPLIT * COLUMNS + quarter;
			default: return -1;
		}
	}

	//The top over a cell above the giant: column 0 above the NW quarter, 1 above NE; terrainBelow is the giant's
	//cell under it. A split giant has no top.
	static int overFrame( int column, int terrainBelow ) {
		if (column != NW && column != NE) return -1;
		switch (terrainBelow) {
			case Terrain.STATUE: return ROW_WHOLE_OVER * COLUMNS + column;
			case Terrain.STATUE_SP: return ROW_CRACKED_OVER * COLUMNS + column;
			default: return -1;
		}
	}

	//Cells where Shattered's walls layer would draw a small stump's top (STATUE_OVERHANG over the cell below):
	//the two above the giant and its own top row. The giant's picture replaces them.
	static int[] wallSkipCells( int topLeft, int width ) {
		return new int[]{ topLeft - width, topLeft - width + 1, topLeft, topLeft + 1 };
	}

	static final String SPILL_SHEET = "environment/custom_tiles/labyrinth_grove_giant_spill.png";

	//The root spill around a giant: a 4x3 window (columns x-1..x+2, rows y..y+2 from the giant's top-left (x,y)),
	//sheet labyrinth_grove_giant_spill.png cell for cell. The middle 2x2 are the quarters and show none; the 8
	//outer cells show roots only on passable floor (not wall, door, stump or split logs).
	static final int SPILL_COLUMNS = 4, SPILL_ROWS = 3;

	//The map cell under a spill window cell (window top-left at tileX, tileY), or -1 when it lies off the map
	//(a giant on an edge): never wrapped onto another row.
	static int spillCell( int col, int row, int tileX, int tileY, int width, int height ) {
		int x = tileX + col, y = tileY + row;
		if (x < 0 || y < 0 || x >= width || y >= height) return -1;
		return y * width + x;
	}

	static int spillFrame( int col, int row, int terrain ) {
		if (col < 0 || col >= SPILL_COLUMNS || row < 0 || row >= SPILL_ROWS) return -1;
		if (row < 2 && col >= 1 && col <= 2) return -1;
		if (terrain < 0 || terrain >= Terrain.flags.length) return -1;
		if (( Terrain.flags[terrain] & Terrain.PASSABLE ) == 0 || GroveRings.wallLike( terrain )) return -1;
		if (HornfatherRules.isPillar( terrain ) || terrain == Terrain.EMPTY_DECO) return -1;
		return row * SPILL_COLUMNS + col;
	}

	//The giantstumptilemap text key (before _name / _desc), or null when the level's own text fits (split logs).
	static String textKey( int terrain ) {
		switch (terrain) {
			case Terrain.STATUE: return "whole";
			case Terrain.STATUE_SP: return "cracked";
			default: return null;
		}
	}
}
