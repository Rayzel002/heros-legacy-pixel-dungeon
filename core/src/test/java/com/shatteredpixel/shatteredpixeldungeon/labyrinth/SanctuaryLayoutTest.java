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
import static org.junit.jupiter.api.Assertions.fail;

import com.shatteredpixel.shatteredpixeldungeon.levels.Terrain;
import com.shatteredpixel.shatteredpixeldungeon.mechanics.ShadowCaster;

import org.junit.jupiter.api.Test;

import java.util.ArrayDeque;
import java.util.HashSet;
import java.util.Set;

class SanctuaryLayoutTest {

	private static boolean walkable( int tile ) {
		return tile == Terrain.EMPTY || tile == Terrain.EMPTY_SP || tile == Terrain.GRASS || tile == Terrain.EXIT || tile == Terrain.ENTRANCE
				|| tile == Terrain.DOOR || tile == Terrain.WATER || tile == Terrain.WELL || tile == Terrain.EMPTY_WELL
				|| tile == Terrain.PEDESTAL;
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
	void onlyTheQuarryAndTheMotherLairGrow() {
		assertEquals( 15, SanctuaryLayout.lairWidth( 0 ) );
		assertEquals( 24, SanctuaryLayout.lairHeight( 0 ) );
		assertEquals( 15, SanctuaryLayout.lairWidth( 1 ) );
		assertEquals( 37, SanctuaryLayout.lairHeight( 1 ) );
		for (int lair = 2; lair < SanctuaryRules.LAIRS; lair++) {
			assertEquals( 15, SanctuaryLayout.lairWidth( lair ) );
			//the Sacred Deer's lair (4) is a crystal relay hall of 19 rows
			assertEquals( lair == 4 ? 20 : 16, SanctuaryLayout.lairHeight( lair ) );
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
			//the deer's lair holds the beast and his two fawns
			assertEquals( lair == 1 ? 7 : lair == 0 ? 5 : lair == 4 ? 3 : 4, cells.size() );
			Set<Integer> reachable = lairReachable( lair, true );
			for (int cell : cells) {
				//the Drowned Mother and her brood start in the water
				assertEquals( lair == 1 ? Terrain.WATER : Terrain.EMPTY, SanctuaryLayout.lairTiles( lair )[cell] );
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
		//lair 4 (the Sacred Deer) has its own crystal hall now: lairs 3 and 5 keep the template
		for (int lair : new int[]{ 3, 5 }) {
			assertArrayEquals( SanctuaryLayout.lairTiles( 2 ), SanctuaryLayout.lairTiles( lair ) );
			assertEquals( SanctuaryLayout.beastCell( 2 ), SanctuaryLayout.beastCell( lair ) );
		}
		for (int lair : new int[]{ 2, 3, 5 }) {
			for (int t : SanctuaryLayout.lairTiles( lair )) {
				assertNotEquals( Terrain.DOOR, t );
				assertNotEquals( Terrain.LOCKED_DOOR, t );
			}
			assertEquals( -1, SanctuaryLayout.lockedDoorCell( lair ) );
		}
		assertTrue( SanctuaryLayout.lockedDoorCell( 4 ) >= 0, "the deer's hall has a locked door" );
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
				//only the deer's lair has grass (his sacred grazing, DeerLayoutTest)
				if (lair != DeerRules.LAIR) assertNotEquals( Terrain.GRASS, t );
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
		assertFalse( SanctuaryLayout.inBeastRoom( 2, SanctuaryLayout.beastCell( 2 ) ) );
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
		assertEquals( -1, SanctuaryLayout.barbarianCell( 1 ) );
		assertEquals( SanctuaryLayout.altarCell( 1 ), SanctuaryLayout.sacredItemCell( 1 ) );
		for (int lair = 2; lair < SanctuaryRules.LAIRS; lair++) {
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

	// ---- the Drowned Mother's lair (lair 1): a brood nave, a locked door, a pool with an altar room ----

	//Dry ground plus the hidden causeway, by the eight-way steps the hero walks.
	private static Set<Integer> dryReachable( int[] tiles, int from ) {
		return walkOver( tiles, causewaySet(), from );
	}

	@Test
	void motherLairIsBroodNaveAndAltarRoomJoinedByOneLockedDoor() {
		int[] tiles = SanctuaryLayout.lairTiles( 1 );
		int locked = 0;
		for (int t : tiles) {
			assertNotEquals( Terrain.DOOR, t );
			if (t == Terrain.LOCKED_DOOR) locked++;
		}
		assertEquals( 1, locked );
		assertEquals( cell( 7, 14 ), SanctuaryLayout.lockedDoorCell( 1 ) );
		Set<Integer> closed = lairReachable( 1, false );
		Set<Integer> open = lairReachable( 1, true );
		assertFalse( closed.contains( SanctuaryLayout.beastCell( 1 ) ) );
		assertFalse( closed.contains( SanctuaryLayout.altarCell( 1 ) ) );
		for (int cell : SanctuaryLayout.descendantCells( 1 )) assertTrue( closed.contains( cell ) );
		assertTrue( open.contains( SanctuaryLayout.beastCell( 1 ) ) );
		assertFalse( open.contains( SanctuaryLayout.chestCell( 1 ) ), "the niche stays sealed even with the door open" );
		assertTrue( SanctuaryLayout.inBeastRoom( 1, SanctuaryLayout.beastCell( 1 ) ) );
		assertFalse( SanctuaryLayout.inBeastRoom( 1, SanctuaryLayout.purityCell( 1 ) ) );
	}

	@Test
	void motherAndBroodStartInWater() {
		int[] tiles = SanctuaryLayout.lairTiles( 1 );
		assertEquals( Terrain.WATER, tiles[SanctuaryLayout.beastCell( 1 )] );
		assertEquals( 6, SanctuaryLayout.descendantCells( 1 ).length );
		for (int c : SanctuaryLayout.descendantCells( 1 )) {
			assertEquals( Terrain.WATER, tiles[c] );
		}
	}

	//Eight-way steps over dry ground and the given causeway cells (the way the hero walks), from a start cell.
	private static Set<Integer> walkOver( int[] tiles, Set<Integer> causeway, int from ) {
		Set<Integer> seen = new HashSet<>();
		ArrayDeque<Integer> queue = new ArrayDeque<>();
		queue.add( from );
		seen.add( from );
		while (!queue.isEmpty()) {
			int c = queue.poll();
			for (int dy = -1; dy <= 1; dy++) {
				for (int dx = -1; dx <= 1; dx++) {
					int x = c % W + dx, y = c / W + dy;
					if (x < 0 || x >= W || y < 0 || y >= tiles.length / W) continue;
					int next = y * W + x;
					boolean dry = tiles[next] != Terrain.WATER && walkable( tiles[next] );
					if (seen.contains( next ) || !( dry || causeway.contains( next ) )) continue;
					seen.add( next );
					queue.add( next );
				}
			}
		}
		return seen;
	}

	//The way across: the causeway and the islands between its stretches.
	//One fixed rolled causeway, so the tests that only need a way across are repeatable.
	private static final Causeway ROLLED = Causeway.roll( new java.util.Random( 7L ), new boolean[0] );

	private static Set<Integer> causewaySet() {
		Set<Integer> set = new HashSet<>();
		for (int c : ROLLED.cells() ) set.add( c );
		for (int c : SanctuaryLayout.islandCells( 1 ) ) set.add( c );
		return set;
	}

	@Test
	void purityLiesNorthOfTheChannelSouthOfTheDoor() {
		int purity = SanctuaryLayout.purityCell( 1 );
		assertEquals( cell( 6, 15 ), purity );
		assertEquals( Terrain.EMPTY, SanctuaryLayout.lairTiles( 1 )[purity] );
		assertTrue( purity / W > SanctuaryLayout.lockedDoorCell( 1 ) / W );
		assertEquals( -1, SanctuaryLayout.purityCell( 0 ) );
		assertEquals( -1, SanctuaryLayout.purityCell( 2 ) );
	}

	@Test
	void altarIsReachableStone() {
		int altar = SanctuaryLayout.altarCell( 1 );
		assertEquals( cell( 7, 3 ), altar );
		assertEquals( Terrain.PEDESTAL, SanctuaryLayout.lairTiles( 1 )[altar] );
		assertTrue( dryReachable( SanctuaryLayout.lairTiles( 1 ), altar ).contains( cell( 7, 4 ) ) );
		//the altar room is reached by land once the door is open: no swimming needed
		int[] open = SanctuaryLayout.lairTiles( 1 ).clone();
		open[SanctuaryLayout.lockedDoorCell( 1 )] = Terrain.DOOR;
		assertTrue( dryReachable( open, SanctuaryLayout.lairEntranceCell( 1 ) ).contains( altar ) );
		assertEquals( -1, SanctuaryLayout.altarCell( 0 ) );
	}

	@Test
	void motherRespawnCellIsDryGround() {
		assertEquals( Terrain.EMPTY, SanctuaryLayout.lairTiles( 1 )[SanctuaryLayout.lairEntranceCell( 1 ) - W] );
		assertEquals( cell( 7, 35 ), SanctuaryLayout.lairEntranceCell( 1 ) );
	}

	@Test
	void theNicheOpensOnlyThroughTheSealedCell() {
		int sealed = SanctuaryLayout.sealedCell( 1 );
		assertEquals( cell( 7, 2 ), sealed );
		int[] tiles = SanctuaryLayout.lairTiles( 1 ).clone();
		assertEquals( Terrain.WALL, tiles[sealed] );
		tiles[SanctuaryLayout.lockedDoorCell( 1 )] = Terrain.DOOR;
		int entrance = SanctuaryLayout.lairEntranceCell( 1 );
		assertFalse( dryReachable( tiles, entrance ).contains( SanctuaryLayout.chestCell( 1 ) ) );
		tiles[sealed] = Terrain.DOOR;
		assertTrue( dryReachable( tiles, entrance ).contains( SanctuaryLayout.chestCell( 1 ) ) );
	}

	@Test
	void chestLiesInTheNicheBehindTheAltar() {
		int chest = SanctuaryLayout.chestCell( 1 );
		assertEquals( cell( 7, 1 ), chest );
		int[] tiles = SanctuaryLayout.lairTiles( 1 );
		assertEquals( Terrain.EMPTY, tiles[chest] );
		assertEquals( Terrain.EMPTY, tiles[chest - 1] );
		assertEquals( Terrain.EMPTY, tiles[chest + 1] );
		assertTrue( chest / W < SanctuaryLayout.altarCell( 1 ) / W );
		assertTrue( SanctuaryLayout.inBeastRoom( 1, chest ) );
	}

	@Test
	void everyLightSpotIsBeastRoomStoneOnThePondRim() {
		int[] tiles = SanctuaryLayout.lairTiles( 1 );
		int[] spots = SanctuaryLayout.lightSpots( 1 );
		assertEquals( 3, spots.length, "N, E and W" );
		Set<Integer> seen = new HashSet<>();
		for (int i = 0; i < spots.length; i++) {
			assertTrue( seen.add( spots[i] ), "spot " + i + " repeats" );
			assertEquals( Terrain.EMPTY, tiles[spots[i]], "spot " + i + " is not bare stone" );
			assertTrue( SanctuaryLayout.inBeastRoom( 1, spots[i] ) );
			boolean rim = false;
			for (int step : new int[]{ 1, -1, W, -W }) rim |= tiles[spots[i] + step] == Terrain.WATER;
			assertTrue( rim, "spot " + i + " does not touch the pond" );
		}
	}

	@Test
	void consecutiveSpotsAreFarApart() {
		int[] spots = SanctuaryLayout.lightSpots( 1 );
		for (int i = 0; i < spots.length; i++) {
			int next = spots[( i + 1 ) % spots.length];
			int far = Math.max( Math.abs( spots[i] % W - next % W ), Math.abs( spots[i] / W - next / W ) );
			assertTrue( far >= 3, "spots " + i + " and " + ( ( i + 1 ) % spots.length ) + " are " + far + " apart" );
		}
	}

	@Test
	void pondIsFiveByFiveInsideTheDrawnRound() {
		int[] tiles = SanctuaryLayout.lairTiles( 1 );
		int water = 0;
		for (int c = 0; c < SanctuaryLayout.lockedDoorCell( 1 ); c++) {
			int dx = c % W - 7, dy = c / W - 8;
			boolean disc = Math.abs( dx ) <= 2 && Math.abs( dy ) <= 2 && Math.abs( dx ) + Math.abs( dy ) < 4;
			assertEquals( disc, tiles[c] == Terrain.WATER, "cell " + c % W + "," + c / W );
			if (tiles[c] == Terrain.WATER) water++;
		}
		assertEquals( 21, water );
		assertEquals( cell( 7, 8 ), SanctuaryLayout.beastCell( 1 ) );
		assertEquals( cell( 6, 5 ), cell( 6, 5 ) );
		for (int y = 5; y <= 11; y++) {
			if (!SanctuaryLayout.isRoomProp( 1, cell( 1, y ) )) assertEquals( Terrain.EMPTY, tiles[cell( 1, y )], "stone round the pond" );
		}
	}

	@Test
	void lightSpotsAreNorthEastWest() {
		int[] spots = SanctuaryLayout.lightSpots( 1 );
		assertEquals( cell( 7, 5 ), spots[0] );
		assertEquals( cell( 10, 8 ), spots[1] );
		assertEquals( cell( 4, 8 ), spots[2] );
	}

	@Test
	void arenaIsRowsThreeToThirteen() {
		assertEquals( 3, SanctuaryLayout.arenaFirstRow( 1 ) );
		int[] tiles = SanctuaryLayout.lairTiles( 1 );
		int open = 0;
		for (int c = 0; c < tiles.length; c++) {
			if (c == SanctuaryLayout.lockedDoorCell( 1 )) continue;
			boolean wall = tiles[c] == Terrain.WALL || tiles[c] == Terrain.LOCKED_DOOR;
			if (SanctuaryLayout.inArena( 1, c )) {
				assertTrue( c / W >= 3 && c / W <= 13, "arena cell outside rows 3-13" );
				if (!wall) open++;
			} else if (!wall && c / W >= 3 && c / W <= 13) {
				fail( "open cell " + c % W + "," + c / W + " is not arena" );
			}
		}
		assertEquals( 129, open );
		assertFalse( SanctuaryLayout.inArena( 1, -1 ) );
		for (int lair : new int[]{ 0, 2, 3, 4, 5 }) {
			assertEquals( -1, SanctuaryLayout.arenaFirstRow( lair ) );
			assertFalse( SanctuaryLayout.inArena( lair, SanctuaryLayout.beastCell( lair ) ) );
		}
	}

	@Test
	void restampFixesAnOldSaveToTheCurrentBasin() {
		int[] layout = SanctuaryLayout.lairTiles( 1 );
		assertEquals( 0, SanctuaryLayout.restampCells( 1, layout ).length, "the current map needs nothing" );
		//the v3 pool: water x3-11, y5-11, and a puddle on stone that is still stone, one on a cell that is now pond
		int[] old = layout.clone();
		for (int y = 5; y <= 11; y++) for (int x = 3; x <= 11; x++) old[y * W + x] = Terrain.WATER;
		old[cell( 6, 4 )] = Terrain.TRAP;
		int[] cells = SanctuaryLayout.restampCells( 1, old );
		Set<Integer> found = new HashSet<>();
		for (int c : cells) assertTrue( found.add( c ), "a cell is listed twice" );
		assertEquals( 9 * 7 - 21, found.size(), "the old pool minus the pond" );
		for (int c : cells) {
			assertTrue( SanctuaryLayout.inArena( 1, c ) );
			assertEquals( Terrain.EMPTY, layout[c], "only drained cells come back as stone" );
		}
		assertFalse( found.contains( cell( 6, 4 ) ), "a puddle on cells that are still stone stays" );
		int[] trapOnPond = layout.clone();
		trapOnPond[cell( 6, 8 )] = Terrain.TRAP;
		assertEquals( 1, SanctuaryLayout.restampCells( 1, trapOnPond ).length );
		int[] other = old.clone();
		other[cell( 3, 17 )] = Terrain.EMPTY;
		assertTrue( contains( SanctuaryLayout.restampCells( 1, other ), cell( 3, 17 ) ), "the nave is restamped too" );
		assertEquals( 0, SanctuaryLayout.restampCells( 0, old ).length );
	}

	@Test
	void restampFixesTheFiveByThreeBasinOfAnEarlierBuild() {
		int[] layout = SanctuaryLayout.lairTiles( 1 );
		int[] old = layout.clone();
		for (int y = 5; y <= 11; y++) for (int x = 1; x <= 13; x++) if (old[y * W + x] == Terrain.WATER) old[y * W + x] = Terrain.EMPTY;
		for (int y = 7; y <= 9; y++) for (int x = 5; x <= 9; x++) old[y * W + x] = Terrain.WATER;
		int[] cells = SanctuaryLayout.restampCells( 1, old );
		assertEquals( 21 - 15, cells.length, "the rim of the pond comes back as water" );
		for (int c : cells) assertEquals( Terrain.WATER, layout[c] );
		int[] fixed = old.clone();
		for (int c : cells) fixed[c] = layout[c];
		assertEquals( 0, SanctuaryLayout.restampCells( 1, fixed ).length, "restamping twice changes nothing" );
	}

	@Test
	void restampFixesOldNave() {
		int[] layout = SanctuaryLayout.lairTiles( 1 );
		//an older nave: the islands are water, and there is a dry stone column 7 in rows 16-20
		int[] old = layout.clone();
		for (int c : SanctuaryLayout.islandCells( 1 )) old[c] = Terrain.WATER;
		for (int y = 16; y <= 20; y++) old[cell( 7, y )] = Terrain.EMPTY;
		Set<Integer> found = new HashSet<>();
		for (int c : SanctuaryLayout.restampCells( 1, old )) found.add( c );
		for (int c : SanctuaryLayout.islandCells( 1 )) assertTrue( found.contains( c ), "an island comes back as stone" );
		for (int y = 16; y <= 20; y++) {
			if (layout[cell( 7, y )] == Terrain.WATER) assertTrue( found.contains( cell( 7, y ) ), "old stone at y" + y );
		}
		//once restamped, a second pass finds nothing
		int[] fixed = old.clone();
		for (int c : found) fixed[c] = layout[c];
		assertEquals( 0, SanctuaryLayout.restampCells( 1, fixed ).length, "restamping is idempotent" );
		//a puddle or a trap beside the nave is left alone
		int[] trap = layout.clone();
		trap[cell( 3, 17 )] = Terrain.TRAP;
		assertEquals( 1, SanctuaryLayout.restampCells( 1, trap ).length );
	}

	@Test
	void anIslandShowsTheStretchBeyondIt() {
		assertEquals( 1, SanctuaryLayout.stretchBeyond( 1, cell( 9, 27 ) ) );
		assertEquals( 1, SanctuaryLayout.stretchBeyond( 1, cell( 8, 27 ) ) );
		assertEquals( 2, SanctuaryLayout.stretchBeyond( 1, cell( 5, 21 ) ) );
		assertEquals( 2, SanctuaryLayout.stretchBeyond( 1, cell( 6, 21 ) ) );
		assertEquals( -1, SanctuaryLayout.stretchBeyond( 1, cell( 7, 32 ) ), "open water is no island" );
		assertEquals( -1, SanctuaryLayout.stretchBeyond( 0, cell( 9, 27 ) ) );
	}

	@Test
	void islandsAreStoneAndNoBroodStandsOnThem() {
		int[] tiles = SanctuaryLayout.lairTiles( 1 );
		for (int c : SanctuaryLayout.islandCells( 1 )) {
			assertEquals( Terrain.EMPTY_SP, tiles[c] );
		}
		for (int c : SanctuaryLayout.descendantCells( 1 )) assertFalse( SanctuaryLayout.isIsland( 1, c ) );
		assertTrue( SanctuaryLayout.inNave( 1, SanctuaryLayout.priestCell( 1 ) ) );
		assertTrue( SanctuaryLayout.inNave( 1, SanctuaryLayout.purityCell( 1 ) ) );
		assertFalse( SanctuaryLayout.inNave( 1, SanctuaryLayout.lockedDoorCell( 1 ) ) );
	}

	private static boolean contains( int[] cells, int value ) {
		for (int c : cells) if (c == value) return true;
		return false;
	}

	@Test
	void arenaViewIsRowsTwoToFourteen() {
		int[] view = SanctuaryLayout.arenaView( 1 );
		assertEquals( 13 * W, view.length );
		for (int c : view) assertTrue( c / W >= 2 && c / W <= 14, "view cell outside rows 2-14" );
		assertTrue( contains( view, SanctuaryLayout.sealedCell( 1 ) ), "the sealed wall is seen" );
		assertTrue( contains( view, SanctuaryLayout.lockedDoorCell( 1 ) ), "the locked door is seen" );
		assertFalse( contains( view, SanctuaryLayout.chestCell( 1 ) ), "the niche stays hidden" );
		assertFalse( contains( view, SanctuaryLayout.purityCell( 1 ) ), "the nave stays hidden" );
		for (int lair : new int[]{ 0, 2, 3, 4, 5 }) assertEquals( 0, SanctuaryLayout.arenaView( lair ).length );
	}

	@Test
	void arenaViewHoldsEveryArenaCell() {
		int[] view = SanctuaryLayout.arenaView( 1 );
		for (int c = 0; c < SanctuaryLayout.lairTiles( 1 ).length; c++) {
			if (SanctuaryLayout.inArena( 1, c )) assertTrue( contains( view, c ), "arena cell " + c + " not in the view" );
		}
	}


	@Test
	void theDoorCellIsArenaButNoPuddleOrLightSpot() {
		int door = SanctuaryLayout.lockedDoorCell( 1 );
		assertTrue( SanctuaryLayout.inArena( 1, door ), "standing in the open door still counts as in her room" );
		assertFalse( SanctuaryLayout.inArena( 2, door ) );
		assertFalse( SanctuaryLayout.inArena( 1, door + W ), "the nave below is no arena" );
		for (int cell : SanctuaryLayout.puddleCells( 1 )) assertNotEquals( door, cell );
		for (int cell : SanctuaryLayout.lightSpots( 1 )) assertNotEquals( door, cell );
	}
	@Test
	void theNicheIsNotArena() {
		assertFalse( SanctuaryLayout.inArena( 1, SanctuaryLayout.chestCell( 1 ) ) );
		assertFalse( SanctuaryLayout.inArena( 1, SanctuaryLayout.sealedCell( 1 ) ) );
		assertFalse( SanctuaryLayout.inArena( 1, SanctuaryLayout.purityCell( 1 ) ) );
		assertTrue( SanctuaryLayout.inArena( 1, SanctuaryLayout.altarCell( 1 ) ) );
		assertTrue( SanctuaryLayout.inBeastRoom( 1, SanctuaryLayout.chestCell( 1 ) ) );
	}

	@Test
	void noSpotIsTheAltarOrDoorApproach() {
		int approach = SanctuaryLayout.lockedDoorCell( 1 ) - W;
		for (int spot : SanctuaryLayout.lightSpots( 1 )) {
			assertNotEquals( SanctuaryLayout.altarCell( 1 ), spot );
			assertNotEquals( approach, spot );
		}
		assertEquals( Terrain.EMPTY, SanctuaryLayout.lairTiles( 1 )[approach] );
	}

	@Test
	void everyLightSpotIsReachableByLandOnceTheDoorIsOpen() {
		int[] tiles = SanctuaryLayout.lairTiles( 1 ).clone();
		tiles[SanctuaryLayout.lockedDoorCell( 1 )] = Terrain.DOOR;
		Set<Integer> dry = dryReachable( tiles, SanctuaryLayout.lairEntranceCell( 1 ) );
		for (int spot : SanctuaryLayout.lightSpots( 1 )) assertTrue( dry.contains( spot ) );
	}

	@Test
	void priestStandsOnNaveStoneBesideTheArrival() {
		int priest = SanctuaryLayout.priestCell( 1 );
		assertEquals( cell( 5, 34 ), priest );
		assertEquals( Terrain.EMPTY, SanctuaryLayout.lairTiles( 1 )[priest] );
		int arrival = SanctuaryLayout.lairEntranceCell( 1 ) - W;
		assertNotEquals( arrival, priest );
		assertTrue( Math.max( Math.abs( priest % W - arrival % W ), Math.abs( priest / W - arrival / W ) ) <= 2 );
		assertTrue( lairReachable( 1, false ).contains( priest ) );
		assertFalse( SanctuaryLayout.inBeastRoom( 1, priest ) );
		for (int cell : SanctuaryLayout.descendantCells( 1 )) assertNotEquals( cell, priest );
	}

	@Test
	void motherStartsInTheDeep() {
		int mother = SanctuaryLayout.beastCell( 1 );
		assertEquals( cell( 7, 8 ), mother );
		int[] tiles = SanctuaryLayout.lairTiles( 1 );
		for (int dy = -1; dy <= 1; dy++) {
			for (int dx = -1; dx <= 1; dx++) assertEquals( Terrain.WATER, tiles[mother + dy * W + dx] );
		}
	}

	@Test
	void otherLairsHaveNoLightNicheOrPriest() {
		for (int lair : new int[]{ 0, 2, 3, 4, 5 }) {
			assertEquals( 0, SanctuaryLayout.lightSpots( lair ).length );
			assertEquals( -1, SanctuaryLayout.sealedCell( lair ) );
			assertEquals( -1, SanctuaryLayout.chestCell( lair ) );
			assertEquals( -1, SanctuaryLayout.priestCell( lair ) );
		}
	}

	@Test
	void puddlesFallOnlyOnBeastRoomStoneBelowTheAltar() {
		int[] tiles = SanctuaryLayout.lairTiles( 1 );
		int[] cells = SanctuaryLayout.puddleCells( 1 );
		assertTrue( cells.length >= 40, "room for ten puddles to keep moving" );
		Set<Integer> spots = new HashSet<>();
		for (int spot : SanctuaryLayout.lightSpots( 1 )) spots.add( spot );
		int approach = SanctuaryLayout.lockedDoorCell( 1 ) - W;
		for (int cell : cells) {
			assertEquals( Terrain.EMPTY, tiles[cell] );
			assertTrue( SanctuaryLayout.inBeastRoom( 1, cell ) );
			assertTrue( cell / W > SanctuaryLayout.altarCell( 1 ) / W );
			assertFalse( spots.contains( cell ), "a puddle may never lie where the light will stand" );
			assertNotEquals( approach, cell );
		}
		for (int i = 1; i < cells.length; i++) assertTrue( cells[i] > cells[i - 1], "ascending" );
	}

	@Test
	void otherLairsHaveNoPuddleCells() {
		for (int lair : new int[]{ 0, 2, 3, 4, 5 }) assertEquals( 0, SanctuaryLayout.puddleCells( lair ).length );
	}

	@Test
	void everyWaterCellOfHerRoomIsHerRoomAndNoNaveWaterIs() {
		int[] tiles = SanctuaryLayout.lairTiles( 1 );
		for (int c = 0; c < tiles.length; c++) {
			if (tiles[c] != Terrain.WATER) continue;
			boolean nave = c / W >= 16;
			assertEquals( !nave, SanctuaryLayout.inBeastRoom( 1, c ), "water at " + c % W + "," + c / W );
		}
	}

	@Test
	void theNaveHasTwoRowsOfStoneAtTheArrivalSide() {
		int[] tiles = SanctuaryLayout.lairTiles( 1 );
		int arrival = SanctuaryLayout.lairEntranceCell( 1 ) - W;
		assertEquals( 34, arrival / W );
		for (int row : new int[]{ 33, 34 }) {
			for (int x = 1; x <= 13; x++) assertEquals( Terrain.EMPTY, tiles[row * W + x], "stone at " + x + "," + row );
		}
		for (int x = 1; x <= 13; x++) assertEquals( Terrain.WATER, tiles[32 * W + x], "water starts at row 32" );
		assertEquals( 34, SanctuaryLayout.priestCell( 1 ) / W );
	}

	@Test
	void theMothersPondCentreIsTheMiddleOfTheRoundBasinNotWhereverSheFell() {
		int width = SanctuaryLayout.lairWidth( 1 );
		assertEquals( 8 * width + 7, SanctuaryLayout.pondCentreCell( 1 ) );
		assertEquals( -1, SanctuaryLayout.pondCentreCell( 0 ), "no basin in the other lairs" );
	}
}
