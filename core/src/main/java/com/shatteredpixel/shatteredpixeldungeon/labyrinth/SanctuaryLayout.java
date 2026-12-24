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

//The Sanctuary hub's cells (the hall, see HallLayout, which holds its map) and the lairs' maps, parsed from ASCII
//art. Pure data, so it can be tested without the engine. The hub methods below only forward to the hall; the
//lair maps (the shared template and the quarry) live here.
public class SanctuaryLayout {

	public static final int WIDTH = HallLayout.WIDTH;
	public static final int HEIGHT = HallLayout.HEIGHT;

	public static int entranceCell() {
		return HallLayout.entranceCell();
	}

	//The stair's foot: open ground two cells below the way back to the town, where a hero from the town or a
	//revived hero stands.
	public static int arrivalCell() {
		return HallLayout.arrivalCell();
	}

	//False for a hub saved before the hall: its cells no longer match this layout.
	public static boolean hasCurrentSize( int width, int height ) {
		return HallLayout.hasCurrentSize( width, height );
	}

	public static int gateCell( int lair ) {
		return HallLayout.gateCell( lair );
	}

	public static int keeperCell() {
		return HallLayout.keeperCell();
	}

	public static int[] tiles() {
		return HallLayout.tiles();
	}

	// ---- the lair template, shared by all six lairs ----

	//# wall   . open ground   o pillar (a whole stump in the quarry)   E the way back to the hub   B the beast
	//d a descendant
	//L a locked door (quarry only)
	private static final String[] LAIR = {
			"###############",
			"#.............#",
			"#......B......#",
			"#.............#",
			"#..o.......o..#",
			"#.............#",
			"#..d.......d..#",
			"#.............#",
			"#......d......#",
			"#.............#",
			"#..o.......o..#",
			"#.............#",
			"#.............#",
			"#.............#",
			"#######E#######",
			"###############"
	};

	// ---- the quarry: lair 0 only, a hollow stump grove. Ram beetles guard a locked door; behind it the
	// Hornfather's round room ----

	//The beetle room (rows 15-21) is entered from the south. Its door (L, row 14) stays locked until the last
	//beetle dies. The boss room (rows 1-13) is round (Painter.fillEllipse 13x13) with four 2x2 sap stumps around
	//the beast in the centre: every diagonal from it ends in a stump 3 tiles away, each stump's outer ring corner
	//is trunk wall, and the nub at row 12 walls off the door column so no charge runs straight at the door.
	//Extra symbols: , leaf litter (GRASS)   " ferns (HIGH_GRASS, never in the boss room: they block the charge's
	//sight)   w a knotted trunk face (WALL_DECO, never on the portal site at row 0 columns 6-7)
	//Two pillar kinds: G a giant stump (NW and SE: one 2x2 picture, broken as a whole by damage points) and the
	//rotten clusters (NE and SW: o a whole stump, c a cracked one (STATUE_SP), each broken on its own). Most
	//cluster stumps start cracked, in a different pattern per cluster.
	private static final String[] QUARRY = {
			"###############",
			"###w#.....#####",
			"###.........w##",
			"##.GG.....co.##",
			"#w.GG.....cc.##",
			"#.....,,......#",
			"#....,,.......#",
			"#....,.B......#",
			"#........,....#",
			"#......,,,....#",
			"##.oc...,.GG.##",
			"##.co.....GG.##",
			"###..,,#....###",
			"#####.....#####",
			"####w##L##w####",
			"##w.........w##",
			"##..d.....d..w#",
			"#.............#",
			"#.............#",
			"#d.....r.....d#",
			"##,,.......,,##",
			"###,.b....\"\"###",
			"#######E#######",
			"###############"
	};

	//Lair 0 is the quarry; every other lair uses the shared template.
	private static String[] lairMap( int lair ) {
		return lair == 0 ? QUARRY : LAIR;
	}

	public static int lairWidth( int lair ) {
		return lairMap( lair )[0].length();
	}

	public static int lairHeight( int lair ) {
		return lairMap( lair ).length;
	}

	public static int[] lairTiles( int lair ) {
		return parse( lairMap( lair ) );
	}

	public static int lairEntranceCell( int lair ) {
		return find( lairMap( lair ), 'E' );
	}

	public static int beastCell( int lair ) {
		return find( lairMap( lair ), 'B' );
	}

	//The dying barbarian's cell (quarry only, 2 west of the arrival cell), or -1 when the lair has none.
	public static int barbarianCell( int lair ) {
		return lair == 0 ? find( QUARRY, 'b' ) : -1;
	}

	//Where the quarry's sacred scroll lies (in the beetle room), or -1 when the lair has none.
	public static int sacredItemCell( int lair ) {
		return lair == 0 ? find( QUARRY, 'r' ) : -1;
	}

	//The locked door's cell, or -1 when the lair has none.
	public static int lockedDoorCell( int lair ) {
		String[] map = lairMap( lair );
		for (String row : map) {
			if (row.indexOf( 'L' ) >= 0) return find( map, 'L' );
		}
		return -1;
	}

	//True for a cell of the quarry's boss room, north of the locked door; false in every other lair.
	public static boolean inBeastRoom( int lair, int cell ) {
		int door = lockedDoorCell( lair );
		return door >= 0 && cell >= 0 && cell / lairWidth( lair ) < door / lairWidth( lair );
	}

	//The top-left cell of the giant stump that holds this cell, or -1 when it is no giant's (other lairs have none).
	//Read from the layout, not the terrain, so a cracked or split giant (or an old save's map) still counts.
	public static int giantTopLeft( int lair, int cell ) {
		if (lair != 0 || cell < 0 || cell >= QUARRY.length * QUARRY[0].length()) return -1;
		int w = QUARRY[0].length();
		int x = cell % w, y = cell / w;
		if (!giantAt( x, y )) return -1;
		while (giantAt( x - 1, y )) x--;
		while (giantAt( x, y - 1 )) y--;
		return y * w + x;
	}

	//The four cells of the giant that holds this cell (top-left, top-right, bottom-left, bottom-right), or none.
	public static int[] giantCells( int lair, int cell ) {
		int tl = giantTopLeft( lair, cell );
		if (tl < 0) return new int[0];
		int w = lairWidth( lair );
		return new int[]{ tl, tl + 1, tl + w, tl + w + 1 };
	}

	//Every giant's top-left cell, top to bottom.
	public static int[] giantTopLefts( int lair ) {
		if (lair != 0) return new int[0];
		int[] found = new int[QUARRY.length * QUARRY[0].length()];
		int n = 0;
		for (int c = 0; c < found.length; c++) {
			if (giantTopLeft( lair, c ) == c) found[n++] = c;
		}
		return java.util.Arrays.copyOf( found, n );
	}

	private static boolean giantAt( int x, int y ) {
		return y >= 0 && y < QUARRY.length && x >= 0 && x < QUARRY[0].length() && QUARRY[y].charAt( x ) == 'G';
	}

	public static int[] descendantCells( int lair ) {
		String[] map = lairMap( lair );
		int width = lairWidth( lair );
		int[] found = new int[width * map.length];
		int n = 0;
		for (int y = 0; y < map.length; y++) {
			for (int x = 0; x < width; x++) {
				if (map[y].charAt( x ) == 'd') found[n++] = y * width + x;
			}
		}
		return java.util.Arrays.copyOf( found, n );
	}

	private static int find( String[] map, char marker ) {
		for (int y = 0; y < map.length; y++) {
			int x = map[y].indexOf( marker );
			if (x >= 0) return y * map[0].length() + x;
		}
		throw new IllegalStateException( "sanctuary map has no '" + marker + "'" );
	}

	private static int[] parse( String[] map ) {
		int w = map[0].length();
		int[] tiles = new int[w * map.length];
		for (int y = 0; y < map.length; y++) {
			for (int x = 0; x < w; x++) {
				tiles[y * w + x] = terrainFor( map[y].charAt( x ) );
			}
		}
		return tiles;
	}

	private static int terrainFor( char c ) {
		switch (c) {
			case '#': return Terrain.WALL;
			case '.':
			case 'k':
			case 'B':
			case 'd':
			case 'b':
			case 'r': return Terrain.EMPTY;
			case 'o':
			case 'G': return Terrain.STATUE;
			case 'c': return Terrain.STATUE_SP;
			case ',': return Terrain.GRASS;
			case '"': return Terrain.HIGH_GRASS;
			case 'w': return Terrain.WALL_DECO;
			case 'E': return Terrain.ENTRANCE;
			case 'L': return Terrain.LOCKED_DOOR;
			case '0': case '1': case '2': case '3': case '4': case '5': return Terrain.EXIT;
			default: throw new IllegalStateException( "unknown sanctuary map symbol '" + c + "'" );
		}
	}
}
