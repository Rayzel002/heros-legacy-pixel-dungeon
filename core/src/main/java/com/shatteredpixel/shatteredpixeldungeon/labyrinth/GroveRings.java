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

//Pure rules for the grove's wood rings: the floor at the foot of the trunk wall shows heartwood grain, one band
//for cells 1 step from a wall and one for cells 2 steps away (Chebyshev distance). Each band has 8 directions
//and a 50% alt, laid out as in art/dungeon/grove/floor_wood.px; labyrinth_grove_rings.png repeats those 32
//frames four times: bare, with leaf litter, with ferns, with trampled ferns.
//
//Pick rule (STATE.md): at distance d, a side (N/S/W/E) holds a wall when any cell of its strip, the d-ring cells
//straight across with |offset| < d, is a wall. North and south together cancel, as do west and east. The rest
//read N/S first, then E/W. With no side left, the first ring corner (NW, NE, SW, SE) holding a wall decides.
public class GroveRings {

	public static final int BANDS = 32;
	public static final int LITTER = 32;
	public static final int FERN = 64;
	public static final int TRAMPLED = 96;

	//Frame order of each band in floor_wood.px; each direction is followed by its alt.
	private static final String[] DIRECTIONS = { "N", "S", "E", "W", "NE", "NW", "SE", "SW" };

	private static final int ALT_CHANCE = 50;

	//Cells that count as wall for the rings: trunk walls, doors and the entrance. Stumps and split logs do not.
	static boolean wallLike( int terrain ) {
		switch (terrain) {
			case Terrain.WALL: case Terrain.WALL_DECO: case Terrain.SECRET_DOOR:
			case Terrain.DOOR: case Terrain.OPEN_DOOR: case Terrain.LOCKED_DOOR: case Terrain.HERO_LKD_DR:
			case Terrain.CRYSTAL_DOOR: case Terrain.ENTRANCE: case Terrain.ENTRANCE_SP:
				return true;
			default:
				return false;
		}
	}

	static boolean[] wallMap( int[] map ) {
		boolean[] wall = new boolean[map.length];
		for (int i = 0; i < map.length; i++) wall[i] = wallLike( map[i] );
		return wall;
	}

	private static boolean wallAt( boolean[] wall, int w, int h, int x, int y ) {
		return x < 0 || y < 0 || x >= w || y >= h || wall[y * w + x];
	}

	//1 or 2 when a wall lies that many steps away (8 directions), else 0.
	static int distance( boolean[] wall, int w, int h, int cell ) {
		int x = cell % w, y = cell / w;
		for (int d = 1; d <= 2; d++) {
			for (int j = -d; j <= d; j++) {
				for (int i = -d; i <= d; i++) {
					if (wallAt( wall, w, h, x + i, y + j )) return d;
				}
			}
		}
		return 0;
	}

	static String orientation( boolean[] wall, int w, int h, int cell, int d ) {
		int x = cell % w, y = cell / w;
		boolean n = false, s = false, west = false, e = false;
		for (int i = -d + 1; i < d; i++) {
			n |= wallAt( wall, w, h, x + i, y - d );
			s |= wallAt( wall, w, h, x + i, y + d );
			west |= wallAt( wall, w, h, x - d, y + i );
			e |= wallAt( wall, w, h, x + d, y + i );
		}
		if (n && s) n = s = false;
		if (west && e) west = e = false;
		String dir = ( n ? "N" : s ? "S" : "" ) + ( e ? "E" : west ? "W" : "" );
		if (!dir.isEmpty()) return dir;
		if (wallAt( wall, w, h, x - d, y - d )) return "NW";
		if (wallAt( wall, w, h, x + d, y - d )) return "NE";
		if (wallAt( wall, w, h, x - d, y + d )) return "SW";
		if (wallAt( wall, w, h, x + d, y + d )) return "SE";
		return "N";
	}

	static String frameName( int index ) {
		int band = index / 16 + 1;
		String dir = DIRECTIONS[( index % 16 ) / 2];
		return "band" + band + "_" + dir + ( index % 2 == 1 ? "_alt" : "" );
	}

	private static int layer( int terrain ) {
		switch (terrain) {
			//stumps and split logs are see-through overlays (GroveStumpTilemap, GiantStumpTilemap) on this floor
			case Terrain.EMPTY: case Terrain.STATUE: case Terrain.STATUE_SP: case Terrain.EMPTY_DECO: return 0;
			case Terrain.GRASS: return LITTER;
			case Terrain.HIGH_GRASS: return FERN;
			case Terrain.FURROWED_GRASS: return TRAMPLED;
			default: return -1;
		}
	}

	//The rings frame for a cell, or -1 when it shows none (not a floor that takes a ring, or too far from a wall).
	static int frame( boolean[] wall, int w, int h, int cell, int terrain, int variance ) {
		int layer = layer( terrain );
		if (layer < 0) return -1;
		int d = distance( wall, w, h, cell );
		if (d == 0) return -1;
		String dir = orientation( wall, w, h, cell, d );
		int index = 0;
		while (!DIRECTIONS[index].equals( dir )) index++;
		boolean alt = variance < ALT_CHANCE;
		return layer + ( d - 1 ) * 16 + index * 2 + ( alt ? 1 : 0 );
	}

	//Re-picks one cell after its terrain changed (a stump split, a fern trampled). True when its frame changed.
	//Walls never change in a lair, so no other cell's band moves.
	static boolean refresh( int[] frames, int[] map, int w, int h, byte[] variance, int cell ) {
		if (cell < 0 || cell >= frames.length) return false;
		int next = frame( wallMap( map ), w, h, cell, map[cell], variance[cell] );
		if (frames[cell] == next) return false;
		frames[cell] = next;
		return true;
	}

	//Frames for a whole map; variance is DungeonTileSheet.tileVariance.
	static int[] frames( int[] map, int w, int h, byte[] variance ) {
		boolean[] wall = wallMap( map );
		int[] frames = new int[map.length];
		for (int cell = 0; cell < map.length; cell++) {
			frames[cell] = frame( wall, w, h, cell, map[cell], variance[cell] );
		}
		return frames;
	}
}
