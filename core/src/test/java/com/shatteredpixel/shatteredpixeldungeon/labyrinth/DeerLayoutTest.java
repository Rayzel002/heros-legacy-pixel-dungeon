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
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.shatteredpixel.shatteredpixeldungeon.levels.Terrain;

import org.junit.jupiter.api.Test;

import java.util.ArrayDeque;
import java.util.HashSet;
import java.util.Set;

//The Sacred Deer's lair (lair 4): the cavern with two sleeping fawns, as the plan's revision 7 map.
class DeerLayoutTest {

	private static final int LAIR = DeerRules.LAIR;
	private static final int W = SanctuaryLayout.lairWidth( LAIR );
	private static final int H = SanctuaryLayout.lairHeight( LAIR );

	private static int cell( int x, int y ) {
		return y * W + x;
	}

	private static int tile( int cell ) {
		return SanctuaryLayout.lairTiles( LAIR )[cell];
	}

	@Test
	void deerMapIs15x20() {
		assertEquals( 15, W );
		assertEquals( 20, H );
		assertEquals( W * H, SanctuaryLayout.lairTiles( LAIR ).length );
	}

	@Test
	void deerStandsAtTheCentreOnBareFloor() {
		assertEquals( cell( 7, 7 ), SanctuaryLayout.beastCell( LAIR ) );
		assertEquals( Terrain.EMPTY, tile( SanctuaryLayout.beastCell( LAIR ) ) );
		assertTrue( SanctuaryLayout.inBeastRoom( LAIR, SanctuaryLayout.beastCell( LAIR ) ) );
	}

	@Test
	void noMirrorSymbols() throws Exception {
		try {
			SanctuaryLayout.class.getMethod( "mirrorCells", int.class );
			org.junit.jupiter.api.Assertions.fail( "the map has no fixed mirrors any more" );
		} catch (NoSuchMethodException expected) {
			//the fixed mirrors of revision 6 are gone
		}
		for (int c : new int[]{ cell( 7, 5 ), cell( 9, 5 ), cell( 9, 7 ), cell( 9, 9 ), cell( 7, 9 ), cell( 5, 9 ), cell( 5, 7 ), cell( 5, 5 ) }) {
			assertEquals( Terrain.EMPTY, tile( c ), "plain floor round him" );
		}
	}

	@Test
	void twoFawnStartCellsAreValidBirthCells() {
		int[] starts = SanctuaryLayout.descendantCells( LAIR );
		GazeArena arena = MirrorPlanTest.arena();

		assertEquals( DeerRules.FAWN_START, starts.length );
		assertArrayEquals( new int[]{ cell( 4, 3 ), cell( 10, 3 ) }, starts );
		for (int c : starts) {
			assertTrue( MirrorPlan.validBirth( arena, new boolean[W * H], c ), "a fawn that dies on its start cell leaves a mirror" );
			assertEquals( Terrain.EMPTY, tile( c ) );
		}
	}

	@Test
	void doorLaneCells() {
		assertArrayEquals( new int[]{ cell( 7, 10 ), cell( 7, 11 ), cell( 7, 12 ), cell( 7, 13 ), cell( 7, 14 ) }, SanctuaryLayout.doorLane( LAIR ) );
		for (int other : new int[]{ 0, 1, 2, 3, 5 }) assertEquals( 0, SanctuaryLayout.doorLane( other ).length, "lair " + other );
	}

	@Test
	void descendantsOfLair4AreTwoCrystalFawns() {
		Class<?>[] kinds = LairLevel.descendantsOf( LAIR );

		assertEquals( 2, kinds.length );
		for (Class<?> kind : kinds) assertEquals( CrystalFawn.class, kind );
	}

	@Test
	void grassCellsStillNone() {
		assertEquals( 0, SanctuaryLayout.grassCells( LAIR ).length );
		assertEquals( 0, SanctuaryLayout.crystalCells( LAIR ).length );
		for (int t : SanctuaryLayout.lairTiles( LAIR )) assertTrue( t != Terrain.GRASS, "the grove grows in play, never on the map" );
	}

	@Test
	void altarIsTopRightCornerFloorOffLane() {
		int altar = SanctuaryLayout.flameCell( LAIR );

		assertEquals( cell( 12, 2 ), altar );
		assertEquals( altar, SanctuaryLayout.flameCell( LAIR ), "the flame lies on the altar" );
		assertEquals( Terrain.PEDESTAL, tile( altar ) );
		int pedestals = 0;
		for (int t : SanctuaryLayout.lairTiles( LAIR )) if (t == Terrain.PEDESTAL) pedestals++;
		assertEquals( 1, pedestals, "the altar is the only pedestal" );
		assertEquals( Terrain.WALL, tile( altar + 1 ), "wall to the east" );
		assertEquals( Terrain.WALL, tile( altar - W ), "wall to the north" );
		assertTrue( SanctuaryLayout.gazeRoom( LAIR )[altar], "his light can reach it" );
		for (int c : SanctuaryLayout.doorLane( LAIR )) assertTrue( c != altar );
	}

	@Test
	void keepClearIsLanePlusAltar() {
		java.util.Set<Integer> expected = new java.util.HashSet<>();
		for (int c : SanctuaryLayout.doorLane( LAIR )) expected.add( c );
		expected.add( SanctuaryLayout.flameCell( LAIR ) );

		java.util.Set<Integer> found = new java.util.HashSet<>();
		for (int c : SanctuaryLayout.keepClear( LAIR )) found.add( c );

		assertEquals( expected, found );
		for (int other : new int[]{ 0, 1, 2, 3, 5 }) assertEquals( 0, SanctuaryLayout.keepClear( other ).length, "lair " + other );
	}

	@Test
	void altarIsReachableByWalking() {
		boolean[] open = new boolean[W * H];
		for (int c = 0; c < open.length; c++) open[c] = tile( c ) != Terrain.WALL && tile( c ) != Terrain.LOCKED_DOOR;
		Set<Integer> seen = new HashSet<>();
		ArrayDeque<Integer> queue = new ArrayDeque<>();
		int start = SanctuaryLayout.beastCell( LAIR );
		queue.add( start );
		seen.add( start );
		while (!queue.isEmpty()) {
			int c = queue.poll();
			for (int step : new int[]{ 1, -1, W, -W }) {
				int n = c + step;
				if (n >= 0 && n < open.length && open[n] && seen.add( n )) queue.add( n );
			}
		}
		assertTrue( seen.contains( SanctuaryLayout.flameCell( LAIR ) ) );
	}

	@Test
	void doorApproachRow() {
		int door = SanctuaryLayout.lockedDoorCell( LAIR );

		assertEquals( cell( 7, 14 ), door );
		assertEquals( Terrain.LOCKED_DOOR, tile( door ) );
		assertEquals( 15, SanctuaryLayout.doorApproachRow( LAIR ) );
		assertEquals( door / W + 1, SanctuaryLayout.doorApproachRow( LAIR ) );
		assertEquals( Terrain.EMPTY, tile( door - W ), "the cell above the door" );
		for (int other : new int[]{ 0, 1, 2, 3, 5 }) assertEquals( -1, SanctuaryLayout.doorApproachRow( other ), "lair " + other );
	}

	@Test
	void theHallIsThreeRowsBetweenTheDoorAndTheWayBack() {
		int entrance = SanctuaryLayout.lairEntranceCell( LAIR );

		assertEquals( cell( 7, 18 ), entrance );
		assertEquals( 3, entrance / W - SanctuaryLayout.doorApproachRow( LAIR ), "rows 15, 16, 17" );
	}

	@Test
	void portalSiteFound() {
		int[] tiles = SanctuaryLayout.lairTiles( LAIR );
		boolean[] wall = new boolean[tiles.length];
		boolean[] open = new boolean[tiles.length];
		for (int i = 0; i < tiles.length; i++) {
			wall[i] = tiles[i] == Terrain.WALL;
			open[i] = tiles[i] == Terrain.EMPTY || tiles[i] == Terrain.GRASS;
		}

		int site = PortalSite.choose( wall, open, new boolean[tiles.length], W, SanctuaryLayout.beastCell( LAIR ) );

		assertTrue( site >= 0 );
		assertTrue( wall[site] && wall[site + 1] );
		assertTrue( open[site + W] );
	}

	@Test
	void theHallIsEmpty() {
		for (int c = SanctuaryLayout.doorApproachRow( LAIR ) * W; c < SanctuaryLayout.lairEntranceCell( LAIR ); c++) {
			assertTrue( tile( c ) != Terrain.PEDESTAL && tile( c ) != Terrain.GRASS );
		}
	}

	@Test
	void lightNeverEntersTheHall() {
		boolean[] room = SanctuaryLayout.gazeRoom( LAIR );
		int door = SanctuaryLayout.lockedDoorCell( LAIR );

		assertEquals( W * H, room.length );
		int cells = 0;
		for (int c = 0; c < room.length; c++) {
			if (!room[c]) continue;
			cells++;
			assertTrue( c / W <= door / W, "cell " + c + " is in the hall" );
			assertFalse( tile( c ) == Terrain.WALL );
		}
		assertTrue( room[door], "the doorway belongs to his room once it opens" );
		assertTrue( room[SanctuaryLayout.beastCell( LAIR )] );
		assertTrue( cells > 100 );
		for (int other : new int[]{ 0, 1, 2, 3, 5 }) {
			for (boolean in : SanctuaryLayout.gazeRoom( other )) assertFalse( in );
		}
	}

	private static Set<Integer> reachable( boolean doorOpen ) {
		int[] tiles = SanctuaryLayout.lairTiles( LAIR );
		Set<Integer> seen = new HashSet<>();
		ArrayDeque<Integer> queue = new ArrayDeque<>();
		int start = SanctuaryLayout.lairEntranceCell( LAIR );
		queue.add( start );
		seen.add( start );
		int[] steps = { 1, -1, W, -W };
		while (!queue.isEmpty()) {
			int c = queue.poll();
			for (int step : steps) {
				int next = c + step;
				if (next < 0 || next >= tiles.length || seen.contains( next )) continue;
				if (Math.abs( step ) == 1 && next / W != c / W) continue;
				int t = tiles[next];
				boolean open = t == Terrain.EMPTY || t == Terrain.GRASS || t == Terrain.ENTRANCE || t == Terrain.PEDESTAL
						|| ( doorOpen && t == Terrain.LOCKED_DOOR );
				if (!open) continue;
				seen.add( next );
				queue.add( next );
			}
		}
		return seen;
	}

	@Test
	void theLockedDoorAloneSeparatesTheHallFromTheCavern() {
		Set<Integer> closed = reachable( false );
		Set<Integer> open = reachable( true );

		assertFalse( closed.contains( SanctuaryLayout.beastCell( LAIR ) ) );
		assertTrue( closed.contains( cell( 7, SanctuaryLayout.doorApproachRow( LAIR ) ) ) );
		assertTrue( open.contains( SanctuaryLayout.beastCell( LAIR ) ) );
		for (int c : SanctuaryLayout.descendantCells( LAIR )) assertTrue( open.contains( c ) );
	}

	@Test
	void theRimIsWall() {
		for (int x = 0; x < W; x++) assertEquals( Terrain.WALL, tile( cell( x, 0 ) ) );
		for (int x = 0; x < W; x++) assertEquals( Terrain.WALL, tile( cell( x, H - 1 ) ) );
		for (int y = 0; y < H; y++) {
			assertEquals( Terrain.WALL, tile( cell( 0, y ) ) );
			assertEquals( Terrain.WALL, tile( cell( W - 1, y ) ) );
		}
	}
}
