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

import java.util.List;

//The hall's picture rules (pure frame logic, no engine calls): which frame of labyrinth_hall_parts.png each of the hall's tilemaps
//draws on each cell. The sheet is packed by art/dungeon/sanctuary/pack_hall.py in exactly this order; a frame of -1
//draws nothing. Every layer is a full-level array (HallLayout.WIDTH x HEIGHT).
//
//  HallGroundTilemap   zone floors, steps and the special wall faces       (ground)
//  HallCandleTilemap   the four candle clusters                            (candles)
//  HallPropTilemap     statues, braziers, the altar's lower row, the stair  (props)
//  HallUpperTilemap    the gate fronts and the altar's upper row             (upper)
//  HallOverTilemap     the tops of statues, braziers and candles             (over)
public class HallTiles {

	static final String PARTS = "environment/custom_tiles/labyrinth_hall_parts.png";
	static final String TILES = "environment/custom_tiles/labyrinth_hall.png";
	static final String SHAFT = "environment/custom_tiles/labyrinth_hall_shaft.png";

	//parts sheet frame numbers (16 frames to a row)
	static final int RAW = 0, RAW_ALT = 1, RAW_DECO = 2;
	static final int STEP = 3, STEP_ALT = 4;
	static final int NICHE = 5, NICHE_CARVED = 6, LEDGE = 7;
	static final int CANDLES = 8, CANDLES_ALT = 10;    //each followed by its _over frame
	static final int STATUE = 12;                      //six, one per gate; the right-hand ones are pre-flipped
	static final int STATUE_OVER = 18;
	static final int BRAZIER = 24, BRAZIER_OVER = 25;
	static final int GATE = 26;                        //six gates of 3x3 frames, row by row
	static final int ALTAR = 80;                       //5x2 frames: row 1 on the back wall, row 2 on the floor
	static final int STAIR = 90;                       //3x3 frames
	//the seven floor pictures the ground layer draws over the tiles sheet
	static final int FLOOR = 99, FLOOR_ALT_1 = 100, FLOOR_ALT_2 = 101, FLOOR_DECO = 102, FLOOR_DECO_ALT = 103,
			POLISHED = 104, POLISHED_ALT = 105;
	static final int FRAMES = 106;

	private static final int W = HallLayout.WIDTH, H = HallLayout.HEIGHT;

	//Rows at or below RAW_ROW are raw rock (the entry); rows at or above POLISHED_ROW are the polished upper tier.
	private static final int RAW_ROW = 20, POLISHED_ROW = 7;
	//Variance (0-99) cut-offs: alt pictures below ALT_CHANCE; the middle tiers' deco pictures.
	private static final int ALT_CHANCE = 50, RAW_ALT_CHANCE = 56, RAW_DECO_CHANCE = 12;
	private static final float DECO_ALT_CHANCE = 6, DECO_CHANCE = 12, ALT_1_CHANCE = 52.5f, ALT_2_CHANCE = 57.5f;
	//The stair block: the outcrop's three north faces and the stair cells, columns 8-10, rows 19-21.
	private static final int STAIR_X = 8, STAIR_Y = 19;
	//The altar: five cells wide over rows 1 and 2 (its wings stand on walkable floor).
	private static final int ALTAR_X = 7, ALTAR_Y = 1;

	private static int cell( int x, int y ) {
		return y * W + x;
	}

	private static boolean isWall( int[] map, int x, int y ) {
		if (x < 0 || y < 0 || x >= W || y >= H) return true;
		int t = map[cell( x, y )];
		return t == Terrain.WALL || t == Terrain.WALL_DECO;
	}

	private static boolean inStairBlock( int x, int y ) {
		return x >= STAIR_X && x < STAIR_X + 3 && y >= STAIR_Y && y < STAIR_Y + 3;
	}

	private static int[] blank() {
		int[] frames = new int[W * H];
		java.util.Arrays.fill( frames, -1 );
		return frames;
	}

	//The floor picture of a ground cell by zone: steps across the nave, raw rock at the entry, polished stone on the
	//upper tier and the apse, the six hewn floor pictures between.
	static int floorFrame( int y, boolean step, int v ) {
		if (step) return v < ALT_CHANCE ? STEP : STEP_ALT;
		if (y >= RAW_ROW) return v < RAW_DECO_CHANCE ? RAW_DECO : v < RAW_ALT_CHANCE ? RAW_ALT : RAW;
		if (y <= POLISHED_ROW) return v < ALT_CHANCE ? POLISHED_ALT : POLISHED;
		if (v < DECO_ALT_CHANCE) return FLOOR_DECO_ALT;
		if (v < DECO_CHANCE) return FLOOR_DECO;
		if (v < ALT_1_CHANCE) return FLOOR_ALT_1;
		if (v < ALT_2_CHANCE) return FLOOR_ALT_2;
		return FLOOR;
	}

	//The special faces of the rock a hero sees from the nave: carved niches either side of the altar, a ledge above
	//the top pair of gates and a niche above the middle pair. -1 for plain rock.
	static int faceFrame( int x, int y ) {
		if (y <= 2 && ( x == 6 || x == 7 || x == 11 || x == 12 )) return NICHE_CARVED;
		if (x == 5 || x == W - 6) {
			if (y == 5) return LEDGE;
			if (y == 11) return NICHE;
		}
		return -1;
	}

	static int[] ground( int[] map, byte[] variance ) {
		int[] frames = blank();
		for (int y = 0; y < H; y++) {
			for (int x = 0; x < W; x++) {
				int c = cell( x, y );
				int t = map[c];
				if (inStairBlock( x, y ) || t == Terrain.EXIT) continue;
				if (t == Terrain.WALL || t == Terrain.WALL_DECO) {
					if (!isWall( map, x, y + 1 )) frames[c] = faceFrame( x, y );
				} else if (t == Terrain.EMPTY || t == Terrain.CUSTOM_DECO || t == Terrain.CUSTOM_DECO_EMPTY) {
					frames[c] = floorFrame( y, HallLayout.symbol( c ) == '=', variance[c] );
				}
			}
		}
		return frames;
	}

	//The lair of the gate beside a statue or brazier cell, or -1.
	private static int gateBeside( int c ) {
		int side = c % W < W / 2 ? 1 : -1;
		char gate = HallLayout.symbol( c + side );
		return gate >= '0' && gate <= '5' ? gate - '0' : -1;
	}

	static int[] candles( byte[] variance ) {
		int[] frames = blank();
		for (int c = 0; c < frames.length; c++) {
			if (HallLayout.symbol( c ) == 'c') frames[c] = variance[c] < ALT_CHANCE ? CANDLES_ALT : CANDLES;
		}
		return frames;
	}

	static int[] props() {
		int[] frames = blank();
		for (int c = 0; c < frames.length; c++) {
			char s = HallLayout.symbol( c );
			if (s == 'S') frames[c] = STATUE + gateBeside( c );
			if (s == 'B') frames[c] = BRAZIER;
		}
		for (int row = 0; row < 3; row++) {
			for (int col = 0; col < 3; col++) frames[cell( STAIR_X + col, STAIR_Y + row )] = STAIR + row * 3 + col;
		}
		for (int col = 0; col < 5; col++) frames[cell( ALTAR_X + col, ALTAR_Y + 1 )] = ALTAR + 5 + col;
		int[] feet = gateFronts( 2, 3 );
		for (int c = 0; c < frames.length; c++) if (feet[c] >= 0) frames[c] = feet[c];
		return frames;
	}

	//The six gate fronts, each a 3x3 block above its gate.
	static int[] gateFronts() {
		return gateFronts( 0, 3 );
	}

	//The rows [from, to) of every gate front (row 2 is the foot: the arch over the doorway).
	private static int[] gateFronts( int from, int to ) {
		int[] frames = blank();
		for (int lair = 0; lair < SanctuaryRules.LAIRS; lair++) {
			int gx = HallLayout.gateCell( lair ) % W;
			int gy = HallLayout.gateCell( lair ) / W;
			for (int row = from; row < to; row++) {
				for (int col = 0; col < 3; col++) frames[cell( gx - 1 + col, gy - 3 + row )] = GATE + lair * 9 + row * 3 + col;
			}
		}
		return frames;
	}

	//The altar's back-wall row (HallUpperTilemap draws it in customWalls).
	static int[] altarRow() {
		int[] frames = blank();
		for (int col = 0; col < 5; col++) frames[cell( ALTAR_X + col, ALTAR_Y )] = ALTAR + col;
		return frames;
	}

	//Everything the info window can name above the floor: gate fronts and the altar's row.
	static int[] upper() {
		int[] frames = gateFronts();
		int[] altar = altarRow();
		for (int c = 0; c < frames.length; c++) if (altar[c] >= 0) frames[c] = altar[c];
		return frames;
	}

	//The gate fronts' two upper rows with the statue, brazier and candle tops over them. Fog of war blacks out the
	//inner rock cells these sit on, and customWalls draws under the fog, so HallPanels draws this layer over it. The
	//foot row is left out: a character on the gate cell has its head in that row, so it goes in props (under them).
	static int[] overFog( byte[] variance ) {
		int[] frames = gateFronts( 0, 2 );
		int[] tops = over( variance );
		for (int c = 0; c < frames.length; c++) if (tops[c] >= 0) frames[c] = tops[c];
		return frames;
	}

	//The tops of statues, braziers and candles, one row above their bodies, drawn over the gate fronts.
	static int[] over( byte[] variance ) {
		int[] frames = blank();
		for (int c = W; c < frames.length; c++) {
			char s = HallLayout.symbol( c );
			int top = c - W;
			if (s == 'S') frames[top] = STATUE_OVER + gateBeside( c );
			if (s == 'B') frames[top] = BRAZIER_OVER;
			if (s == 'c') frames[top] = ( variance[c] < ALT_CHANCE ? CANDLES_ALT : CANDLES ) + 1;
		}
		return frames;
	}

	//The picture a tap on this cell should show: the gate front, the statue, brazier, altar or stair that covers it
	//(the info window reads only customTiles and customTerrain, never the walls layer), or -1.
	static int infoFrame( int cell ) {
		if (cell < 0 || cell >= W * H) return -1;
		int upper = upper()[cell];
		return upper >= 0 ? upper : props()[cell];
	}

	//What the cell shows: "0" to "5" for a gate front, "statue", "brazier", "altar", "stair", or null.
	static String infoKey( int cell ) {
		int frame = infoFrame( cell );
		if (frame < 0) return null;
		if (frame >= GATE && frame < ALTAR) return Integer.toString( ( frame - GATE ) / 9 );
		if (frame >= ALTAR && frame < STAIR) return "altar";
		if (frame >= STAIR) return "stair";
		if (frame == BRAZIER) return "brazier";
		return frame >= STATUE && frame < STATUE_OVER ? "statue" : null;
	}

	//Leaves exactly one of each hall picture, in draw order: ground then candles (customTiles), the props
	//(customTerrain, above the occlusion and under the characters), then the altar row (customWalls); the gate fronts and tops are drawn over the fog by HallPanels.
	//Build and load both call it, so a save never holds a stale layer.
	static void ensureLayers( List<CustomTilemap> tiles, List<CustomTilemap> terrain, List<CustomTilemap> walls ) {
		tiles.removeIf( t -> t instanceof HallGroundTilemap || t instanceof HallCandleTilemap );
		terrain.removeIf( t -> t instanceof HallPropTilemap );
		walls.removeIf( t -> t instanceof HallUpperTilemap || t instanceof HallOverTilemap );
		tiles.add( new HallGroundTilemap() );
		tiles.add( new HallCandleTilemap() );
		terrain.add( new HallPropTilemap() );
		walls.add( new HallUpperTilemap() );
	}
}
