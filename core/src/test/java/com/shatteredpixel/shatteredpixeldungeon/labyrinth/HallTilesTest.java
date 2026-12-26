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

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

//The hall's frame rules: which picture of the parts sheet each tilemap draws on each cell.
class HallTilesTest {

	private static final int W = HallLayout.WIDTH;
	private static final int H = HallLayout.HEIGHT;

	private static int cell( int x, int y ) {
		return y * W + x;
	}

	private static byte[] variance( int v ) {
		byte[] all = new byte[W * H];
		java.util.Arrays.fill( all, (byte) v );
		return all;
	}

	private static int[] ground( int v ) {
		return HallTiles.ground( HallLayout.tiles(), variance( v ) );
	}

	@Test
	void theEntryIsRawRockTheNaveHasStepsAndTheUpperTierIsPolished() {
		assertEquals( HallTiles.RAW, ground( 99 )[cell( 9, 22 )] );
		assertEquals( HallTiles.RAW_ALT, ground( 20 )[cell( 9, 22 )] );
		assertEquals( HallTiles.RAW_DECO, ground( 5 )[cell( 9, 22 )] );
		assertEquals( HallTiles.STEP, ground( 10 )[cell( 9, 4 )] );
		assertEquals( HallTiles.STEP_ALT, ground( 80 )[cell( 9, 4 )] );
		assertEquals( HallTiles.POLISHED, ground( 80 )[cell( 2, 6 )] );
		assertEquals( HallTiles.POLISHED_ALT, ground( 10 )[cell( 2, 6 )] );
	}

	@Test
	void theMiddleTiersUseTheSixFloorPictures() {
		int cell = cell( 9, 13 );

		assertEquals( HallTiles.FLOOR_DECO_ALT, ground( 3 )[cell] );
		assertEquals( HallTiles.FLOOR_DECO, ground( 9 )[cell] );
		assertEquals( HallTiles.FLOOR_ALT_1, ground( 30 )[cell] );
		assertEquals( HallTiles.FLOOR_ALT_2, ground( 55 )[cell] );
		assertEquals( HallTiles.FLOOR, ground( 90 )[cell] );
	}

	@Test
	void propCellsHaveTheirFloorUnderThem() {
		//statue (2,17) is in the raw-free middle band's lowest tier: a floor picture, not a hole
		assertTrue( ground( 90 )[cell( 2, 17 )] >= 0 );
		assertTrue( ground( 90 )[cell( 8, 2 )] >= 0, "the altar's own cell" );
	}

	@Test
	void gateCellsAndTheStairBlockDrawNothingOnTheGround() {
		int[] ground = ground( 50 );

		for (int lair = 0; lair < 6; lair++) assertEquals( -1, ground[HallLayout.gateCell( lair )], "gate " + lair );
		for (int y = 19; y <= 21; y++) {
			for (int x = 8; x <= 10; x++) assertEquals( -1, ground[cell( x, y )], "stair " + x + "," + y );
		}
	}

	@Test
	void theSpecialWallFacesAreTheLedgeTheNichesAndTheCarvedApseNiches() {
		int[] ground = ground( 50 );

		assertEquals( HallTiles.LEDGE, ground[cell( 5, 5 )] );
		assertEquals( HallTiles.LEDGE, ground[cell( 13, 5 )] );
		assertEquals( HallTiles.NICHE, ground[cell( 5, 11 )] );
		assertEquals( HallTiles.NICHE, ground[cell( 13, 11 )] );
		for (int[] c : new int[][]{ { 6, 2 }, { 12, 2 }, { 7, 1 }, { 11, 1 } }) {
			assertEquals( HallTiles.NICHE_CARVED, ground[cell( c[0], c[1] )], c[0] + "," + c[1] );
		}
	}

	@Test
	void plainWallsAndHiddenRockDrawNothingOnTheGround() {
		int[] ground = ground( 50 );

		assertEquals( -1, ground[cell( 0, 0 )] );
		assertEquals( -1, ground[cell( 9, 0 )] );
		assertEquals( -1, ground[cell( 5, 17 )], "the lowest stub face is plain rock" );
		assertEquals( -1, ground[cell( 3, 16 )], "the wall above a gate: the gate front covers it" );
	}

	@Test
	void everyGateFrontIsA3x3BlockAboveItsGate() {
		int[] upper = HallTiles.upper();

		for (int lair = 0; lair < 6; lair++) {
			int gate = HallLayout.gateCell( lair );
			int gx = gate % W, gy = gate / W;
			for (int r = 0; r < 3; r++) {
				for (int c = 0; c < 3; c++) {
					assertEquals( HallTiles.GATE + lair * 9 + r * 3 + c, upper[cell( gx - 1 + c, gy - 3 + r )],
							"gate " + lair + " frame " + r + "," + c );
				}
			}
		}
	}

	@Test
	void overFogLayerHoldsTheGateFrontsUpperRowsWithTheTopsOverThem() {
		int[] layer = HallTiles.overFog( variance( 90 ) );
		int[] fronts = HallTiles.gateFronts();
		int[] feet = HallTiles.props();
		int[] tops = HallTiles.over( variance( 90 ) );

		for (int c = 0; c < layer.length; c++) {
			boolean foot = fronts[c] >= HallTiles.GATE && feet[c] == fronts[c];
			assertEquals( tops[c] >= 0 ? tops[c] : foot ? -1 : fronts[c], layer[c], "cell " + c );
		}
		assertEquals( 54, count( fronts ), "six 3x3 fronts" );
		assertEquals( HallTiles.GATE + 4 * 9, layer[cell( 2, 2 )], "gate 4's top-left frame, the first fogged cell" );
	}

	@Test
	void noGateFrontPictureOverTheFogCoversACharacterOrItsHead() {
		int[] layer = HallTiles.overFog( variance( 90 ) );
		int[] tiles = HallLayout.tiles();

		for (int c = 0; c < layer.length; c++) {
			if (layer[c] < HallTiles.GATE || layer[c] >= HallTiles.ALTAR) continue;    //braziers' tops overhang the nave on purpose
			boolean standable = ( com.shatteredpixel.shatteredpixeldungeon.levels.Terrain.flags[tiles[c]]
					& com.shatteredpixel.shatteredpixeldungeon.levels.Terrain.PASSABLE ) != 0;
			assertTrue( !standable, "cell " + c + " is walkable" );
			if (c + W < tiles.length) {
				boolean below = ( com.shatteredpixel.shatteredpixeldungeon.levels.Terrain.flags[tiles[c + W]]
						& com.shatteredpixel.shatteredpixeldungeon.levels.Terrain.PASSABLE ) != 0;
				assertTrue( !below, "cell " + c + " sits over the head of a character standing below it" );
			}
		}
	}

	@Test
	void theGateFrontsFootRowDrawsUnderTheCharactersInTheProps() {
		int[] props = HallTiles.props();

		for (int lair = 0; lair < 6; lair++) {
			int gate = HallLayout.gateCell( lair );
			for (int col = 0; col < 3; col++) {
				assertEquals( HallTiles.GATE + lair * 9 + 6 + col, props[gate - W - 1 + col], "gate " + lair + " foot " + col );
			}
		}
	}

	@Test
	void theUnderFogLayerKeepsOnlyTheAltarRow() {
		int[] altar = HallTiles.altarRow();

		assertEquals( 5, count( altar ) );
		for (int col = 0; col < 5; col++) assertEquals( HallTiles.ALTAR + col, altar[cell( 7 + col, 1 )] );
	}

	@Test
	void theAltarIsSplitAcrossRowOneAndRowTwoOverFiveCells() {
		int[] upper = HallTiles.upper();
		int[] props = HallTiles.props();

		for (int col = 0; col < 5; col++) {
			assertEquals( HallTiles.ALTAR + col, upper[cell( 7 + col, 1 )] );
			assertEquals( HallTiles.ALTAR + 5 + col, props[cell( 7 + col, 2 )] );
		}
	}

	@Test
	void theStairIsNineFramesOverTheOutcrop() {
		int[] props = HallTiles.props();

		for (int r = 0; r < 3; r++) {
			for (int c = 0; c < 3; c++) assertEquals( HallTiles.STAIR + r * 3 + c, props[cell( 8 + c, 19 + r )] );
		}
	}

	@Test
	void statuesFollowTheGateBesideThemAndBraziersAreAllTheSame() {
		int[] props = HallTiles.props();

		for (int lair = 0; lair < 6; lair++) {
			int gate = HallLayout.gateCell( lair );
			int statue = gate + ( lair % 2 == 0 ? -1 : 1 );
			int brazier = gate + ( lair % 2 == 0 ? 1 : -1 );
			assertEquals( HallTiles.STATUE + lair, props[statue], "statue " + lair );
			assertEquals( HallTiles.BRAZIER, props[brazier], "brazier " + lair );
		}
	}

	@Test
	void overhangsSitOneRowAboveTheirBodies() {
		int[] over = HallTiles.over( variance( 90 ) );

		for (int lair = 0; lair < 6; lair++) {
			int gate = HallLayout.gateCell( lair );
			int statue = gate + ( lair % 2 == 0 ? -1 : 1 );
			int brazier = gate + ( lair % 2 == 0 ? 1 : -1 );
			assertEquals( HallTiles.STATUE_OVER + lair, over[statue - W], "statue top " + lair );
			assertEquals( HallTiles.BRAZIER_OVER, over[brazier - W], "brazier top " + lair );
		}
		assertEquals( HallTiles.CANDLES + 1, over[cell( 2, 5 )] );
	}

	@Test
	void candlesPickTheAltTwinBelowFiftyAndKeepTheirOverhangInStep() {
		int[] plain = HallTiles.candles( variance( 90 ) );
		int[] alt = HallTiles.candles( variance( 10 ) );

		assertEquals( HallTiles.CANDLES, plain[cell( 2, 6 )] );
		assertEquals( HallTiles.CANDLES_ALT, alt[cell( 2, 6 )] );
		assertEquals( HallTiles.CANDLES_ALT + 1, HallTiles.over( variance( 10 ) )[cell( 2, 5 )] );
		assertEquals( 4, count( plain ) );
	}

	private static int count( int[] frames ) {
		int n = 0;
		for (int f : frames) if (f >= 0) n++;
		return n;
	}

	@Test
	void everyFrameIsInsideThePartsSheet() {
		byte[] v = variance( 50 );
		int[][] layers = { HallTiles.ground( HallLayout.tiles(), v ), HallTiles.candles( v ), HallTiles.props(),
				HallTiles.upper(), HallTiles.over( v ), HallTiles.overFog( v ) };
		for (int[] layer : layers) {
			assertEquals( W * H, layer.length );
			for (int f : layer) assertTrue( f >= -1 && f < HallTiles.FRAMES, "frame " + f );
		}
	}

	@Test
	void theSheetNumbersFollowThePackersOrder() {
		assertEquals( 0, HallTiles.RAW );
		assertEquals( 3, HallTiles.STEP );
		assertEquals( 5, HallTiles.NICHE );
		assertEquals( 8, HallTiles.CANDLES );
		assertEquals( 12, HallTiles.STATUE );
		assertEquals( 18, HallTiles.STATUE_OVER );
		assertEquals( 24, HallTiles.BRAZIER );
		assertEquals( 26, HallTiles.GATE );
		assertEquals( 80, HallTiles.ALTAR );
		assertEquals( 90, HallTiles.STAIR );
		assertEquals( 99, HallTiles.FLOOR );
		assertEquals( 106, HallTiles.FRAMES );
	}

	@Test
	void infoNamesGateFrontsStatuesBraziersTheAltarAndTheStair() {
		for (int lair = 0; lair < 6; lair++) {
			int gate = HallLayout.gateCell( lair );
			assertEquals( "" + lair, HallTiles.infoKey( gate - W ), "front of gate " + lair );
			assertEquals( "" + lair, HallTiles.infoKey( gate - 3 * W - 1 ), "top left of gate " + lair );
			assertEquals( "statue", HallTiles.infoKey( gate + ( lair % 2 == 0 ? -1 : 1 ) ) );
			assertEquals( "brazier", HallTiles.infoKey( gate + ( lair % 2 == 0 ? 1 : -1 ) ) );
		}
		assertEquals( "altar", HallTiles.infoKey( cell( 9, 1 ) ) );
		assertEquals( "altar", HallTiles.infoKey( cell( 7, 2 ) ), "the wings count as the altar" );
		assertEquals( "stair", HallTiles.infoKey( HallLayout.entranceCell() ) );
		assertEquals( "stair", HallTiles.infoKey( cell( 9, 19 ) ) );
		assertEquals( null, HallTiles.infoKey( cell( 9, 12 ) ) );
		assertEquals( null, HallTiles.infoKey( -1 ) );
	}

	@Test
	void infoFrameIsThePictureTheCellShows() {
		int gate = HallLayout.gateCell( 3 );

		assertEquals( HallTiles.GATE + 3 * 9 + 1 * 3 + 1, HallTiles.infoFrame( gate - 2 * W ) );
		assertEquals( HallTiles.ALTAR + 2, HallTiles.infoFrame( cell( 9, 1 ) ) );
		assertEquals( HallTiles.ALTAR + 5 + 2, HallTiles.infoFrame( cell( 9, 2 ) ) );
		assertEquals( HallTiles.STAIR + 4, HallTiles.infoFrame( HallLayout.entranceCell() ) );
		assertEquals( -1, HallTiles.infoFrame( cell( 9, 12 ) ) );
	}

	@Test
	void ensureLayersLeavesExactlyOneOfEachInDrawOrder() {
		java.util.ArrayList<com.shatteredpixel.shatteredpixeldungeon.tiles.CustomTilemap> tiles = new java.util.ArrayList<>();
		java.util.ArrayList<com.shatteredpixel.shatteredpixeldungeon.tiles.CustomTilemap> terrain = new java.util.ArrayList<>();
		java.util.ArrayList<com.shatteredpixel.shatteredpixeldungeon.tiles.CustomTilemap> walls = new java.util.ArrayList<>();
		walls.add( new HallOverTilemap() );      //stale entries from a save, in the wrong order
		walls.add( new HallUpperTilemap() );
		terrain.add( new HallPropTilemap() );
		tiles.add( new HallCandleTilemap() );

		HallTiles.ensureLayers( tiles, terrain, walls );
		HallTiles.ensureLayers( tiles, terrain, walls );

		assertEquals( 2, tiles.size() );
		assertTrue( tiles.get( 0 ) instanceof HallGroundTilemap );
		assertTrue( tiles.get( 1 ) instanceof HallCandleTilemap );
		assertEquals( 1, terrain.size() );
		assertTrue( terrain.get( 0 ) instanceof HallPropTilemap );
		assertEquals( 1, walls.size(), "the retired over layer is dropped" );
		assertTrue( walls.get( 0 ) instanceof HallUpperTilemap );
		for (com.shatteredpixel.shatteredpixeldungeon.tiles.CustomTilemap layer : tiles) {
			assertEquals( W, layer.tileW );
			assertEquals( H, layer.tileH );
		}
	}
}
