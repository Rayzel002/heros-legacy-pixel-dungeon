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
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.shatteredpixel.shatteredpixeldungeon.levels.Terrain;

import org.junit.jupiter.api.Test;

import java.util.ArrayDeque;
import java.util.HashSet;
import java.util.Set;

//The Sanctuary hall: 19x26, six gates in alcoves in pairs climbing north, an apse with an altar, and a stair
//out to the town. Its passable() helper is the hub's own (SanctuaryLayoutTest.walkable() belongs to the lairs).
class HallLayoutTest {

	private static final int W = HallLayout.WIDTH;
	private static final int H = HallLayout.HEIGHT;

	private static int cell( int x, int y ) {
		return y * W + x;
	}

	private static boolean isWall( int tile ) {
		return tile == Terrain.WALL || tile == Terrain.WALL_DECO;
	}

	private static boolean passable( int tile ) {
		return ( Terrain.flags[tile] & Terrain.PASSABLE ) != 0;
	}

	private static Set<Integer> reachableFrom( int start ) {
		int[] tiles = HallLayout.tiles();
		Set<Integer> seen = new HashSet<>();
		ArrayDeque<Integer> queue = new ArrayDeque<>();
		queue.add( start );
		seen.add( start );
		int[] steps = { 1, -1, W, -W };
		while (!queue.isEmpty()) {
			int cell = queue.poll();
			for (int step : steps) {
				int next = cell + step;
				if (next < 0 || next >= tiles.length || seen.contains( next ) || !passable( tiles[next] )) continue;
				if (Math.abs( step ) == 1 && next / W != cell / W) continue;
				seen.add( next );
				queue.add( next );
			}
		}
		return seen;
	}

	private static int count( char symbol ) {
		int n = 0;
		for (int c = 0; c < W * H; c++) if (HallLayout.symbol( c ) == symbol) n++;
		return n;
	}

	@Test
	void theHallIsNineteenByTwentySix() {
		assertEquals( 19, W );
		assertEquals( 26, H );
		assertEquals( W * H, HallLayout.tiles().length );
	}

	@Test
	void theArtistsCellsAreWhereTheMockHasThem() {
		int[][] gates = { { 3, 17 }, { 15, 17 }, { 3, 11 }, { 15, 11 }, { 3, 5 }, { 15, 5 } };
		for (int lair = 0; lair < gates.length; lair++) {
			assertEquals( cell( gates[lair][0], gates[lair][1] ), HallLayout.gateCell( lair ), "gate " + lair );
		}
		assertEquals( cell( 9, 20 ), HallLayout.entranceCell() );
		assertEquals( cell( 8, 22 ), HallLayout.keeperCell() );
	}

	@Test
	void gatesAreAlcovesFacingNorthWithPairsSharingARowAndEachPairHigher() {
		int[] tiles = HallLayout.tiles();
		for (int lair = 0; lair < 6; lair++) {
			int gate = HallLayout.gateCell( lair );
			assertEquals( Terrain.EXIT, tiles[gate] );
			assertFalse( passable( tiles[gate - W] ), "wall above gate " + lair );
			assertTrue( passable( tiles[gate + W] ), "open below gate " + lair );
			assertEquals( gate / W, HallLayout.gateCell( lair ^ 1 ) / W, "pair " + lair );
			if (lair >= 2) assertTrue( gate / W < HallLayout.gateCell( lair - 2 ) / W, "gate " + lair + " is higher" );
		}
	}

	@Test
	void eachGateIsFlankedByAStatueAndABrazier() {
		for (int lair = 0; lair < 6; lair++) {
			int gate = HallLayout.gateCell( lair );
			boolean left = lair % 2 == 0;
			assertEquals( 'S', HallLayout.symbol( gate + ( left ? -1 : 1 ) ), "statue of gate " + lair );
			assertEquals( 'B', HallLayout.symbol( gate + ( left ? 1 : -1 ) ), "brazier of gate " + lair );
		}
	}

	@Test
	void arrivalIsTheStairFootBetweenTwoStairCells() {
		int arrival = HallLayout.arrivalCell();
		int[] tiles = HallLayout.tiles();

		assertEquals( HallLayout.entranceCell() + 2 * W, arrival );
		assertEquals( Terrain.EMPTY, tiles[arrival] );
		assertEquals( cell( 9, 22 ), arrival );
		assertEquals( Terrain.CUSTOM_DECO_EMPTY, tiles[arrival - W] );
	}

	@Test
	void everyStairCellIsPassableAndThereIsOneWayHomeAndSixGates() {
		int[] tiles = HallLayout.tiles();
		int[] stair = HallLayout.stairCells();

		assertEquals( 6, stair.length );
		for (int c : stair) {
			assertTrue( passable( tiles[c] ), "stair cell " + c );
			assertTrue( c % W >= 8 && c % W <= 10 && c / W >= 20 && c / W <= 21 );
		}
		int entrances = 0, exits = 0;
		for (int t : tiles) {
			if (t == Terrain.ENTRANCE) entrances++;
			if (t == Terrain.EXIT) exits++;
		}
		assertEquals( 1, entrances );
		assertEquals( 6, exits );
	}

	@Test
	void propsAreSolidDecorationsWithTheMocksCounts() {
		int[] tiles = HallLayout.tiles();

		assertEquals( 6, count( 'S' ) );
		assertEquals( 12, count( 'B' ) );
		assertEquals( 4, count( 'c' ) );
		assertEquals( 3, count( 'A' ) );
		for (int c = 0; c < tiles.length; c++) {
			char s = HallLayout.symbol( c );
			if (s == 'S' || s == 'B' || s == 'c' || s == 'A') {
				assertEquals( Terrain.CUSTOM_DECO, tiles[c], "prop at " + c );
			}
		}
	}

	@Test
	void groundCellsAreEmptyAndStairWingsArePassableDecoration() {
		int[] tiles = HallLayout.tiles();
		for (int c = 0; c < tiles.length; c++) {
			char s = HallLayout.symbol( c );
			if (s == '.' || s == 'k' || s == '=') assertEquals( Terrain.EMPTY, tiles[c], "ground " + c );
			if (s == 'P') assertEquals( Terrain.CUSTOM_DECO_EMPTY, tiles[c], "stair wing " + c );
		}
		assertEquals( 5, count( 'P' ) );
	}

	@Test
	void carvedWallDecoOnlyOnTheUpperRows() {
		int[] tiles = HallLayout.tiles();
		for (int c = 0; c < tiles.length; c++) {
			boolean upper = c / W <= 4;
			if (HallLayout.symbol( c ) == '#') {
				assertEquals( upper ? Terrain.WALL_DECO : Terrain.WALL, tiles[c], "wall at " + c );
			}
		}
	}

	@Test
	void arrivalReachesEveryGateTheKeeperAndTheWayHome() {
		Set<Integer> seen = reachableFrom( HallLayout.arrivalCell() );

		for (int lair = 0; lair < 6; lair++) assertTrue( seen.contains( HallLayout.gateCell( lair ) ), "gate " + lair );
		assertTrue( seen.contains( HallLayout.keeperCell() ) );
		assertTrue( seen.contains( HallLayout.entranceCell() ) );
	}

	@Test
	void theWayHomeIsTheOnlyRouteToTheStairHead() {
		//(9,21) is the only passable neighbour of the entrance from the hall side
		int[] tiles = HallLayout.tiles();
		int entrance = HallLayout.entranceCell();

		assertTrue( passable( tiles[entrance + W] ) );
		assertFalse( passable( tiles[entrance - W] ) );
	}

	@Test
	void theOuterRingIsWallAndNoTransitionCellSitsOnIt() {
		int[] tiles = HallLayout.tiles();
		for (int x = 0; x < W; x++) {
			assertTrue( isWall( tiles[x] ) );
			assertTrue( isWall( tiles[( H - 1 ) * W + x] ) );
		}
		for (int y = 0; y < H; y++) {
			assertTrue( isWall( tiles[y * W] ) );
			assertTrue( isWall( tiles[y * W + W - 1] ) );
		}
	}

	@Test
	void anOldElevenByThirteenHubIsRecognisedAsOld() {
		assertTrue( HallLayout.hasCurrentSize( 19, 26 ) );
		assertFalse( HallLayout.hasCurrentSize( 11, 13 ) );
		assertFalse( HallLayout.hasCurrentSize( 25, 13 ) );
	}

	@Test
	void gateCellsRejectAnUnknownLair() {
		boolean thrown = false;
		try {
			HallLayout.gateCell( 6 );
		} catch (IllegalArgumentException e) {
			thrown = true;
		}
		assertTrue( thrown );
	}
}
