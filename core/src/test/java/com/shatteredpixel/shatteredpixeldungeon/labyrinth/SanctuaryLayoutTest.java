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

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.shatteredpixel.shatteredpixeldungeon.levels.Terrain;
import com.shatteredpixel.shatteredpixeldungeon.mechanics.ShadowCaster;

import org.junit.jupiter.api.Test;

import java.util.ArrayDeque;
import java.util.HashSet;
import java.util.Set;

class SanctuaryLayoutTest {

	private static boolean walkable( int tile ) {
		return tile == Terrain.EMPTY || tile == Terrain.EMPTY_SP || tile == Terrain.EXIT || tile == Terrain.ENTRANCE
				|| tile == Terrain.DOOR;
	}

	//The hall has props that block (CUSTOM_DECO) and stair cells that do not (CUSTOM_DECO_EMPTY): use the flags.
	private static boolean hubPassable( int tile ) {
		return ( Terrain.flags[tile] & Terrain.PASSABLE ) != 0;
	}

	private static Set<Integer> reachableFromEntrance() {
		int[] tiles = SanctuaryLayout.tiles();
		int w = SanctuaryLayout.WIDTH;
		Set<Integer> seen = new HashSet<>();
		ArrayDeque<Integer> queue = new ArrayDeque<>();
		queue.add( SanctuaryLayout.entranceCell() );
		seen.add( SanctuaryLayout.entranceCell() );
		int[] steps = { 1, -1, w, -w };
		while (!queue.isEmpty()) {
			int cell = queue.poll();
			for (int step : steps) {
				int next = cell + step;
				if (next < 0 || next >= tiles.length || seen.contains( next ) || !hubPassable( tiles[next] )) continue;
				//no wrapping across a row edge
				if (Math.abs( step ) == 1 && next / w != cell / w) continue;
				seen.add( next );
				queue.add( next );
			}
		}
		return seen;
	}

	@Test
	void sizeMatchesTheTileArray() {
		assertEquals( SanctuaryLayout.WIDTH * SanctuaryLayout.HEIGHT, SanctuaryLayout.tiles().length );
	}

	@Test
	void hasSixDistinctGatesAllMarkedAsExits() {
		Set<Integer> gates = new HashSet<>();
		int[] tiles = SanctuaryLayout.tiles();
		for (int lair = 0; lair < SanctuaryRules.LAIRS; lair++) {
			int cell = SanctuaryLayout.gateCell( lair );
			assertTrue( gates.add( cell ), "gate " + lair + " repeats a cell" );
			assertEquals( Terrain.EXIT, tiles[cell] );
		}
		assertEquals( 6, gates.size() );
	}

	@Test
	void gatesAreTheOnlyExitTiles() {
		int exits = 0;
		for (int t : SanctuaryLayout.tiles()) {
			if (t == Terrain.EXIT) exits++;
		}
		assertEquals( SanctuaryRules.LAIRS, exits );
	}

	@Test
	void entranceIsPassableAndAlone() {
		int[] tiles = SanctuaryLayout.tiles();
		int entrances = 0;
		for (int t : tiles) {
			if (t == Terrain.ENTRANCE) entrances++;
		}

		assertEquals( 1, entrances );
		assertEquals( Terrain.ENTRANCE, tiles[SanctuaryLayout.entranceCell()] );
	}

	@Test
	void everyGateCanBeReachedFromTheEntrance() {
		Set<Integer> reachable = reachableFromEntrance();
		for (int lair = 0; lair < SanctuaryRules.LAIRS; lair++) {
			assertTrue( reachable.contains( SanctuaryLayout.gateCell( lair ) ), "gate " + lair );
		}
	}

	@Test
	void gatesAreNotTheEntrance() {
		for (int lair = 0; lair < SanctuaryRules.LAIRS; lair++) {
			assertNotEquals( SanctuaryLayout.entranceCell(), SanctuaryLayout.gateCell( lair ) );
		}
	}

	@Test
	void outerRingHoldsNoOpenGround() {
		int[] tiles = SanctuaryLayout.tiles();
		int w = SanctuaryLayout.WIDTH, h = SanctuaryLayout.HEIGHT;
		for (int x = 0; x < w; x++) {
			assertTrue( tiles[x] == Terrain.WALL || tiles[x] == Terrain.WALL_DECO );
			assertTrue( tiles[(h - 1) * w + x] == Terrain.WALL || tiles[(h - 1) * w + x] == Terrain.WALL_DECO );
		}
	}

	@Test
	void keeperStandsBesideTheArrivalCellOffTheStraightPathUp() {
		int w = SanctuaryLayout.WIDTH;
		int keeper = SanctuaryLayout.keeperCell();
		int arrival = SanctuaryLayout.arrivalCell();

		assertEquals( 1, Math.abs( keeper - arrival ), "next to the arrival, same row" );
		assertEquals( arrival / w, keeper / w );
		assertNotEquals( w / 2, keeper % w, "the middle column is the way up" );
	}

	@Test
	void topOfTheNaveHoldsNoNpcMarker() {
		for (int cell = 0; cell < SanctuaryLayout.tiles().length; cell++) {
			if (cell != SanctuaryLayout.keeperCell()) continue;
			assertTrue( cell / SanctuaryLayout.WIDTH > SanctuaryLayout.HEIGHT / 2 );
		}
	}

	@Test
	void everyGateAndTheKeeperCanBeReachedFromTheArrivalCell() {
		int[] tiles = SanctuaryLayout.tiles();
		int w = SanctuaryLayout.WIDTH;
		Set<Integer> seen = new HashSet<>();
		ArrayDeque<Integer> queue = new ArrayDeque<>();
		queue.add( SanctuaryLayout.arrivalCell() );
		seen.add( SanctuaryLayout.arrivalCell() );
		int[] steps = { 1, -1, w, -w };
		while (!queue.isEmpty()) {
			int cell = queue.poll();
			for (int step : steps) {
				int next = cell + step;
				if (next < 0 || next >= tiles.length || seen.contains( next ) || !hubPassable( tiles[next] )) continue;
				if (Math.abs( step ) == 1 && next / w != cell / w) continue;
				seen.add( next );
				queue.add( next );
			}
		}
		for (int lair = 0; lair < SanctuaryRules.LAIRS; lair++) {
			assertTrue( seen.contains( SanctuaryLayout.gateCell( lair ) ), "gate " + lair );
		}
		assertTrue( seen.contains( SanctuaryLayout.keeperCell() ) );
		assertTrue( seen.contains( SanctuaryLayout.entranceCell() ) );
	}

	@Test
	void aSavedHubOfAnotherSizeIsRecognisedAsOld() {
		assertTrue( SanctuaryLayout.hasCurrentSize( SanctuaryLayout.WIDTH, SanctuaryLayout.HEIGHT ) );
		assertFalse( SanctuaryLayout.hasCurrentSize( 25, 13 ) );
	}

	@Test
	void keeperStandsOnOpenGroundReachableFromTheEntrance() {
		int cell = SanctuaryLayout.keeperCell();

		assertEquals( Terrain.EMPTY, SanctuaryLayout.tiles()[cell] );
		assertTrue( reachableFromEntrance().contains( cell ) );
	}

	private static final int W = SanctuaryLayout.lairWidth( 0 );

	private static int cell( int x, int y ) {
		return y * W + x;
	}

	private static int h( int lair ) {
		return SanctuaryLayout.lairHeight( lair );
	}

	//Cells the hero can walk to from the lair's entrance; a locked door counts as a wall unless doorOpen.
	private static Set<Integer> lairReachable( int lair, boolean doorOpen ) {
		int[] tiles = SanctuaryLayout.lairTiles( lair );
		Set<Integer> seen = new HashSet<>();
		ArrayDeque<Integer> queue = new ArrayDeque<>();
		queue.add( SanctuaryLayout.lairEntranceCell( lair ) );
		seen.add( SanctuaryLayout.lairEntranceCell( lair ) );
		int[] steps = { 1, -1, W, -W };
		while (!queue.isEmpty()) {
			int cell = queue.poll();
			for (int step : steps) {
				int next = cell + step;
				if (next < 0 || next >= tiles.length || seen.contains( next )) continue;
				boolean open = walkable( tiles[next] ) || ( doorOpen && tiles[next] == Terrain.LOCKED_DOOR );
				if (!open) continue;
				if (Math.abs( step ) == 1 && next / W != cell / W) continue;
				seen.add( next );
				queue.add( next );
			}
		}
		return seen;
	}

	@Test
	void everyLairHasOneEntranceAndNoOtherTransition() {
		for (int lair = 0; lair < SanctuaryRules.LAIRS; lair++) {
			int entrances = 0;
			for (int t : SanctuaryLayout.lairTiles( lair )) {
				if (t == Terrain.ENTRANCE) entrances++;
				assertNotEquals( Terrain.EXIT, t );
			}
			assertEquals( 1, entrances );
			assertEquals( Terrain.ENTRANCE, SanctuaryLayout.lairTiles( lair )[SanctuaryLayout.lairEntranceCell( lair )] );
			assertEquals( SanctuaryLayout.lairWidth( lair ) * h( lair ), SanctuaryLayout.lairTiles( lair ).length );
		}
	}

	@Test
	void onlyTheQuarryGrows() {
		assertEquals( 15, SanctuaryLayout.lairWidth( 0 ) );
		assertEquals( 24, SanctuaryLayout.lairHeight( 0 ) );
		for (int lair = 1; lair < SanctuaryRules.LAIRS; lair++) {
			assertEquals( 15, SanctuaryLayout.lairWidth( lair ) );
			assertEquals( 16, SanctuaryLayout.lairHeight( lair ) );
		}
	}

	@Test
	void beastAndDescendantsStandOnDistinctReachableOpenGround() {
		for (int lair = 0; lair < SanctuaryRules.LAIRS; lair++) {
			Set<Integer> cells = new HashSet<>();
			cells.add( SanctuaryLayout.beastCell( lair ) );
			for (int cell : SanctuaryLayout.descendantCells( lair )) {
				assertTrue( cells.add( cell ), "cell repeats in lair " + lair );
			}
			assertEquals( lair == 0 ? 5 : 4, cells.size() );
			Set<Integer> reachable = lairReachable( lair, true );
			for (int cell : cells) {
				assertEquals( Terrain.EMPTY, SanctuaryLayout.lairTiles( lair )[cell] );
				assertTrue( reachable.contains( cell ) );
			}
			assertNotEquals( SanctuaryLayout.lairEntranceCell( lair ), SanctuaryLayout.beastCell( lair ) );
		}
	}

	@Test
	void thePortalFindsASiteNextToTheBeast() {
		for (int lair = 0; lair < SanctuaryRules.LAIRS; lair++) {
			int[] tiles = SanctuaryLayout.lairTiles( lair );
			int w = SanctuaryLayout.lairWidth( lair );
			boolean[] wall = new boolean[tiles.length];
			boolean[] open = new boolean[tiles.length];
			for (int i = 0; i < tiles.length; i++) {
				wall[i] = tiles[i] == Terrain.WALL;
				open[i] = walkable( tiles[i] );
			}

			int site = PortalSite.choose( wall, open, new boolean[tiles.length], w, SanctuaryLayout.beastCell( lair ) );

			assertTrue( site >= 0 );
			assertTrue( wall[site] && wall[site + 1] );
			assertTrue( open[site + w] );
		}
	}

	private static void assertNoTransitionOnBorder( int[] tiles, int w, int h ) {
		for (int y = 0; y < h; y++) {
			for (int x = 0; x < w; x++) {
				if (x != 0 && y != 0 && x != w - 1 && y != h - 1) continue;
				int t = tiles[y * w + x];
				assertTrue( t != Terrain.ENTRANCE && t != Terrain.EXIT, "transition on the border at " + x + "," + y );
			}
		}
	}

	@Test
	void noTransitionSitsOnTheMapBorder() {
		assertNoTransitionOnBorder( SanctuaryLayout.tiles(), SanctuaryLayout.WIDTH, SanctuaryLayout.HEIGHT );
		for (int lair = 0; lair < SanctuaryRules.LAIRS; lair++) {
			assertNoTransitionOnBorder( SanctuaryLayout.lairTiles( lair ), SanctuaryLayout.lairWidth( lair ), h( lair ) );
		}
	}

	@Test
	void otherLairsKeepTheSharedTemplate() {
		for (int lair = 2; lair < SanctuaryRules.LAIRS; lair++) {
			assertArrayEquals( SanctuaryLayout.lairTiles( 1 ), SanctuaryLayout.lairTiles( lair ) );
			assertEquals( SanctuaryLayout.beastCell( 1 ), SanctuaryLayout.beastCell( lair ) );
		}
		for (int lair = 1; lair < SanctuaryRules.LAIRS; lair++) {
			for (int t : SanctuaryLayout.lairTiles( lair )) {
				assertNotEquals( Terrain.DOOR, t );
				assertNotEquals( Terrain.LOCKED_DOOR, t );
			}
			assertEquals( -1, SanctuaryLayout.lockedDoorCell( lair ) );
		}
	}

	@Test
	void quarryIsTwoRoomsJoinedByOneLockedDoor() {
		int locked = 0;
		for (int t : SanctuaryLayout.lairTiles( 0 )) {
			assertNotEquals( Terrain.DOOR, t );
			if (t == Terrain.LOCKED_DOOR) locked++;
		}
		assertEquals( 1, locked );
		assertEquals( cell( 7, 14 ), SanctuaryLayout.lockedDoorCell( 0 ) );
		assertEquals( Terrain.LOCKED_DOOR, SanctuaryLayout.lairTiles( 0 )[SanctuaryLayout.lockedDoorCell( 0 )] );
		Set<Integer> closed = lairReachable( 0, false );
		Set<Integer> open = lairReachable( 0, true );
		assertFalse( closed.contains( SanctuaryLayout.beastCell( 0 ) ) );
		for (int cell : SanctuaryLayout.descendantCells( 0 )) assertTrue( closed.contains( cell ) );
		assertTrue( open.contains( SanctuaryLayout.beastCell( 0 ) ) );
	}

	//Grove floor the beast can charge across: bare ground or leaf litter.
	private static boolean groveFloor( int tile ) {
		return tile == Terrain.EMPTY || tile == Terrain.GRASS;
	}

	private static boolean wallish( int tile ) {
		return tile == Terrain.WALL || tile == Terrain.WALL_DECO;
	}

	@Test
	void beastRoomIsRound() {
		int[] tiles = SanctuaryLayout.lairTiles( 0 );
		int[] widths = { 5, 9, 11, 11, 13, 13, 13, 13, 13, 11, 11, 9, 5 };
		for (int y = 1; y <= 13; y++) {
			int first = -1, last = -1;
			for (int x = 0; x < W; x++) {
				if (wallish( tiles[cell( x, y )] )) continue;
				if (first < 0) first = x;
				last = x;
			}
			assertEquals( widths[y - 1], last - first + 1, "row " + y );
			assertEquals( W - 1, first + last, "row " + y + " is centred on x=7" );
		}
	}

	@Test
	void grovePillarsHaveWalkableRings() {
		int[] tiles = SanctuaryLayout.lairTiles( 0 );
		int beast = SanctuaryLayout.beastCell( 0 );
		int statues = 0;
		int blocks = 0;
		for (int i = 0; i < tiles.length; i++) {
			if (!HornfatherRules.isPillar( tiles[i] )) continue;
			statues++;
			int x = i % W, y = i / W;
			if (HornfatherRules.isPillar( tiles[cell( x - 1, y )] ) || HornfatherRules.isPillar( tiles[cell( x, y - 1 )] )) continue;
			blocks++;
			assertTrue( HornfatherRules.isPillar( tiles[cell( x + 1, y )] ) );
			assertTrue( HornfatherRules.isPillar( tiles[cell( x, y + 1 )] ) );
			assertTrue( HornfatherRules.isPillar( tiles[cell( x + 1, y + 1 )] ) );
			//the one walled ring corner points away from the beast
			int cx = beast % W < x ? x + 2 : x - 1;
			int cy = beast / W < y ? y + 2 : y - 1;
			Set<Integer> ring = new HashSet<>();
			for (int rx = x - 1; rx <= x + 2; rx++) {
				for (int ry = y - 1; ry <= y + 2; ry++) {
					if (rx >= x && rx <= x + 1 && ry >= y && ry <= y + 1) continue;
					int t = tiles[cell( rx, ry )];
					if (rx == cx && ry == cy) {
						assertTrue( wallish( t ), "outer corner of the pillar at " + x + "," + y );
					} else {
						assertTrue( groveFloor( t ), "ring of the pillar at " + x + "," + y + ": " + rx + "," + ry );
						ring.add( cell( rx, ry ) );
					}
				}
			}
			//the hero can still walk all the way round, cutting the missing corner with a diagonal step
			Set<Integer> seen = new HashSet<>();
			ArrayDeque<Integer> queue = new ArrayDeque<>();
			int start = ring.iterator().next();
			seen.add( start );
			queue.add( start );
			while (!queue.isEmpty()) {
				int c = queue.poll();
				for (int dx = -1; dx <= 1; dx++) {
					for (int dy = -1; dy <= 1; dy++) {
						int n = cell( c % W + dx, c / W + dy );
						if (ring.contains( n ) && seen.add( n )) queue.add( n );
					}
				}
			}
			assertEquals( ring.size(), seen.size(), "ring of the pillar at " + x + "," + y + " is connected" );
		}
		assertEquals( 4, blocks );
		assertEquals( 16, statues );
	}

	@Test
	void beastLanesKeepTheirLengths() {
		int[] tiles = SanctuaryLayout.lairTiles( 0 );
		int beast = SanctuaryLayout.beastCell( 0 );
		int[][] lanes = { { 0, -1, 6 }, { 1, 0, 6 }, { -1, 0, 6 }, { 0, 1, 4 } };
		for (int[] lane : lanes) {
			int x = beast % W, y = beast / W, steps = 0;
			while (groveFloor( tiles[cell( x + lane[0], y + lane[1] )] )) {
				x += lane[0];
				y += lane[1];
				steps++;
			}
			assertEquals( lane[2], steps, "lane " + lane[0] + "," + lane[1] );
		}
	}

	@Test
	void everyDiagonalFromTheBeastEndsInAPillar() {
		int[] tiles = SanctuaryLayout.lairTiles( 0 );
		int beast = SanctuaryLayout.beastCell( 0 );
		for (int dx = -1; dx <= 1; dx += 2) {
			for (int dy = -1; dy <= 1; dy += 2) {
				int x = beast % W, y = beast / W, steps = 0;
				do {
					x += dx;
					y += dy;
					steps++;
				} while (groveFloor( tiles[cell( x, y )] ));
				assertTrue( HornfatherRules.isPillar( tiles[cell( x, y )] ), "diagonal " + dx + "," + dy );
				assertEquals( 3, steps );
			}
		}
	}

	@Test
	void wallDecoOnlyOnFaces() {
		int[] tiles = SanctuaryLayout.lairTiles( 0 );
		int faces = 0, deco = 0;
		for (int i = 0; i + W < tiles.length; i++) {
			boolean face = wallish( tiles[i] ) && !wallish( tiles[i + W] );
			if (face && tiles[i + W] != Terrain.LOCKED_DOOR && tiles[i + W] != Terrain.ENTRANCE) faces++;
			if (tiles[i] != Terrain.WALL_DECO) continue;
			deco++;
			assertTrue( face, "wall deco off a face at " + i % W + "," + i / W );
		}
		for (int i = tiles.length - W; i < tiles.length; i++) assertNotEquals( Terrain.WALL_DECO, tiles[i] );
		//the portal site stays plain wall
		assertEquals( Terrain.WALL, tiles[cell( 6, 0 )] );
		assertEquals( Terrain.WALL, tiles[cell( 7, 0 )] );
		assertTrue( deco * 100 >= faces * 20 && deco * 100 <= faces * 40, deco + " of " + faces + " faces" );
	}

	private static final int[][] LITTER = { { 6, 5 }, { 7, 5 }, { 5, 6 }, { 6, 6 }, { 5, 7 },
			{ 9, 8 }, { 7, 9 }, { 8, 9 }, { 9, 9 }, { 8, 10 }, { 5, 12 }, { 6, 12 } };
	private static final int[][] FERNS = { { 10, 21 }, { 11, 21 } };

	@Test
	void groveSymbolsMapToTerrain() {
		int[] tiles = SanctuaryLayout.lairTiles( 0 );
		for (int[] c : LITTER) assertEquals( Terrain.GRASS, tiles[cell( c[0], c[1] )], "litter " + c[0] + "," + c[1] );
		for (int[] c : FERNS) assertEquals( Terrain.HIGH_GRASS, tiles[cell( c[0], c[1] )], "fern " + c[0] + "," + c[1] );
		int beastRoomLitter = 0, ferns = 0;
		for (int i = 0; i < tiles.length; i++) {
			if (tiles[i] == Terrain.GRASS && SanctuaryLayout.inBeastRoom( 0, i )) beastRoomLitter++;
			if (tiles[i] == Terrain.HIGH_GRASS) ferns++;
		}
		assertEquals( LITTER.length, beastRoomLitter );
		assertEquals( FERNS.length, ferns );
		//other lairs keep their plain template
		for (int lair = 1; lair < SanctuaryRules.LAIRS; lair++) {
			for (int t : SanctuaryLayout.lairTiles( lair )) {
				assertNotEquals( Terrain.GRASS, t );
				assertNotEquals( Terrain.HIGH_GRASS, t );
				assertNotEquals( Terrain.WALL_DECO, t );
			}
		}
	}

	@Test
	void decorStaysOffFightCells() {
		int[] tiles = SanctuaryLayout.lairTiles( 0 );
		int door = SanctuaryLayout.lockedDoorCell( 0 );
		for (int i = 0; i < door; i++) assertNotEquals( Terrain.HIGH_GRASS, tiles[i], "fern in the beast room" );
		Set<Integer> fight = new HashSet<>();
		fight.add( SanctuaryLayout.beastCell( 0 ) );
		for (int c : SanctuaryLayout.descendantCells( 0 )) fight.add( c );
		fight.add( SanctuaryLayout.barbarianCell( 0 ) );
		fight.add( SanctuaryLayout.sacredItemCell( 0 ) );
		fight.add( SanctuaryLayout.lairEntranceCell( 0 ) - W );
		for (int t = 1; t <= 6; t++) {
			fight.add( cell( 4 + t, 16 + t ) );
			fight.add( cell( 10 - t, 16 + t ) );
		}
		//the corner beetles' lines to the originals
		fight.add( cell( 3, 17 ) );
		fight.add( cell( 2, 18 ) );
		fight.add( cell( 11, 17 ) );
		fight.add( cell( 12, 18 ) );
		for (int c : fight) {
			int t = tiles[c];
			assertTrue( t == Terrain.EMPTY || t == Terrain.WALL || t == Terrain.ENTRANCE,
					"decor on fight cell " + c % W + "," + c / W );
		}
	}

	@Test
	void fernsHideNoBeetle() {
		int[] tiles = SanctuaryLayout.lairTiles( 0 );
		boolean[] blocking = new boolean[tiles.length];
		for (int i = 0; i < tiles.length; i++) {
			int t = tiles[i];
			blocking[i] = wallish( t ) || t == Terrain.LOCKED_DOOR || t == Terrain.ENTRANCE || t == Terrain.STATUE
					|| t == Terrain.HIGH_GRASS;
		}
		for (int[] from : new int[][]{ { 7, 21 }, { 7, 19 }, { 7, 15 } }) {
			boolean[] fov = new boolean[tiles.length];
			ShadowCaster.castShadow( from[0], from[1], W, fov, blocking, 8 );
			for (int beetle : SanctuaryLayout.descendantCells( 0 )) {
				assertTrue( fov[beetle], "beetle " + beetle % W + "," + beetle / W + " hidden from " + from[0] + "," + from[1] );
			}
		}
	}

	// ---- two pillar kinds: giant stumps (NW, SE) and rotten clusters (NE, SW) ----

	private static final int[][] GIANTS = { { 3, 3 }, { 10, 10 } };
	private static final int[][] CLUSTERS = { { 10, 3 }, { 3, 10 } };

	@Test
	void theNorthWestAndSouthEastPillarsAreGiants() {
		for (int[] g : GIANTS) {
			int topLeft = cell( g[0], g[1] );
			for (int dy = 0; dy <= 1; dy++) {
				for (int dx = 0; dx <= 1; dx++) {
					int c = cell( g[0] + dx, g[1] + dy );
					assertEquals( topLeft, SanctuaryLayout.giantTopLeft( 0, c ), "giant cell " + c % W + "," + c / W );
					assertArrayEquals( new int[]{ topLeft, topLeft + 1, topLeft + W, topLeft + W + 1 },
							SanctuaryLayout.giantCells( 0, c ) );
				}
			}
		}
	}

	@Test
	void clusterAndFloorCellsAreNoGiant() {
		for (int[] k : CLUSTERS) {
			for (int dy = 0; dy <= 1; dy++) {
				for (int dx = 0; dx <= 1; dx++) {
					int c = cell( k[0] + dx, k[1] + dy );
					assertEquals( -1, SanctuaryLayout.giantTopLeft( 0, c ) );
					assertEquals( 0, SanctuaryLayout.giantCells( 0, c ).length );
				}
			}
		}
		assertEquals( -1, SanctuaryLayout.giantTopLeft( 0, SanctuaryLayout.beastCell( 0 ) ) );
		assertEquals( -1, SanctuaryLayout.giantTopLeft( 0, cell( 2, 3 ) ) );
		assertEquals( -1, SanctuaryLayout.giantTopLeft( 0, -1 ) );
		assertEquals( -1, SanctuaryLayout.giantTopLeft( 0, 100000 ) );
		//the other lairs have no giants, even on the cells of lair 0's giants
		for (int lair = 1; lair < SanctuaryRules.LAIRS; lair++) {
			for (int c = 0; c < SanctuaryLayout.lairTiles( lair ).length; c++) {
				assertEquals( -1, SanctuaryLayout.giantTopLeft( lair, c ) );
			}
		}
		assertEquals( -1, SanctuaryLayout.giantTopLeft( -1, cell( 3, 3 ) ) );
	}

	@Test
	void theGiantsListHoldsBothTopLeftCells() {
		assertArrayEquals( new int[]{ cell( 3, 3 ), cell( 10, 10 ) }, SanctuaryLayout.giantTopLefts( 0 ) );
		for (int lair = 1; lair < SanctuaryRules.LAIRS; lair++) assertEquals( 0, SanctuaryLayout.giantTopLefts( lair ).length );
	}

	@Test
	void giantsStartWhole() {
		int[] tiles = SanctuaryLayout.lairTiles( 0 );
		for (int[] g : GIANTS) {
			for (int c : SanctuaryLayout.giantCells( 0, cell( g[0], g[1] ) )) assertEquals( Terrain.STATUE, tiles[c] );
		}
	}

	@Test
	void mostClusterStumpsStartCracked() {
		int[] tiles = SanctuaryLayout.lairTiles( 0 );
		java.util.List<String> patterns = new java.util.ArrayList<>();
		for (int[] k : CLUSTERS) {
			int cracked = 0, whole = 0;
			StringBuilder pattern = new StringBuilder();
			for (int dy = 0; dy <= 1; dy++) {
				for (int dx = 0; dx <= 1; dx++) {
					int t = tiles[cell( k[0] + dx, k[1] + dy )];
					if (t == Terrain.STATUE_SP) cracked++;
					else if (t == Terrain.STATUE) whole++;
					pattern.append( t == Terrain.STATUE_SP ? 'c' : 'o' );
				}
			}
			assertEquals( 4, cracked + whole, "cluster at " + k[0] + "," + k[1] );
			assertTrue( cracked >= 2 && cracked <= 3, cracked + " cracked in the cluster at " + k[0] + "," + k[1] );
			patterns.add( pattern.toString() );
		}
		//asymmetric: the two clusters do not share one pattern
		assertNotEquals( patterns.get( 0 ), patterns.get( 1 ) );
		//no cracked stump anywhere but the clusters
		int cracked = 0;
		for (int t : tiles) if (t == Terrain.STATUE_SP) cracked++;
		int inClusters = 0;
		for (int[] k : CLUSTERS) {
			for (int dy = 0; dy <= 1; dy++) for (int dx = 0; dx <= 1; dx++) {
				if (tiles[cell( k[0] + dx, k[1] + dy )] == Terrain.STATUE_SP) inClusters++;
			}
		}
		assertEquals( inClusters, cracked );
	}

	@Test
	void noLeafLitterUnderAnyStumpPicture() {
		int[] tiles = SanctuaryLayout.lairTiles( 0 );
		boolean[] covered = GroveStumps.pictureCells( 0 );
		assertEquals( tiles.length, covered.length );
		for (int c = 0; c < tiles.length; c++) {
			if (covered[c]) assertNotEquals( Terrain.GRASS, tiles[c], "litter under a stump picture at " + c % W + "," + c / W );
		}
		//the covered set holds what the pictures draw: stumps, the cell above a small stump, two rows above a giant,
		//and a giant's whole 4x3 spill window
		assertTrue( covered[cell( 10, 3 )] && covered[cell( 10, 2 )] && covered[cell( 4, 9 )] );
		assertTrue( covered[cell( 3, 1 )] && covered[cell( 4, 2 )] && covered[cell( 10, 8 )] && covered[cell( 11, 9 )] );
		assertTrue( covered[cell( 2, 3 )] && covered[cell( 5, 5 )] && covered[cell( 9, 12 )] && covered[cell( 12, 10 )] );
		assertFalse( covered[cell( 9, 9 )] || covered[cell( 6, 5 )] || covered[cell( 8, 10 )] );
	}

	@Test
	void onlyPillarsBecomeEmptyDeco() {
		for (int t : SanctuaryLayout.lairTiles( 0 )) assertNotEquals( Terrain.EMPTY_DECO, t );
	}

	@Test
	void theDoorColumnIsWalledOff() {
		int[] tiles = SanctuaryLayout.lairTiles( 0 );
		int door = SanctuaryLayout.lockedDoorCell( 0 );
		assertEquals( Terrain.WALL, tiles[door - 2 * W] );
		assertEquals( Terrain.EMPTY, tiles[door - W] );
	}

	@Test
	void beetleRoomCornersAreCut() {
		int[] tiles = SanctuaryLayout.lairTiles( 0 );
		int[][] corners = { { 1, 1 }, { 13, 1 }, { 1, 13 }, { 13, 13 }, { 1, 15 }, { 13, 15 }, { 1, 21 }, { 13, 21 } };
		for (int[] c : corners) {
			assertEquals( Terrain.WALL, tiles[cell( c[0], c[1] )], "corner " + c[0] + "," + c[1] );
		}
	}

	@Test
	void aHeroBetweenTheBeetlesIsLinedUpWithBoth() {
		int[] beetles = SanctuaryLayout.descendantCells( 0 );
		int hero = cell( 7, 19 );
		assertEquals( 4, beetles.length );
		for (int i = 0; i < 2; i++) {
			assertEquals( 3, Math.abs( beetles[i] % W - hero % W ) );
			assertTrue( RamBeetleRules.linedUp( beetles[i], hero, W ) );
		}
	}

	@Test
	void theCornerBeetlesSitThreeTilesDiagonalFromAnOriginalOverOpenGround() {
		int[] beetles = SanctuaryLayout.descendantCells( 0 );
		int[] tiles = SanctuaryLayout.lairTiles( 0 );
		for (int i = 2; i < 4; i++) {
			int bx = beetles[i] % W, by = beetles[i] / W;
			boolean found = false;
			for (int j = 0; j < 2; j++) {
				int ox = beetles[j] % W, oy = beetles[j] / W;
				if (Math.abs( bx - ox ) != 3 || Math.abs( by - oy ) != 3) continue;
				found = true;
				for (int step = 1; step < 3; step++) {
					int x = ox + step * Integer.signum( bx - ox ), y = oy + step * Integer.signum( by - oy );
					assertEquals( Terrain.EMPTY, tiles[cell( x, y )] );
				}
			}
			assertTrue( found, "corner beetle " + i + " is 3 diagonal from an original" );
		}
	}

	@Test
	void noBeetleStartsLinedUpWithTheArrivalRespawnOrScrollCellsOrOnTheDodgePaths() {
		int[] beetles = SanctuaryLayout.descendantCells( 0 );
		int[] watched = { cell( 7, 22 ), cell( 7, 21 ), cell( 7, 19 ), cell( 5, 21 ) };
		//only the two corner beetles are new; the originals keep their old lines (and meet at the scroll cell)
		for (int i = 2; i < 4; i++) {
			for (int w : watched) {
				assertFalse( RamBeetleRules.linedUp( beetles[i], w, W ), "beetle " + beetles[i] + " lines up with " + w );
			}
		}
		for (int beetle : beetles) {
			for (int t = 1; t <= 6; t++) {
				assertNotEquals( beetle, cell( 4 + t, 16 + t ) );
				assertNotEquals( beetle, cell( 10 - t, 16 + t ) );
			}
		}
	}

	@Test
	void aDodgedBeetleChargeEndsInTheOuterWall() {
		int[] tiles = SanctuaryLayout.lairTiles( 0 );
		int start = cell( 4, 16 );
		int[] cells = ChargeLineRules.path( start, cell( 7, 19 ), W, h( 0 ), RamBeetleRules.MAX_CHARGE );
		int[] kinds = new int[cells.length];
		for (int i = 0; i < cells.length; i++) {
			kinds[i] = tiles[cells[i]] == Terrain.EMPTY ? MomentumRules.OPEN : MomentumRules.WALL;
		}
		MomentumRules.ChargePlan plan = MomentumRules.planCharge( kinds, RamBeetleRules.MAX_CHARGE );
		assertEquals( MomentumRules.Outcome.WALL, plan.outcome );
		assertEquals( 5, plan.moved );
		assertEquals( cell( 10, 22 ), cells[plan.moved + 1] );
	}

	@Test
	void quarryRespawnCellIsOpenGround() {
		assertEquals( Terrain.EMPTY, SanctuaryLayout.lairTiles( 0 )[SanctuaryLayout.lairEntranceCell( 0 ) - W] );
		assertEquals( cell( 7, 21 ), SanctuaryLayout.lairEntranceCell( 0 ) - W );
		assertEquals( cell( 7, 22 ), SanctuaryLayout.lairEntranceCell( 0 ) );
	}

	@Test
	void theBeastRoomIsEverythingNorthOfTheDoor() {
		assertTrue( SanctuaryLayout.inBeastRoom( 0, SanctuaryLayout.beastCell( 0 ) ) );
		assertTrue( SanctuaryLayout.inBeastRoom( 0, cell( 7, 13 ) ) );
		assertFalse( SanctuaryLayout.inBeastRoom( 0, cell( 7, 15 ) ) );
		assertFalse( SanctuaryLayout.inBeastRoom( 0, SanctuaryLayout.lairEntranceCell( 0 ) ) );
		assertFalse( SanctuaryLayout.inBeastRoom( 1, SanctuaryLayout.beastCell( 1 ) ) );
	}

	@Test
	void theBarbarianAndTheSacredScrollLieSouthOfTheLockedDoorOnFreeGround() {
		int barbarian = SanctuaryLayout.barbarianCell( 0 );
		int scroll = SanctuaryLayout.sacredItemCell( 0 );
		int[] tiles = SanctuaryLayout.lairTiles( 0 );

		assertEquals( cell( 5, 21 ), barbarian );
		assertEquals( cell( 7, 19 ), scroll );
		assertEquals( Terrain.EMPTY, tiles[barbarian] );
		assertEquals( Terrain.EMPTY, tiles[scroll] );
		assertNotEquals( barbarian, scroll );
		for (int c : new int[]{ barbarian, scroll }) {
			assertTrue( c / W > SanctuaryLayout.lockedDoorCell( 0 ) / W );
			assertNotEquals( SanctuaryLayout.lairEntranceCell( 0 ), c );
			assertNotEquals( SanctuaryLayout.lairEntranceCell( 0 ) - W, c );
			assertNotEquals( SanctuaryLayout.beastCell( 0 ), c );
			for (int d : SanctuaryLayout.descendantCells( 0 )) assertNotEquals( d, c );
		}
		assertTrue( lairReachable( 0, false ).contains( barbarian ) );
		assertTrue( lairReachable( 0, false ).contains( scroll ) );
	}

	@Test
	void otherLairsHaveNoBarbarianAndNoSacredItem() {
		for (int lair = 1; lair < SanctuaryRules.LAIRS; lair++) {
			assertEquals( -1, SanctuaryLayout.barbarianCell( lair ) );
			assertEquals( -1, SanctuaryLayout.sacredItemCell( lair ) );
		}
	}

	@Test
	void theQuarryKeepsItsEntranceBeastAndDoor() {
		assertEquals( cell( 7, 22 ), SanctuaryLayout.lairEntranceCell( 0 ) );
		assertEquals( cell( 7, 7 ), SanctuaryLayout.beastCell( 0 ) );
		assertEquals( cell( 7, 14 ), SanctuaryLayout.lockedDoorCell( 0 ) );
	}
}
