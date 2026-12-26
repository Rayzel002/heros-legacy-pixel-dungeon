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

import com.watabou.utils.Bundle;
import org.junit.jupiter.api.Test;

class PoolStateTest {

	private static PoolState fresh() {
		return new PoolState( 20 );
	}

	@Test
	void waterStartsCursed() {
		PoolState pool = fresh();
		assertTrue( pool.cursed( 5, true ) );
		assertFalse( pool.cleansed( 5, true ) );
		assertFalse( pool.purified );
	}

	@Test
	void dryGroundIsNeitherCursedNorCleansed() {
		PoolState pool = fresh();
		pool.cleanse( new int[]{ 5 } );
		assertFalse( pool.cursed( 5, false ) );
		assertFalse( pool.cleansed( 5, false ) );
	}

	@Test
	void cleanseIsPermanent() {
		PoolState pool = fresh();
		pool.cleanse( new int[]{ 5, 6 } );
		assertTrue( pool.cleansed( 5, true ) );
		assertFalse( pool.cursed( 6, true ) );
		assertTrue( pool.cursed( 7, true ), "only the cleansed cells" );
	}

	@Test
	void purifiedWaterNeverCurses() {
		PoolState pool = fresh();
		pool.cleanse( new int[]{ 5 } );
		pool.purifyAll();
		assertTrue( pool.purified );
		assertTrue( pool.cleansed( 5, true ) );
		assertTrue( pool.cleansed( 11, true ), "even a cell that was never cleansed" );
		assertFalse( pool.cursed( 11, true ) );
		assertTrue( pool.cleansed( 5, true ) );
	}

	@Test
	void cellsOutOfRangeAreHarmless() {
		PoolState pool = fresh();
		pool.cleanse( new int[]{ -1, 20, 99 } );
		assertFalse( pool.cursed( -1, true ) );
		assertFalse( pool.cursed( 99, true ) );
		assertFalse( pool.cleansed( 99, true ) );
		assertTrue( pool.cursed( 4, true ) );
	}

	@Test
	void bundleRoundTrip() {
		PoolState pool = fresh();
		pool.cleanse( new int[]{ 5, 6 } );
		pool.downCell = 9;
		Bundle bundle = new Bundle();
		pool.storeInBundle( bundle );
		PoolState loaded = new PoolState( 20 );
		loaded.restoreFromBundle( bundle );
		assertTrue( loaded.cleansed( 5, true ) );
		assertTrue( loaded.cleansed( 6, true ) );
		assertTrue( loaded.cursed( 7, true ) );
		assertFalse( loaded.purified );
		assertEquals( 9, loaded.downCell );
		pool.purifyAll();
		Bundle purified = new Bundle();
		pool.storeInBundle( purified );
		PoolState again = new PoolState( 20 );
		again.restoreFromBundle( purified );
		assertTrue( again.purified );
	}

	@Test
	void missingKeysAreFresh() {
		PoolState loaded = fresh();
		loaded.cleanse( new int[]{ 5 } );
		loaded.downCell = 3;
		loaded.purifyAll();
		loaded.restoreFromBundle( new Bundle() );
		assertTrue( loaded.cursed( 5, true ) );
		assertFalse( loaded.purified );
		assertEquals( -1, loaded.downCell );
	}

	@Test
	void mapVersionRoundTrip() {
		PoolState pool = fresh();
		assertFalse( pool.oldMap, "a new pool is on the current map" );
		Bundle bundle = new Bundle();
		pool.storeInBundle( bundle );
		assertTrue( bundle.contains( "dm_map_v" ) );
		assertEquals( PoolState.MAP_VERSION, bundle.getInt( "dm_map_v" ) );
		PoolState loaded = fresh();
		loaded.restoreFromBundle( bundle );
		assertFalse( loaded.oldMap );
	}

	@Test
	void missingMapVersionReadsAsOld() {
		PoolState loaded = fresh();
		loaded.restoreFromBundle( new Bundle() );
		assertTrue( loaded.oldMap );
		Bundle old = new Bundle();
		old.put( "dm_map_v", PoolState.MAP_VERSION - 1 );
		loaded.restoreFromBundle( old );
		assertTrue( loaded.oldMap );
	}

	@Test
	void otherLengthKeepsWhatFits() {
		PoolState big = new PoolState( 30 );
		big.cleanse( new int[]{ 25, 4 } );
		Bundle bundle = new Bundle();
		big.storeInBundle( bundle );
		PoolState small = fresh();
		small.restoreFromBundle( bundle );
		assertTrue( small.cleansed( 4, true ) );
		assertTrue( small.cursed( 19, true ) );
	}

	@Test
	void theMothersDeathCellStartsUnset() {
		assertEquals( -1, fresh().downCell );
	}

	@Test
	void lightCyclesThroughEverySpot() {
		PoolState pool = fresh();
		int[] spots = SanctuaryLayout.lightSpots( 1 );
		java.util.Set<Integer> seen = new java.util.HashSet<>();
		for (int i = 0; i < spots.length; i++) {
			assertEquals( spots[i], pool.litCell( 1 ), "spot " + i );
			seen.add( pool.litCell( 1 ) );
			pool.advanceLight();
		}
		assertEquals( spots.length, seen.size() );
		assertEquals( spots[0], pool.litCell( 1 ), "and round again" );
	}

	@Test
	void thereIsNoLightOutsideTheMothersLair() {
		assertEquals( -1, fresh().litCell( 0 ) );
	}

	@Test
	void lightRoundTrip() {
		PoolState pool = fresh();
		pool.advanceLight();
		pool.advanceLight();
		pool.advanceLight();
		Bundle bundle = new Bundle();
		pool.storeInBundle( bundle );
		PoolState loaded = new PoolState( 20 );
		loaded.restoreFromBundle( bundle );
		assertEquals( pool.litCell( 1 ), loaded.litCell( 1 ) );
		loaded.restoreFromBundle( new Bundle() );
		assertEquals( SanctuaryLayout.lightSpots( 1 )[0], loaded.litCell( 1 ) );
	}

	@Test
	void cursesLaidRoundTripsAndOldSavesStartAtZero() {
		PoolState pool = fresh();
		assertEquals( 0, pool.cursesLaid );
		pool.cursesLaid = 2;
		Bundle bundle = new Bundle();
		pool.storeInBundle( bundle );
		assertTrue( bundle.contains( "dm_curse_laid" ) );
		PoolState loaded = new PoolState( 20 );
		loaded.restoreFromBundle( bundle );
		assertEquals( 2, loaded.cursesLaid );
		loaded.restoreFromBundle( new Bundle() );
		assertEquals( 0, loaded.cursesLaid );
	}

	@Test
	void litMaskRoundTrip() {
		PoolState pool = fresh();
		pool.light( 0 );
		pool.light( 2 );
		Bundle bundle = new Bundle();
		pool.storeInBundle( bundle );
		assertTrue( bundle.contains( "dm_braziers" ) );
		PoolState loaded = new PoolState( 20 );
		loaded.restoreFromBundle( bundle );
		assertTrue( loaded.lit( 0 ) );
		assertFalse( loaded.lit( 1 ) );
		assertTrue( loaded.lit( 2 ) );
	}

	@Test
	void missingBrazierKeyMeansNoneLit() {
		PoolState loaded = fresh();
		loaded.light( 1 );
		loaded.restoreFromBundle( new Bundle() );
		for (int i = 0; i < 3; i++) assertFalse( loaded.lit( i ) );
		assertEquals( 0, loaded.braziersLit );
	}

	@Test
	void lightingTwiceChangesNothing() {
		PoolState pool = fresh();
		pool.light( 1 );
		int once = pool.braziersLit;
		pool.light( 1 );
		assertEquals( once, pool.braziersLit );
		pool.light( -1 );
		pool.light( 31 );
		assertEquals( once, pool.braziersLit, "no such brazier" );
	}

	@Test
	void blessedRoundTripAndOldSavesHaveNone() {
		PoolState pool = fresh();
		pool.bless( new int[]{ 3, 4, 99, -1 } );
		assertTrue( pool.blessed( 3 ) );
		assertFalse( pool.blessed( 5 ) );
		assertFalse( pool.blessed( 99 ), "out of range is harmless" );
		Bundle bundle = new Bundle();
		pool.storeInBundle( bundle );
		assertTrue( bundle.contains( "dm_blessed" ) );
		PoolState loaded = new PoolState( 20 );
		loaded.restoreFromBundle( bundle );
		assertTrue( loaded.blessed( 3 ) && loaded.blessed( 4 ) );
		loaded.restoreFromBundle( new Bundle() );
		assertFalse( loaded.blessed( 3 ) );
	}

	@Test
	void prayerProgressIsNotSaved() {
		PoolState pool = fresh();
		pool.prayerTurns = 1;
		pool.prayerAt = 2;
		Bundle bundle = new Bundle();
		pool.storeInBundle( bundle );
		PoolState loaded = new PoolState( 20 );
		loaded.restoreFromBundle( bundle );
		assertEquals( 0, loaded.prayerTurns );
		assertEquals( -1, loaded.prayerAt );
	}

	@Test
	void theAltarStartsUnlitAndTheLitRuneIsSaved() {
		PoolState pool = fresh();
		assertFalse( pool.altarLit, "no ritual has run" );
		pool.altarLit = true;
		Bundle bundle = new Bundle();
		pool.storeInBundle( bundle );
		PoolState loaded = new PoolState( 20 );
		loaded.restoreFromBundle( bundle );
		assertTrue( loaded.altarLit, "a reload keeps the rune lit" );
		loaded.restoreFromBundle( new Bundle() );
		assertFalse( loaded.altarLit, "an older save without the key is unlit" );
	}
}
