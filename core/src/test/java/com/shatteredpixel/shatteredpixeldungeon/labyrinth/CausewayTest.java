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
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.shatteredpixel.shatteredpixeldungeon.levels.Terrain;
import com.watabou.utils.Bundle;

import org.junit.jupiter.api.Test;

import java.util.ArrayDeque;
import java.util.HashSet;
import java.util.Random;
import java.util.Set;

//The Mother's nave: a causeway rolled across the water, in three stretches between the shores and the two islands.
class CausewayTest {

	private static final int W = SanctuaryLayout.lairWidth( 1 );
	private static final int SEEDS = 300;

	private static int cell( int x, int y ) {
		return y * W + x;
	}

	private static Causeway roll( long seed ) {
		return Causeway.roll( new Random( seed ), new boolean[0] );
	}

	//Eight-way steps over dry ground (anything but water, walls and the locked door) plus the cells given.
	private static Set<Integer> walk( Set<Integer> extra, int from ) {
		int[] tiles = SanctuaryLayout.lairTiles( 1 );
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
					boolean dry = tiles[next] != Terrain.WATER && tiles[next] != Terrain.WALL && tiles[next] != Terrain.LOCKED_DOOR;
					if (seen.contains( next ) || !( dry || extra.contains( next ) )) continue;
					seen.add( next );
					queue.add( next );
				}
			}
		}
		return seen;
	}

	private static Set<Integer> setOf( int[] cells ) {
		Set<Integer> set = new HashSet<>();
		for (int c : cells) set.add( c );
		return set;
	}

	@Test
	void everyRolledCausewayJoinsTheArrivalShoreToTheFarShore() {
		int arrival = SanctuaryLayout.lairEntranceCell( 1 ) - W;
		for (long seed = 0; seed < SEEDS; seed++) {
			Set<Integer> reach = walk( setOf( roll( seed ).cells() ), arrival );
			assertTrue( reach.contains( SanctuaryLayout.purityCell( 1 ) ), "seed " + seed );
			assertTrue( reach.contains( SanctuaryLayout.lockedDoorCell( 1 ) + W ), "seed " + seed );
		}
	}

	@Test
	void withoutTheCausewayThereIsNoWayAcross() {
		int arrival = SanctuaryLayout.lairEntranceCell( 1 ) - W;
		assertFalse( walk( new HashSet<>(), arrival ).contains( SanctuaryLayout.purityCell( 1 ) ) );
	}

	@Test
	void everyCausewayCellIsNeededSoThereAreNoShortcuts() {
		int arrival = SanctuaryLayout.lairEntranceCell( 1 ) - W;
		for (long seed = 0; seed < 60; seed++) {
			Causeway causeway = roll( seed );
			for (int gap : causeway.cells()) {
				Set<Integer> cut = setOf( causeway.cells() );
				cut.remove( gap );
				assertFalse( walk( cut, arrival ).contains( SanctuaryLayout.purityCell( 1 ) ),
						"seed " + seed + ": a way round " + gap % W + "," + gap / W );
			}
		}
	}

	@Test
	void eachStretchIsSixToTenCellsInItsOwnRowsAndInBounds() {
		for (long seed = 0; seed < SEEDS; seed++) {
			Causeway causeway = roll( seed );
			int total = 0;
			for (int k = 0; k < 3; k++) {
				int[] cells = causeway.stretchCells( k );
				assertTrue( cells.length >= 6 && cells.length <= 10, "seed " + seed + " stretch " + k + " has " + cells.length );
				total += cells.length;
				for (int c : cells) {
					assertTrue( c % W >= 1 && c % W <= W - 2, "inside the walls" );
					assertTrue( c / W >= SanctuaryLayout.stretchTopRow( k ) && c / W <= SanctuaryLayout.stretchBottomRow( k ) );
				}
			}
			assertEquals( total, causeway.cells().length, "every cell is in exactly one stretch" );
		}
		assertEquals( 0, roll( 1 ).stretchCells( 3 ).length );
		assertEquals( 0, roll( 1 ).stretchCells( -1 ).length );
	}

	@Test
	void theCausewayIsOneCellWideWithNoTwoByTwoBlock() {
		for (long seed = 0; seed < SEEDS; seed++) {
			Set<Integer> cells = setOf( roll( seed ).cells() );
			for (int c : cells) {
				boolean block = cells.contains( c + 1 ) && cells.contains( c + W ) && cells.contains( c + W + 1 );
				assertFalse( block, "seed " + seed + " has a 2x2 block at " + c % W + "," + c / W );
			}
		}
	}

	@Test
	void theCausewayZigzagsSomewhere() {
		boolean sideways = false;
		for (long seed = 0; seed < 30 && !sideways; seed++) {
			int[] cells = roll( seed ).stretchCells( 0 );
			Set<Integer> rows = new HashSet<>();
			for (int c : cells) rows.add( c / W );
			sideways = cells.length > rows.size();
		}
		assertTrue( sideways, "some stretch runs sideways" );
	}

	@Test
	void theBroodSpawnsAreNeverOnTheCauseway() {
		for (long seed = 0; seed < SEEDS; seed++) {
			Causeway causeway = roll( seed );
			for (int c : SanctuaryLayout.descendantCells( 1 )) assertFalse( causeway.contains( c ), "seed " + seed );
		}
	}

	@Test
	void extraBlockedCellsAreAvoidedToo() {
		boolean[] blocked = new boolean[SanctuaryLayout.lairTiles( 1 ).length];
		blocked[cell( 7, 30 )] = true;
		blocked[cell( 7, 24 )] = true;
		for (long seed = 0; seed < SEEDS; seed++) {
			Causeway causeway = Causeway.roll( new Random( seed ), blocked );
			assertFalse( causeway.contains( cell( 7, 30 ) ) );
			assertFalse( causeway.contains( cell( 7, 24 ) ) );
		}
	}

	@Test
	void differentSeedsGiveDifferentPathsAndTheSameSeedTheSame() {
		assertArrayEquals( roll( 5 ).cells(), roll( 5 ).cells() );
		Set<String> seen = new HashSet<>();
		for (long seed = 0; seed < 40; seed++) seen.add( java.util.Arrays.toString( roll( seed ).cells() ) );
		assertTrue( seen.size() >= 30, "paths vary: " + seen.size() );
	}

	@Test
	void containsAndNaveCurseFollowTheRolledPath() {
		Causeway causeway = roll( 3 );
		int[] tiles = SanctuaryLayout.lairTiles( 1 );
		int curse = 0;
		for (int c = 0; c < tiles.length; c++) {
			boolean row = c / W >= 16 && c / W <= 32;
			boolean expected = row && tiles[c] == Terrain.WATER && !causeway.contains( c );
			assertEquals( expected, causeway.isNaveCurse( 1, c ), "cell " + c % W + "," + c / W );
			if (expected) curse++;
		}
		assertEquals( 17 * 13 - 4 - causeway.cells().length, curse, "all nave water but the islands and the path grips" );
		assertFalse( causeway.isNaveCurse( 0, cell( 3, 17 ) ) );
		assertFalse( causeway.isNaveCurse( 1, -1 ) );
		assertFalse( causeway.contains( -1 ) );
		assertFalse( causeway.contains( 100000 ) );
		for (int island : SanctuaryLayout.islandCells( 1 )) assertFalse( causeway.isNaveCurse( 1, island ), "an island is safe stone" );
	}

	@Test
	void cellsAreACopy() {
		Causeway causeway = roll( 2 );
		int first = causeway.cells()[0];
		causeway.cells()[0] = -5;
		assertEquals( first, causeway.cells()[0] );
	}

	@Test
	void bundleRoundTripKeepsThePath() {
		Causeway causeway = roll( 9 );
		Bundle bundle = new Bundle();
		causeway.writeTo( bundle );
		assertTrue( bundle.contains( "dm_causeway" ) );
		Causeway loaded = Causeway.readFrom( bundle );
		assertArrayEquals( causeway.cells(), loaded.cells() );
		assertNull( Causeway.readFrom( new Bundle() ), "an old save has no path" );
	}

	@Test
	void theLurkBandHugsThePathWithoutCoveringIt() {
		for (long seed = 0; seed < 50; seed++) {
			Causeway causeway = roll( seed );
			int band = 0;
			for (int c = 0; c < W * SanctuaryLayout.lairHeight( 1 ); c++) {
				if (!causeway.inLurkBand( c )) continue;
				band++;
				assertFalse( causeway.contains( c ), "never on the path" );
				boolean close = false;
				for (int p : causeway.cells()) {
					close |= Math.max( Math.abs( p % W - c % W ), Math.abs( p / W - c / W ) ) <= LampreyRules.LURK_RADIUS;
				}
				assertTrue( close, "within the radius of the path" );
			}
			assertTrue( band > causeway.cells().length, "room to lurk" );
		}
		assertFalse( roll( 1 ).inLurkBand( -1 ) );
	}

	@Test
	void theFirstStretchNeverStartsBesideThePriest() {
		int priest = SanctuaryLayout.priestCell( 1 );
		for (long seed = 0; seed < SEEDS; seed++) {
			int first = roll( seed ).stretchCells( 0 )[0];
			assertEquals( 32, first / W, "the first cell is on the first water row" );
			assertTrue( Math.abs( first % W - priest % W ) >= 2, "seed " + seed + " starts at " + first % W + " beside the priest" );
		}
	}

	@Test
	void thePriestNeverSealsTheRowOfStoneBeforeTheWater() {
		int priest = SanctuaryLayout.priestCell( 1 );
		assertTrue( priest / W > 33, "he stands on the arrival row, not the row before the water" );
		int[] tiles = SanctuaryLayout.lairTiles( 1 );
		for (int x = 1; x <= 13; x++) assertEquals( Terrain.EMPTY, tiles[33 * W + x] );
	}
}
