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
import com.shatteredpixel.shatteredpixeldungeon.tiles.CustomTilemap;
import com.shatteredpixel.shatteredpixeldungeon.tiles.DungeonTileSheet;

import java.util.Arrays;
import java.util.List;

//The Drowned Mother's room look: a church floor, a violet-umber pond in a kerbed basin, wine-plaster walls with icons,
//pilasters and windows, floor candles and two saint statues. ROOM ONLY: the level keeps its sheet and water (they are per
//level), so the room is drawn the way Shattered draws its boss arenas (CityBossLevel's CustomGroundVisuals,
//CustomTerrainVisuals and CustomWallVisuals): three tilemaps over one atlas, labyrinth_mother_room.png, each frame worked out
//per cell from the map (MotherRoomVisuals). Shattered's own stitching rules pick the wall pieces (faceFrame/topFrame return
//Shattered's slot numbers, then the atlas index). Only the moving pieces stay layers of their own: the pond's scrolling water,
//the curse and the nave's islands. Pure rules here, no scene.
public final class MotherRoomTiles {

	private MotherRoomTiles() {}

	//Every layer of the Mother's lair implements this, so one call can clear them all before laying them again.
	interface Layer {}

	private static final int LAIR = 1;

	static final String ATLAS = "environment/custom_tiles/labyrinth_mother_room.png";
	static final String WATER = "environment/labyrinth_mother_water.png";
	//Lair 1's TerrainFeaturesTilemap sheet: the stock door overlays 139 / 140 reskinned (leaf only) to the church door.
	static final String NAVE_FEATURES = "environment/custom_tiles/labyrinth_nave_features.png";

	//The atlas (tools/pixelart/export_mother.py room_atlas, 16 columns), in order:
	//16 floor sub-tiles; 121 baked floor-or-collar + ring cells of the ring's square (row-major); 49 basin cells (ripples,
	//kerb); 32 wall faces (plain, icon, pilaster, window; each alt*4 + mask); the saint; 4 candle tiles; 16 wall tops,
	//4 overhangs; 49 basin depth cells (opaque: drawn at DEPTH_ALPHA in code); the altar (dark, lit twice) and the chest's dais.
	static final int FLOOR_BASE = 0;
	static final int RING_BASE = FLOOR_BASE + 16;
	static final int BASIN_BASE = RING_BASE + 121;
	static final int WALL_BASE = BASIN_BASE + 49;
	static final int STATUE = WALL_BASE + 32;
	static final int CANDLE_BASE = STATUE + 1;
	static final int TOP_BASE = CANDLE_BASE + 4;
	static final int DEPTH_BASE = TOP_BASE + 20;
	static final float DEPTH_ALPHA = 0.2f;
	//The last four cells (floor baked under each): the altar's dark rune, its lit rune (two frames that breathe), the chest's dais.
	static final int ALTAR_BASE = DEPTH_BASE + 49;
	static final int ALTAR = ALTAR_BASE, ALTAR_LIT = ALTAR_BASE + 1, CHEST_DAIS = ALTAR_BASE + 3;
	//Her room's church door (umber posts; the rest of the lair keeps the grey lair door): closed, open, locked, then the door's
	//top drawn over the cell above it (customWalls), closed or open.
	static final int DOOR_CLOSED = CHEST_DAIS + 1, DOOR_OPEN = DOOR_CLOSED + 1, DOOR_LOCKED = DOOR_CLOSED + 2;
	static final int DOOR_TOP = DOOR_CLOSED + 3, DOOR_TOP_OPEN = DOOR_CLOSED + 4;

	//The bronze inlay ring (11 x 11 cells) and the round basin (7 x 7 cells), both centred on her cell.
	static final int RING_X = 2, RING_Y = 3, RING_SIZE = 11;
	static final int BASIN_X = 4, BASIN_Y = 5, BASIN_SIZE = 7;
	//Shattered's water scrolls 5 px a second over its 32 px texture (GameScene.update).
	private static final float WATER_SPEED = 5f, WATER_SIZE = 32f;

	private static final int FACE = 80, FACE_ALT = 96, INTERNAL = 144, OVERHANG = 192;
	static final int STATUE_SLOT = 128;

	//North wall decorations: icon, pilaster, window (the seal's wall plain), window, pilaster, icon.
	static final int ICON = 0, PILASTER = 1, WINDOW = 2;
	private static final int DECO_ROW = 2;
	private static final int[] DECO_X = { 4, 5, 6, 8, 9, 10 };
	private static final int[] DECO_KIND = { ICON, PILASTER, WINDOW, WINDOW, PILASTER, ICON };

	//The candle tile on each candle cell, in SanctuaryLayout.candleCells order (as in art/_preview/room_ref.cmd).
	private static final int[] CANDLE_FRAMES = { 0, 1, 2, 3, 1, 0, 2, 3 };

	// ---- room ----

	//Her room is every row above the locked door (the niche included).
	static int roomRows( int width ) {
		return SanctuaryLayout.lockedDoorCell( LAIR ) / width;
	}

	static boolean inRoom( int cell ) {
		return SanctuaryLayout.inBeastRoom( LAIR, cell );
	}

	// ---- floor ----

	//The 64 px floor patch: frame x%4 + 4*(y%4), so joints run on across cells.
	static int floorFrame( int x, int y ) {
		return ( x & 3 ) + 4 * ( y & 3 );
	}

	//The floor is laid on stone, on curse tiles shown or hidden, and under the statues (their own tile covers it).
	static boolean floorTerrain( int terrain ) {
		return terrain == Terrain.EMPTY || terrain == Terrain.EMPTY_DECO || terrain == Terrain.SECRET_TRAP
				|| terrain == Terrain.TRAP || terrain == Terrain.INACTIVE_TRAP || terrain == Terrain.STATUE;
	}

	static int floorFrameAt( int[] map, int width, int cell ) {
		return inRoom( cell ) && floorTerrain( map[cell] ) ? floorFrame( cell % width, cell / width ) : -1;
	}

	// ---- water ----

	//The 32 px water texture laid world-aligned: which 16 px quarter a cell shows.
	static int waterFrame( int x, int y ) {
		return ( x & 1 ) + 2 * ( y & 1 );
	}

	//How far the water has scrolled after this many seconds, kept within one texture height.
	static float waterScroll( float seconds ) {
		return -( ( WATER_SPEED * seconds ) % WATER_SIZE );
	}

	// ---- walls ----

	private static int at( int[] map, int cell ) {
		return cell >= 0 && cell < map.length ? map[cell] : -1;
	}

	private static int right( int[] map, int width, int cell ) {
		return ( cell + 1 ) % width != 0 ? at( map, cell + 1 ) : -1;
	}

	private static int left( int[] map, int width, int cell ) {
		return cell % width != 0 ? at( map, cell - 1 ) : -1;
	}

	private static boolean stitch( int tile ) {
		return DungeonTileSheet.wallStitcheable( tile );
	}

	//+1 when the right side is not wall, +2 when the left side is not (Shattered's raised wall mask).
	static int wallMask( int[] map, int width, int cell ) {
		return ( stitch( right( map, width, cell ) ) ? 0 : 1 ) + ( stitch( left( map, width, cell ) ) ? 0 : 2 );
	}

	//The face drawn on a cell of her room: a wall's front (Shattered's slots, alt = its 50% variant), a statue, or -1.
	//Walls above a door keep Shattered's own door wall.
	static int faceFrame( int[] map, int width, int cell, boolean alt ) {
		if (!inRoom( cell )) return -1;
		int tile = map[cell];
		if (tile == Terrain.STATUE) return STATUE_SLOT;
		if (tile != Terrain.WALL) return -1;
		int below = at( map, cell + width );
		if (below == -1 || stitch( below ) || DungeonTileSheet.doorTile( below )) return -1;
		return ( alt ? FACE_ALT : FACE ) + wallMask( map, width, cell );
	}

	//The wall top drawn over a cell of her room (customWalls, above characters): the top of a wall with wall below, or the
	//overhang of the wall south of a cell. Door overhangs stay Shattered's; a statue has none.
	static int topFrame( int[] map, int width, int cell ) {
		if (!inRoom( cell )) return -1;
		int tile = map[cell];
		int below = at( map, cell + width );
		boolean edgeRight = ( cell + 1 ) % width == 0, edgeLeft = cell % width == 0;
		int rightBelow = edgeRight ? -1 : at( map, cell + width + 1 );
		int leftBelow = edgeLeft ? -1 : at( map, cell + width - 1 );
		if (stitch( tile )) {
			if (below != -1 && !stitch( below )) return -1;
			return INTERNAL + ( stitch( right( map, width, cell ) ) ? 0 : 1 ) + ( stitch( rightBelow ) ? 0 : 2 )
					+ ( stitch( leftBelow ) ? 0 : 4 ) + ( stitch( left( map, width, cell ) ) ? 0 : 8 );
		}
		if (below == -1 || !stitch( below ) || DungeonTileSheet.doorTile( tile )) return -1;
		return OVERHANG + ( stitch( rightBelow ) ? 0 : 1 ) + ( stitch( leftBelow ) ? 0 : 2 );
	}

	//The saint statues of her room, from the layout (never moved).
	static int[] statueCells() {
		int[] layout = SanctuaryLayout.lairTiles( LAIR );
		int[] found = new int[layout.length];
		int n = 0;
		for (int c = 0; c < layout.length; c++) {
			if (layout[c] == Terrain.STATUE && inRoom( c )) found[n++] = c;
		}
		return Arrays.copyOf( found, n );
	}

	//The cells above her statues: Shattered's statue overhang is skipped there (her saints fit one tile).
	static int[] statueOverhangCells( int[] map, int width ) {
		int[] found = new int[map.length];
		int n = 0;
		for (int c = width; c < map.length; c++) {
			if (map[c] == Terrain.STATUE && inRoom( c )) found[n++] = c - width;
		}
		return Arrays.copyOf( found, n );
	}

	// ---- decorations ----

	static int decoKind( int cell, int width ) {
		if (cell / width != DECO_ROW) return -1;
		int x = cell % width;
		for (int i = 0; i < DECO_X.length; i++) if (DECO_X[i] == x) return DECO_KIND[i];
		return -1;
	}

	//8 decoration frames per kind (mask 0-3, then the alt's mask 0-3).
	static int decoFrame( int kind, boolean alt, int mask ) {
		return kind < 0 ? -1 : kind * 8 + ( alt ? 4 : 0 ) + mask;
	}

	static int candleFrame( int cell ) {
		int[] candles = SanctuaryLayout.candleCells( LAIR );
		for (int i = 0; i < candles.length; i++) if (candles[i] == cell) return CANDLE_FRAMES[i];
		return -1;
	}

	// ---- the atlas ----

	private static boolean inSquare( int x, int y, int left, int top, int size ) {
		return x >= left && x < left + size && y >= top && y < top + size;
	}

	//CustomGroundVisuals: the floor; within the ring's square the floor (or, in the basin, the collar that rounds the pond)
	//baked with the ring.
	static int groundFrame( int[] map, int width, int cell ) {
		if (!inRoom( cell )) return -1;
		int x = cell % width, y = cell / width;
		boolean floor = floorTerrain( map[cell] );
		if (inSquare( x, y, RING_X, RING_Y, RING_SIZE )) {
			boolean basin = inSquare( x, y, BASIN_X, BASIN_Y, BASIN_SIZE );
			return basin || floor ? RING_BASE + ( y - RING_Y ) * RING_SIZE + ( x - RING_X ) : -1;
		}
		return floor ? FLOOR_BASE + floorFrame( x, y ) : -1;
	}

	//CustomTerrainVisuals: the basin's kerb, wall faces with their decorations, the saints and the candles (never two on a cell).
	static int terrainFrame( int[] map, int width, int cell, boolean alt ) {
		return terrainFrame( map, width, cell, alt, false, 0 );
	}

	//The altar's rune is dark until the ending ritual lights it (MotherView.altarLit), then breathes between two frames (beat).
	static int altarFrame( boolean lit, int beat ) {
		return lit ? ALTAR_LIT + ( beat & 1 ) : ALTAR;
	}

	static int terrainFrame( int[] map, int width, int cell, boolean alt, boolean altarLit, int altarBeat ) {
		if (cell == SanctuaryLayout.lockedDoorCell( LAIR )) return doorFrame( map[cell] );
		if (!inRoom( cell )) return -1;
		if (cell == SanctuaryLayout.altarCell( LAIR )) return altarFrame( altarLit, altarBeat );
		if (cell == SanctuaryLayout.chestCell( LAIR )) return CHEST_DAIS;
		int x = cell % width, y = cell / width;
		if (inSquare( x, y, BASIN_X, BASIN_Y, BASIN_SIZE )) return BASIN_BASE + ( y - BASIN_Y ) * BASIN_SIZE + ( x - BASIN_X );
		int slot = faceFrame( map, width, cell, alt );
		if (slot == STATUE_SLOT) return STATUE;
		if (slot >= 0) return WALL_BASE + ( decoKind( cell, width ) + 1 ) * 8 + ( slot - ( alt ? FACE_ALT : FACE ) ) + ( alt ? 4 : 0 );
		int candle = floorTerrain( map[cell] ) ? candleFrame( cell ) : -1;
		return candle >= 0 ? CANDLE_BASE + candle : -1;
	}

	//The pond's darker depth, one atlas cell per basin cell (world x, y within the basin square).
	static int depthFrame( int x, int y ) {
		return DEPTH_BASE + ( y - BASIN_Y ) * BASIN_SIZE + ( x - BASIN_X );
	}

	//Her door's frame by its terrain (-1 once it is no door).
	static int doorFrame( int terrain ) {
		switch (terrain) {
			case Terrain.DOOR: return DOOR_CLOSED;
			case Terrain.OPEN_DOOR: return DOOR_OPEN;
			case Terrain.LOCKED_DOOR:
			case Terrain.HERO_LKD_DR: return DOOR_LOCKED;
			default: return -1;
		}
	}

	//CustomWallVisuals: wall tops and overhangs (the saints stand clear of every coping), and her door's top.
	static int wallFrame( int[] map, int width, int cell ) {
		int door = SanctuaryLayout.lockedDoorCell( LAIR );
		if (cell + width == door && DungeonTileSheet.doorTile( map[door] )) {
			return map[door] == Terrain.OPEN_DOOR ? DOOR_TOP_OPEN : DOOR_TOP;
		}
		int slot = topFrame( map, width, cell );
		if (slot >= INTERNAL && slot < INTERNAL + 16) return TOP_BASE + slot - INTERNAL;
		if (slot >= OVERHANG && slot < OVERHANG + 4) return TOP_BASE + 16 + slot - OVERHANG;
		return -1;
	}

	// ---- layers ----

	//The customTiles order, bottom first: the pond's water, its curse, the ground (whose collar clips both to the round pond),
	//the cursed stone and its flash, the basin's faint depth (the kerb over them all is terrain), then the nave's islands.
	static List<Class<?>> tileOrder() {
		return Arrays.asList( MotherRoomVisuals.PondWater.class, CursedWaterTilemap.class, MotherRoomVisuals.CustomGroundVisuals.class,
				CursedWaterTilemap.PuddleLayer.class, FadingCurse.class, MotherRoomVisuals.BasinDepth.class, IslandTilemap.class );
	}

	//Leaves exactly one set of the Mother's layers when the level is her current lair, none otherwise. Rebuilt on every
	//build and load, so a save never doubles or keeps a stale one. Like CityBossLevel.build: ground in customTiles, terrain in
	//customTerrain, walls in customWalls.
	static void ensureLayers( List<CustomTilemap> tiles, List<CustomTilemap> terrain, List<CustomTilemap> walls, boolean current,
			int width, int height ) {
		tiles.removeIf( tile -> tile instanceof Layer );
		terrain.removeIf( tile -> tile instanceof Layer );
		walls.removeIf( tile -> tile instanceof Layer );
		if (!current) return;
		int rows = roomRows( width );
		//over the whole basin square: the round pond's edge reaches slivers of the rim cells; the collar hides the rest
		add( tiles, new MotherRoomVisuals.PondWater(), BASIN_X, BASIN_Y, BASIN_SIZE, BASIN_SIZE );
		//the curse layers and the islands index cells from the level's corner, so they span the whole level
		add( tiles, new CursedWaterTilemap(), 0, 0, width, height );
		add( tiles, new MotherRoomVisuals.CustomGroundVisuals(), 0, 0, width, rows );
		add( tiles, new CursedWaterTilemap.PuddleLayer(), 0, 0, width, height );
		add( tiles, new FadingCurse(), 0, 0, width, height );
		add( tiles, new MotherRoomVisuals.BasinDepth(), BASIN_X, BASIN_Y, BASIN_SIZE, BASIN_SIZE );
		add( tiles, new IslandTilemap(), 0, 0, width, height );
		//terrain and walls reach the door's row: its changes (GameScene.updateMap) must fall inside their rect
		add( terrain, new MotherRoomVisuals.CustomTerrainVisuals(), 0, 0, width, rows + 1 );
		add( walls, new MotherRoomVisuals.CustomWallVisuals(), 0, 0, width, rows + 1 );
	}

	private static void add( List<CustomTilemap> list, CustomTilemap layer, int x, int y, int w, int h ) {
		layer.setRect( x, y, w, h );
		list.add( layer );
	}
}
