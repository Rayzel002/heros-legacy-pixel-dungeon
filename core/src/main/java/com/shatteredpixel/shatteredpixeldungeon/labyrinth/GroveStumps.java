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

//The grove's small stumps and split logs as see-through overlays (GroveStumpTilemap), drawn over the floor and
//its rings so the ground runs on unbroken under them. Pure frame rules. Sheet labyrinth_grove_stumps.png, one
//row of 16x16 frames: 0 whole, 1 cracked, 2 split (any EMPTY_DECO), 3-4 alt whole and cracked. Giant cells are
//drawn by GiantStumpTilemap instead.
public class GroveStumps {

	static final String SHEET = "environment/custom_tiles/labyrinth_grove_stumps.png";

	private static final int WHOLE = 0, CRACKED = 1, SPLIT = 2, ALT = 3;
	//Same split as the rings' alt frames (DungeonTileSheet.tileVariance is 0-99).
	private static final int ALT_CHANCE = 50;

	static int frame( int terrain, boolean giant, int variance ) {
		if (giant) return -1;
		boolean alt = variance < ALT_CHANCE;
		switch (terrain) {
			case Terrain.STATUE: return alt ? ALT + WHOLE : WHOLE;
			case Terrain.STATUE_SP: return alt ? ALT + CRACKED : CRACKED;
			case Terrain.EMPTY_DECO: return SPLIT;
			default: return -1;
		}
	}

	static int[] frames( int[] map, int lair, byte[] variance ) {
		int[] frames = new int[map.length];
		for (int c = 0; c < map.length; c++) {
			frames[c] = frame( map[c], SanctuaryLayout.giantTopLeft( lair, c ) >= 0, variance[c] );
		}
		return frames;
	}

	//Re-picks one cell after its terrain changed. True when its frame changed.
	static boolean refresh( int[] frames, int[] map, int lair, byte[] variance, int cell ) {
		if (cell < 0 || cell >= frames.length) return false;
		int next = frame( map[cell], SanctuaryLayout.giantTopLeft( lair, cell ) >= 0, variance[cell] );
		if (frames[cell] == next) return false;
		frames[cell] = next;
		return true;
	}

	//Rows above a giant that its tall top may draw over (the top tilemap draws the nearest one today).
	static final int GIANT_TOP_ROWS = 2;

	//Every cell of the lair's starting map that a stump picture draws over: each small stump and the cell above it
	//(its top), each giant's cells, the rows above it and its whole 4x3 root spill window. Built from the same
	//helpers the tilemaps use. Decor such as leaf litter must stay off these cells.
	static boolean[] pictureCells( int lair ) {
		int[] map = SanctuaryLayout.lairTiles( lair );
		int w = SanctuaryLayout.lairWidth( lair ), h = SanctuaryLayout.lairHeight( lair );
		boolean[] covered = new boolean[map.length];
		int[] small = frames( map, lair, new byte[map.length] );
		for (int c = 0; c < map.length; c++) {
			if (small[c] < 0) continue;
			covered[c] = true;
			if (c - w >= 0) covered[c - w] = true;
		}
		for (int tl : SanctuaryLayout.giantTopLefts( lair )) {
			for (int c : SanctuaryLayout.giantCells( lair, tl )) covered[c] = true;
			for (int c : GiantStumps.wallSkipCells( tl, w )) if (c >= 0) covered[c] = true;
			for (int row = 1; row <= GIANT_TOP_ROWS; row++) {
				for (int col = 0; col < 2; col++) {
					int c = tl - row * w + col;
					if (c >= 0) covered[c] = true;
				}
			}
			for (int row = 0; row < GiantStumps.SPILL_ROWS; row++) {
				for (int col = 0; col < GiantStumps.SPILL_COLUMNS; col++) {
					int c = GiantStumps.spillCell( col, row, tl % w - 1, tl / w, w, h );
					if (c >= 0) covered[c] = true;
				}
			}
		}
		return covered;
	}
}
