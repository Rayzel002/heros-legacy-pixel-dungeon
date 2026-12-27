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

	// ---- the Drowned Mother's lair: lair 1 only. A flooded nave of brood Lampreys guards a locked door; behind it
	// a round pond she hides in, ringed by stone, with an altar room on its north shore ----

	//Extra symbols: ~ water (the nave and the pool)   i a stone island in the nave   A the altar (PEDESTAL)   p where the Sacred Purity lies
	//M the Mother (in the deep, the middle of the pool)   l a brood Lamprey (in water)   P the priest
	//S the sealed cell of the niche (WALL until the saint is freed)   T where the chest stands in the niche
	//Z a saint statue (STATUE, blocks), one in each north corner of her room (a room prop: see isRoomProp)
	//The nave (rows 15-34) is entered from the south; its only safe way across is a hidden causeway rolled at random (see Causeway), in
	//three stretches joined by two stone islands (the i cells),
	//which looks like the rest of the water: every other water cell of rows 16-32 grips. The door
	//(L, row 14) stays locked until the last brood Lamprey dies. The arena is rows 3-13 (a pond of 5 by 5 cells less its corners, drawn round by the basin's collar, in stone),
	//the altar on its north shore and, behind the altar, a niche that stays walled up until the saint is freed.
	private static final String[] MOTHER = {
			"###############",
			"######.T.######",
			"#######S#######",
			"####...A...####",
			"##...........##",
			"#Z...........Z#",
			"#.....~~~.....#",
			"#....~~~~~....#",
			"#....~~M~~....#",
			"#....~~~~~....#",
			"#.....~~~.....#",
			"#.............#",
			"##...........##",
			"###.........###",
			"#######L#######",
			"#.....p.......#",
			"#~~~~~~~~~~~~~#",
			"#~~~l~~~~~~~~~#",
			"#~~~~~~~~~~~~~#",
			"#~~~~~~~~~~~~~#",
			"#~~~~~~~~~l~~~#",
			"#~~~~ii~~~~~~~#",
			"#~~~~~~~~~~~~~#",
			"#~~~~~~~~~~~~~#",
			"#~~~~~~~~~l~~~#",
			"#~~~~~~~~~~~~~#",
			"#~~~~~~~~~~~~~#",
			"#~~l~~~~ii~~~~#",
			"#~~~~~~~~~~~~~#",
			"#~~~~~~~~~~~~l#",
			"#~~l~~~~~~~~~~#",
			"#~~~~~~~~~~~~~#",
			"#~~~~~~~~~~~~~#",
			"#.............#",
			"#....P........#",
			"#######E#######",
			"###############"
	};

	// ---- the Sacred Deer's lair: lair 4 only. A small south hall, a locked door that opens as the hero walks up, and the open cavern
	// behind it: the deer at the centre and two sleeping crystal fawns ----

	//Extra symbols: d a crystal fawn's start (floor)   (the deer is B, as in every lair)
	//The cavern (rows 1-13) holds the deer at (7,7); his light turns in one of eight octants round him. Mirrors are not on the map: each
	//is born where a fawn dies (see MirrorPlan.validBirth).
	//The hall (rows 15-17) is entered from the south; the door (L, row 14) opens when the hero reaches row 15, and the deer wakes when
	//the hero steps through (inBeastRoom = north of the door). The door lane (7,10)-(7,14) takes no mirror and no called fawn. The portal
	//site is the top wall above the row 1 opening.
	private static final String[] DEER = {
			"###############",
			"####.......####",
			"##..........A##",
			"#...d.....d...#",
			"#.............#",
			"#.............#",
			"#.............#",
			"#......B......#",
			"#.............#",
			"#.............#",
			"#.............#",
			"#.............#",
			"##...........##",
			"####.......####",
			"#######L#######",
			"#.............#",
			"#.............#",
			"#.............#",
			"#######E#######",
			"###############"
	};

	//The cells of the door lane, straight south of the deer to the door: nothing is born or called here, so the way in stays open. Empty
	//outside the deer's lair.
	public static int[] doorLane( int lair ) {
		if (lair != DeerRules.LAIR) return new int[0];
		int w = DEER[0].length();
		int deer = find( DEER, 'B' );
		int door = find( DEER, 'L' );
		int rows = door / w - deer / w - 3;
		int[] lane = new int[rows + 1];
		for (int i = 0; i <= rows; i++) lane[i] = ( deer / w + 3 + i ) * w + deer % w;
		return lane;
	}

	//The cells nothing is born or called on: the door lane and the altar (the deer's lair only; empty elsewhere).
	public static int[] keepClear( int lair ) {
		int[] lane = doorLane( lair );
		int altar = flameCell( lair );
		if (altar < 0) return lane;
		int[] cells = java.util.Arrays.copyOf( lane, lane.length + 1 );
		cells[lane.length] = altar;
		return cells;
	}

	//Unwired since revision 6 (the map has no crystals; the classes stay so old saves load): none.
	public static int[] crystalCells( int lair ) {
		return lair == DeerRules.LAIR ? findAll( DEER, 'C' ) : new int[0];
	}

	//Unwired since revision 6: none (no sacred grass).
	public static int[] grassCells( int lair ) {
		return lair == DeerRules.LAIR ? findAll( DEER, ',', 'V' ) : new int[0];
	}

	//Phase two: the deer's altar (PEDESTAL), in the top right corner of his cavern, where the sacred Liquid Flame is lit; -1 elsewhere.
	public static int flameCell( int lair ) {
		if (lair != DeerRules.LAIR) return -1;
		for (String row : DEER) if (row.indexOf( 'A' ) >= 0) return find( DEER, 'A' );
		return -1;
	}

	//The row just below the locked door, where the hero walking up opens it (the deer's lair only), or -1.
	public static int doorApproachRow( int lair ) {
		return lair == DeerRules.LAIR ? lockedDoorCell( lair ) / lairWidth( lair ) + 1 : -1;
	}

	//The cells his light may reach (the deer's lair only; all false elsewhere): his cavern and the doorway, never a wall and
	//never the hall below the door.
	public static boolean[] gazeRoom( int lair ) {
		int[] tiles = lairTiles( lair );
		boolean[] room = new boolean[tiles.length];
		if (lair != DeerRules.LAIR) return room;
		int w = lairWidth( lair );
		int doorRow = lockedDoorCell( lair ) / w;
		for (int c = 0; c < room.length; c++) room[c] = c / w <= doorRow && tiles[c] != Terrain.WALL;
		return room;
	}

	//Every cell of the map holding one of these symbols, in map order (row by row).
	private static int[] findAll( String[] map, char... symbols ) {
		int w = map[0].length();
		int[] found = new int[w * map.length];
		int n = 0;
		for (int y = 0; y < map.length; y++) {
			for (int x = 0; x < w; x++) {
				for (char symbol : symbols) {
					if (map[y].charAt( x ) == symbol) found[n++] = y * w + x;
				}
			}
		}
		return java.util.Arrays.copyOf( found, n );
	}

	//The holy light's three stands on the pond's edge (north, east, west), in the order it visits them (the seals stand on
	//them): stone x, y. Each is three or more cells from the next.
	private static final int[][] LIGHT_SPOTS = {
			{ 7, 5 }, { 10, 8 }, { 4, 8 }
	};

	//The floor candles of her room (Amulet-room style tiles, walked over), stone x, y. Curse tiles never fall on them.
	private static final int[][] CANDLES = {
			{ 4, 3 }, { 10, 3 }, { 5, 4 }, { 9, 4 }, { 2, 4 }, { 12, 4 }, { 3, 11 }, { 11, 11 }
	};

	//The candle cells of her room, in the order above (none outside the Mother's lair).
	public static int[] candleCells( int lair ) {
		if (lair != 1) return new int[0];
		int[] cells = new int[CANDLES.length];
		for (int i = 0; i < cells.length; i++) cells[i] = CANDLES[i][1] * MOTHER[0].length() + CANDLES[i][0];
		return cells;
	}

	private static boolean isCandle( int x, int y ) {
		for (int[] candle : CANDLES) if (candle[0] == x && candle[1] == y) return true;
		return false;
	}

	//A prop of her room (a saint statue or a floor candle): no algorithm that picks cells of the room may pick it (curse tiles,
	//beam patches and fronts, safe tiles, cleansing patches, the curse's dry route). Read from the layout, so it holds on any map.
	public static boolean isRoomProp( int lair, int cell ) {
		if (lair != 1 || cell < 0 || cell >= MOTHER.length * MOTHER[0].length()) return false;
		int w = MOTHER[0].length();
		return MOTHER[cell / w].charAt( cell % w ) == 'Z' || isCandle( cell % w, cell / w );
	}

	//Stone of her arena a picker may use: in the arena, not solid, not water, not a prop.
	public static boolean pickableStone( int lair, int cell, boolean solid, boolean water ) {
		return inArena( lair, cell ) && !solid && !water && !isRoomProp( lair, cell );
	}

	//Floor of her room (the niche included) a picker may use: not solid, not water, not a prop.
	public static boolean pickableFloor( int lair, int cell, boolean solid, boolean water ) {
		return inBeastRoom( lair, cell ) && !solid && !water && !isRoomProp( lair, cell );
	}

	//Lair 0 is the quarry, lair 1 the Mother's flooded shrine, lair 4 the deer's crystal hall; every other lair uses the shared template.
	private static String[] lairMap( int lair ) {
		return lair == 0 ? QUARRY : lair == 1 ? MOTHER : lair == DeerRules.LAIR ? DEER : LAIR;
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
		return find( lairMap( lair ), lair == 1 ? 'M' : 'B' );
	}

	//The dying barbarian's cell (quarry only, 2 west of the arrival cell), or -1 when the lair has none.
	//The Mother's basin centre (the 'M' cell the round pond is drawn around), or -1 in a lair with no basin.
	public static int pondCentreCell( int lair ) {
		return lair == 1 ? find( lairMap( lair ), 'M' ) : -1;
	}

	public static int barbarianCell( int lair ) {
		return lair == 0 ? find( QUARRY, 'b' ) : -1;
	}

	//Where the lair's sacred item lies (the quarry's scroll in the beetle room, the Mother's scroll on the altar),
	//or -1 when the lair has none.
	public static int sacredItemCell( int lair ) {
		return lair == 0 ? find( QUARRY, 'r' ) : altarCell( lair );
	}

	//The altar's cell (the Mother's lair only), or -1.
	public static int altarCell( int lair ) {
		return lair == 1 ? find( MOTHER, 'A' ) : -1;
	}

	//Where the Sacred Purity lies, north of the nave (the Mother's lair only), or -1.
	public static int purityCell( int lair ) {
		return lair == 1 ? find( MOTHER, 'p' ) : -1;
	}

	//The niche's sealed cell, a wall until the saint is freed (the Mother's lair only), or -1.
	public static int sealedCell( int lair ) {
		return lair == 1 ? find( MOTHER, 'S' ) : -1;
	}

	//Where the chest stands, in the niche behind the altar (the Mother's lair only), or -1.
	public static int chestCell( int lair ) {
		return lair == 1 ? find( MOTHER, 'T' ) : -1;
	}

	//Where the priest of the drowned saint stands, in the nave beside the arrival (the Mother's lair only), or -1.
	public static int priestCell( int lair ) {
		return lair == 1 ? find( MOTHER, 'P' ) : -1;
	}

	//The stone cells cursed puddles may fall on: the stone ring of her room below the altar, never a spot the holy
	//light will stand on, never a candle and never the way in from the door. Lowest first; none outside the Mother's lair.
	public static int[] puddleCells( int lair ) {
		if (lair != 1) return new int[0];
		int w = MOTHER[0].length();
		java.util.Set<Integer> spots = new java.util.HashSet<>();
		for (int spot : lightSpots( lair )) spots.add( spot );
		int approach = lockedDoorCell( lair ) - w;
		int firstRow = altarCell( lair ) / w + 1;
		int[] found = new int[MOTHER.length * w];
		int n = 0;
		for (int c = firstRow * w; c < approach + 1; c++) {
			boolean stone = MOTHER[c / w].charAt( c % w ) == '.' && !isRoomProp( lair, c );
			if (stone && c != approach && !spots.contains( c )) found[n++] = c;
		}
		return java.util.Arrays.copyOf( found, n );
	}

	// ---- the holy light ----

	//The stone cells the holy light stands on, in the order it visits them (none outside the Mother's lair).
	public static int[] lightSpots( int lair ) {
		if (lair != 1) return new int[0];
		int[] spots = new int[LIGHT_SPOTS.length];
		for (int i = 0; i < spots.length; i++) spots[i] = LIGHT_SPOTS[i][1] * MOTHER[0].length() + LIGHT_SPOTS[i][0];
		return spots;
	}

	//First and last row of the nave's water, the shore row north of it, below the locked door.
	private static final int NAVE_FIRST_ROW = 16;
	private static final int NAVE_LAST_ROW = 32;
	//The causeway's three stretches, nearest the arrival first: the rows each one crosses. A stone island lies between each two
	//(rows 27 and 21), the arrival shore is row 33 and the far shore row 15.
	private static final int[] STRETCH_TOP_ROWS = { 28, 22, 16 };
	private static final int[] STRETCH_BOTTOM_ROWS = { 32, 26, 20 };

	//The Mother's lair is constant, so the islands are worked out once.
	private static final boolean[] ISLAND_FLAGS = new boolean[MOTHER.length * MOTHER[0].length()];
	private static final int[] ISLANDS = findIslands();

	private static int[] findIslands() {
		int w = MOTHER[0].length();
		int[] found = new int[ISLAND_FLAGS.length];
		int n = 0;
		for (int y = 0; y < MOTHER.length; y++) {
			for (int x = 0; x < w; x++) {
				if (MOTHER[y].charAt( x ) == 'i') {
					found[n++] = y * w + x;
					ISLAND_FLAGS[y * w + x] = true;
				}
			}
		}
		return java.util.Arrays.copyOf( found, n );
	}

	//The northern and southern row of one stretch of the causeway (0 nearest the arrival); -1 when there is no such stretch.
	public static int stretchTopRow( int stretch ) {
		return stretch < 0 || stretch >= STRETCH_TOP_ROWS.length ? -1 : STRETCH_TOP_ROWS[stretch];
	}

	public static int stretchBottomRow( int stretch ) {
		return stretch < 0 || stretch >= STRETCH_BOTTOM_ROWS.length ? -1 : STRETCH_BOTTOM_ROWS[stretch];
	}

	//The dry cells of one row of the Mother's lair (shore and islands: no water, no wall), lowest first.
	public static int[] groundCells( int lair, int row ) {
		if (lair != 1 || row < 0 || row >= MOTHER.length) return new int[0];
		int w = MOTHER[0].length();
		int[] found = new int[w];
		int n = 0;
		for (int x = 0; x < w; x++) {
			if (terrainFor( MOTHER[row].charAt( x ) ) != Terrain.WATER && terrainFor( MOTHER[row].charAt( x ) ) != Terrain.WALL) {
				found[n++] = row * w + x;
			}
		}
		return java.util.Arrays.copyOf( found, n );
	}

	//The stone islands between the stretches, lowest first. None outside the Mother's lair.
	public static int[] islandCells( int lair ) {
		return lair == 1 ? ISLANDS.clone() : new int[0];
	}

	public static boolean isIsland( int lair, int cell ) {
		return lair == 1 && cell >= 0 && cell < ISLAND_FLAGS.length && ISLAND_FLAGS[cell];
	}

	//The stretch that glows when the hero steps onto this cell (an island shows the stretch beyond it), or -1.
	public static int stretchBeyond( int lair, int cell ) {
		if (!isIsland( lair, cell )) return -1;
		int row = cell / MOTHER[0].length();
		for (int stretch = 1; stretch < STRETCH_TOP_ROWS.length; stretch++) {
			if (row == STRETCH_TOP_ROWS[stretch - 1] - 1) return stretch;
		}
		return -1;
	}

	//True for a cell of the nave's water (open water; the islands are stone): it grips unless the causeway runs over it. False in
	//every other lair.
	public static boolean isNaveWater( int lair, int cell ) {
		if (!inNaveWater( lair, cell )) return false;
		char symbol = MOTHER[cell / MOTHER[0].length()].charAt( cell % MOTHER[0].length() );
		return symbol == '~' || symbol == 'l';
	}

	//The nave's water rows (the stone islands included), or false in every other lair.
	private static boolean inNaveWater( int lair, int cell ) {
		if (lair != 1 || cell < 0 || cell >= MOTHER.length * MOTHER[0].length()) return false;
		int y = cell / MOTHER[0].length();
		return y >= NAVE_FIRST_ROW && y <= NAVE_LAST_ROW;
	}

	//True for the nave: the far shore, the water and the arrival rows below the locked door. False in every other lair.
	public static boolean inNave( int lair, int cell ) {
		int w = lairWidth( lair );
		return lair == 1 && cell >= 0 && cell / w >= farShoreRow( lair ) && cell / w < lairHeight( lair );
	}

	//The row of dry ground north of the nave's water, just below the locked door, or -1 outside the Mother's lair.
	public static int farShoreRow( int lair ) {
		return lair == 1 ? NAVE_FIRST_ROW - 1 : -1;
	}

	//The locked door's cell, or -1 when the lair has none.
	public static int lockedDoorCell( int lair ) {
		String[] map = lairMap( lair );
		for (String row : map) {
			if (row.indexOf( 'L' ) >= 0) return find( map, 'L' );
		}
		return -1;
	}

	//The first row of the Mother's arena (the altar's row), or -1 in every other lair. The niche behind it is no arena.
	public static int arenaFirstRow( int lair ) {
		return lair == 1 ? altarCell( lair ) / lairWidth( lair ) : -1;
	}

	//True for a cell of the Mother's arena: her room from the altar's row down to the door, and the door cell itself (once open
	//it is part of her room); false in every other lair.
	public static boolean inArena( int lair, int cell ) {
		return lair == 1 && ( cell == lockedDoorCell( lair ) || inBeastRoom( lair, cell ) && cell / lairWidth( lair ) >= arenaFirstRow( lair ) );
	}

	//Every cell the hero sees when standing in the Mother's arena (no fog in her room): rows 2-14 across the whole
	//width, so the walls, the sealed cell and the locked door are seen too. The niche above and the nave below stay hidden.
	public static int[] arenaView( int lair ) {
		if (lair != 1) return new int[0];
		int w = lairWidth( lair );
		int first = arenaFirstRow( lair ) - 1, last = lockedDoorCell( lair ) / w;
		int[] cells = new int[( last - first + 1 ) * w];
		for (int i = 0; i < cells.length; i++) cells[i] = first * w + i;
		return cells;
	}

	//The arena and nave cells of a saved map whose water and stone disagree with the current layout (an older, bigger pool,
	//the nave's old dry column): they are redrawn from the layout. A puddle (TRAP) on a cell that is still stone is left alone. Cells in ascending order.
	public static int[] restampCells( int lair, int[] mapTiles ) {
		return restampCells( lair, mapTiles, new boolean[0] );
	}

	//As above, but a cell that would become a statue is skipped while something stands or lies on it (occupied: a char or a
	//heap, by cell), so nothing is ever walled into a saint; it is stamped on a later load (restampSkipped).
	public static int[] restampCells( int lair, int[] mapTiles, boolean[] occupied ) {
		if (lair != 1) return new int[0];
		int[] layout = lairTiles( lair );
		int[] found = new int[layout.length];
		int n = 0;
		for (int c = 0; c < layout.length && c < mapTiles.length; c++) {
			boolean plain = layout[c] == Terrain.WATER || layout[c] == Terrain.EMPTY;
			boolean known = mapTiles[c] == Terrain.WATER || mapTiles[c] == Terrain.EMPTY || mapTiles[c] == Terrain.TRAP;
			boolean inside = inArena( lair, c ) || inNaveWater( lair, c );
			if (inside && plain && known && ( layout[c] == Terrain.WATER ) != ( mapTiles[c] == Terrain.WATER )) {
				found[n++] = c;
			} else if (inside && restampsAsFeature( layout[c], mapTiles[c] ) && !blocksStatue( layout[c], occupied, c )) {
				found[n++] = c;
			}
		}
		return java.util.Arrays.copyOf( found, n );
	}

	//True when some statue cell still waits to be stamped because something is on it.
	public static boolean restampSkipped( int lair, int[] mapTiles, boolean[] occupied ) {
		return restampCells( lair, mapTiles, occupied ).length != restampCells( lair, mapTiles ).length;
	}

	private static boolean blocksStatue( int layoutTile, boolean[] occupied, int cell ) {
		return layoutTile == Terrain.STATUE && cell < occupied.length && occupied[cell];
	}

	//The saint statues (STATUE) and the nave's islands (EMPTY_SP) came after older saves: a plain cell of such a save (stone,
	//water, a puddle shown or hidden) where the layout now has one is restamped, and a statue where the layout no longer has
	//one (the saints' first spots by the door) goes back to the layout's stone.
	private static boolean restampsAsFeature( int layoutTile, int savedTile ) {
		if (savedTile == Terrain.STATUE && layoutTile != Terrain.STATUE) return layoutTile == Terrain.EMPTY || layoutTile == Terrain.WATER;
		if (layoutTile != Terrain.STATUE && layoutTile != Terrain.EMPTY_SP) return false;
		return savedTile != layoutTile && ( savedTile == Terrain.EMPTY || savedTile == Terrain.WATER
				|| savedTile == Terrain.TRAP || savedTile == Terrain.SECRET_TRAP );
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
				char symbol = map[y].charAt( x );
				if (symbol == 'd' || symbol == 'l') found[n++] = y * width + x;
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
			case '#':
			case 'S': return Terrain.WALL;
			case '.':
			case 'k':
			case 'T':
			case 'P':
			case 'B':
			case 'C':
			case 'R':
			case 'f':
			case 'd':
			case 'b':
			case 'r':
			case 'p': return Terrain.EMPTY;
			case '~':
			case 'M':
			case 'l': return Terrain.WATER;
			//a stone island of the nave: bare floor that the water-edge drawing does not stitch, so no shore lip shows
			case 'i': return Terrain.EMPTY_SP;
			case 'A': return Terrain.PEDESTAL;
			case 'o':
			case 'Z':
			case 'G': return Terrain.STATUE;
			case 'c': return Terrain.STATUE_SP;
			case ',':
			case 'V': return Terrain.GRASS;
			case '"': return Terrain.HIGH_GRASS;
			case 'w': return Terrain.WALL_DECO;
			case 'E': return Terrain.ENTRANCE;
			case 'L': return Terrain.LOCKED_DOOR;
			case '0': case '1': case '2': case '3': case '4': case '5': return Terrain.EXIT;
			default: throw new IllegalStateException( "unknown sanctuary map symbol '" + c + "'" );
		}
	}
}
