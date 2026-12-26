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

import org.junit.jupiter.api.Test;

class PoolRulesTest {

	//A 7 wide, 5 high room: a 3x3 pool (x 2..4, y 1..3) ringed by stone.
	private static final int W = 7, H = 5;

	private static boolean[] water() {
		boolean[] water = new boolean[W * H];
		for (int y = 1; y <= 3; y++) for (int x = 2; x <= 4; x++) water[y * W + x] = true;
		return water;
	}

	@Test
	void patchIsRadiusThreeWaterOnly() {
		int w = 12, h = 9;
		boolean[] water = new boolean[w * h];
		for (int i = 0; i < water.length; i++) water[i] = i % w != 5;
		int center = 4 * w + 5;
		int[] patch = PoolRules.patch( center, w, h, water, 3 );
		for (int c : patch) {
			assertTrue( water[c] );
			assertTrue( Math.max( Math.abs( c % w - 5 ), Math.abs( c / w - 4 ) ) <= 3 );
		}
		//a 7x7 square, minus the dry column of 7 cells down its middle
		assertEquals( 42, patch.length );
		for (int i = 1; i < patch.length; i++) assertTrue( patch[i] > patch[i - 1], "ascending" );
	}

	@Test
	void patchStopsAtTheMapEdge() {
		boolean[] water = new boolean[W * H];
		java.util.Arrays.fill( water, true );
		//a corner cell: only the 4x4 block inside the map
		assertEquals( 16, PoolRules.patch( 0, W, H, water, 3 ).length );
		assertEquals( 0, PoolRules.patch( -1, W, H, water, 3 ).length );
		assertEquals( 0, PoolRules.patch( W * H, W, H, water, 3 ).length );
	}

	@Test
	void cursedWaterInViewEmitsWispsAndNothingElseDoes() {
		assertTrue( PoolRules.curseEmits( true, true, true ) );
		assertFalse( PoolRules.curseEmits( true, true, false ), "out of sight costs nothing" );
		assertFalse( PoolRules.curseEmits( true, false, true ), "cleansed water is quiet" );
		assertFalse( PoolRules.curseEmits( false, true, true ), "dry ground never emits" );
	}

	@Test
	void aSpareRemoveCurseIsNeededOnlyWhileTheRemainsWaitWithNoScrollAnywhere() {
		assertTrue( PoolRules.needsSpareScroll( true, false, false ) );
		assertFalse( PoolRules.needsSpareScroll( false, false, false ), "no remains yet" );
		assertFalse( PoolRules.needsSpareScroll( true, true, false ), "the saint is free" );
		assertFalse( PoolRules.needsSpareScroll( true, false, true ), "a scroll is already there" );
	}

	// ---- the grip and the shifting puddles ----

	//A 12 wide, 7 high stone room; the hero stands at (1,3), the holy light at (10,3).
	private static final int RW = 12, RH = 7;
	private static final int HERO = 3 * RW + 1, LIGHT = 3 * RW + 10;

	private static boolean[] room() {
		boolean[] open = new boolean[RW * RH];
		for (int y = 1; y <= 5; y++) for (int x = 1; x <= 10; x++) open[y * RW + x] = true;
		return open;
	}

	private static boolean[] some( int... cells ) {
		boolean[] set = new boolean[RW * RH];
		for (int c : cells) set[c] = true;
		return set;
	}

	private static int count( boolean[] set ) {
		int n = 0;
		for (boolean b : set) if (b) n++;
		return n;
	}

	//The same rule written out, to check the result without trusting the code under test.
	private static boolean routeExists( boolean[] puddles, boolean[] open ) {
		boolean[] walk = new boolean[open.length];
		for (int c = 0; c < walk.length; c++) walk[c] = ( open[c] || c == HERO || c == LIGHT ) && !puddles[c];
		return PoolRules.dryRoute( walk, RW, HERO, LIGHT );
	}

	@Test
	void theGripNumbersAreTheDesignOnes() {
		assertEquals( 2, PoolRules.GRIP_ROOT_TURNS );
		assertEquals( 1, PoolRules.GRIP_DRAIN_MIN );
		assertEquals( 2, PoolRules.GRIP_DRAIN_MAX );
	}

	@Test
	void aCurseTileDrainsOneNotTheWatersRange() {
		assertEquals( 1, PoolRules.PUDDLE_DRAIN, "halved for the Mother's own hidden tiles" );
		assertTrue( PoolRules.PUDDLE_DRAIN <= PoolRules.GRIP_DRAIN_MIN, "the nave water is left as it was" );
	}

	@Test
	void pulseStaysInsideBasePlusMinusAmp() {
		float lo = 1f, hi = 0f;
		for (int i = 0; i <= 240; i++) {
			float a = PoolRules.pulseAlpha( i * 0.01f, 0.55f, 0.15f, 2.4f );
			lo = Math.min( lo, a );
			hi = Math.max( hi, a );
		}
		assertEquals( 0.40f, lo, 0.005f );
		assertEquals( 0.70f, hi, 0.005f );
		assertEquals( 0.55f, PoolRules.pulseAlpha( 0f, 0.55f, 0.15f, 2.4f ), 0.0001f );
	}

	@Test
	void pulseRepeatsEachPeriod() {
		for (float t : new float[]{ 0.3f, 0.9f, 1.7f }) {
			assertEquals( PoolRules.pulseAlpha( t, 0.55f, 0.15f, 2.4f ), PoolRules.pulseAlpha( t + 2.4f, 0.55f, 0.15f, 2.4f ), 0.0001f );
			assertEquals( PoolRules.pulseAlpha( t, 0.55f, 0.15f, 2.4f ), PoolRules.pulseAlpha( t + 4.8f, 0.55f, 0.15f, 2.4f ), 0.0001f );
		}
		assertEquals( 0.70f, PoolRules.pulseAlpha( 0.6f, 0.55f, 0.15f, 2.4f ), 0.0001f, "a quarter period is the peak" );
	}

	@Test
	void pulseClampsToZeroOne() {
		assertEquals( 1f, PoolRules.pulseAlpha( 0.6f, 0.95f, 0.15f, 2.4f ), 0.0001f );
		assertEquals( 0f, PoolRules.pulseAlpha( 1.8f, 0.05f, 0.15f, 2.4f ), 0.0001f );
		assertEquals( 0.5f, PoolRules.pulseAlpha( 1f, 0.5f, 0f, 2.4f ), 0.0001f );
		assertEquals( 0.5f, PoolRules.pulseAlpha( 1f, 0.5f, 0.2f, 0f ), 0.0001f, "no period means no pulse" );
	}

	@Test
	void emitIntervalFastInArenaSlowInNave() {
		assertEquals( 0.35f, PoolRules.wispInterval( true ), 0.0001f );
		assertEquals( 1.2f, PoolRules.wispInterval( false ), 0.0001f );
		assertTrue( PoolRules.wispInterval( true ) < PoolRules.wispInterval( false ) );
	}

	@Test
	void wispMixIsSixtyThirtyTen() {
		int[] counts = new int[3];
		for (int roll = 0; roll < 10; roll++) counts[PoolRules.wispKind( roll )]++;
		assertEquals( 6, counts[PoolRules.WISP_CURSE] );
		assertEquals( 3, counts[PoolRules.WISP_SHADOW] );
		assertEquals( 1, counts[PoolRules.WISP_BUBBLE] );
	}

	//An open 9 x 5 field for the light's trail.
	private static final int TW = 9, TH = 5;

	private static boolean[] field() {
		boolean[] open = new boolean[TW * TH];
		java.util.Arrays.fill( open, true );
		return open;
	}

	private static boolean contains( int[] cells, int value ) {
		for (int c : cells) if (c == value) return true;
		return false;
	}

	@Test
	void gripsOnlyCursedBeastRoomWaterWhileSheLives() {
		assertTrue( PoolRules.grips( true, true, true, true ) );
		assertFalse( PoolRules.grips( false, true, true, true ), "the nave's water does not grip" );
		assertFalse( PoolRules.grips( true, false, true, true ), "stone does not grip" );
		assertFalse( PoolRules.grips( true, true, false, true ), "clean water does not grip" );
		assertFalse( PoolRules.grips( true, true, true, false ), "the curse stops with her" );
	}

	@Test
	void dryRouteWalksEightWaysAndStopsAtWalls() {
		boolean[] walk = some( HERO, HERO + 1 + RW, HERO + 2 );
		assertTrue( PoolRules.dryRoute( walk, RW, HERO, HERO + 2 ), "a diagonal step, then a diagonal back" );
		assertFalse( PoolRules.dryRoute( walk, RW, HERO, LIGHT ) );
		assertTrue( PoolRules.dryRoute( walk, RW, HERO, HERO ) );
		assertFalse( PoolRules.dryRoute( walk, RW, -1, HERO ) );
		assertFalse( PoolRules.dryRoute( walk, RW, HERO, RW * RH ) );
	}

	@Test
	void dryRouteDoesNotWrapAcrossARowEnd() {
		boolean[] walk = some( RW - 1, RW );
		assertFalse( PoolRules.dryRoute( walk, RW, RW - 1, RW ) );
	}

	@Test
	void nicheOpensOnlyWhenPurifiedAndStillSealed() {
		assertTrue( PoolRules.opensNiche( true, true ) );
		assertFalse( PoolRules.opensNiche( false, true ), "the saint is not free yet" );
		assertFalse( PoolRules.opensNiche( true, false ), "already open" );
		assertFalse( PoolRules.opensNiche( false, false ) );
	}


	// ---- the hidden curse ----

	private static boolean[] floorOf( int from, int to, int... blocked ) {
		boolean[] floor = new boolean[RW * RH];
		java.util.Arrays.fill( floor, true );
		for (int c : blocked) floor[c] = false;
		return floor;
	}

	@Test
	void curseFillRisesPerHit() {
		assertEquals( 0.50f, PoolRules.curseFill( 0 ), 0.0001f );
		assertEquals( 0.65f, PoolRules.curseFill( 1 ), 0.0001f );
		assertEquals( 0.80f, PoolRules.curseFill( 2 ), 0.0001f );
		assertEquals( 0.80f, PoolRules.curseFill( 9 ), 0.0001f, "never past the last set" );
		assertEquals( 0.50f, PoolRules.curseFill( -1 ), 0.0001f );
		assertEquals( 2, PoolRules.CURSE_FLASH_TURNS );
	}

	@Test
	void curseAlwaysLeavesARoute() {
		boolean[] floor = floorOf( HERO, LIGHT );
		for (long seed = 0; seed < 200; seed++) {
			for (float fill : new float[]{ 0.40f, 0.50f, 0.60f }) {
				boolean[] curse = PoolRules.curseTiles( floor, floor, RW, HERO, LIGHT, fill, seed );
				boolean[] walk = new boolean[floor.length];
				for (int c = 0; c < walk.length; c++) walk[c] = floor[c] && !curse[c];
				assertTrue( PoolRules.dryRoute( walk, RW, HERO, LIGHT ), "seed " + seed + " fill " + fill );
			}
		}
	}

	@Test
	void curseNeverOnHeroOrStand() {
		boolean[] floor = floorOf( HERO, LIGHT );
		for (long seed = 0; seed < 200; seed++) {
			boolean[] curse = PoolRules.curseTiles( floor, floor, RW, HERO, LIGHT, 0.60f, seed );
			assertFalse( curse[HERO], "seed " + seed );
			assertFalse( curse[LIGHT], "seed " + seed );
		}
	}

	@Test
	void sameSeedSameCurseDifferentSeedsDiffer() {
		boolean[] floor = floorOf( HERO, LIGHT );
		assertTrue( java.util.Arrays.equals( PoolRules.curseTiles( floor, floor, RW, HERO, LIGHT, 0.5f, 7L ),
				PoolRules.curseTiles( floor, floor, RW, HERO, LIGHT, 0.5f, 7L ) ) );
		boolean differs = false;
		for (long seed = 0; seed < 20; seed++) {
			differs |= !java.util.Arrays.equals( PoolRules.curseTiles( floor, floor, RW, HERO, LIGHT, 0.5f, 7L ),
					PoolRules.curseTiles( floor, floor, RW, HERO, LIGHT, 0.5f, seed ) );
		}
		assertTrue( differs );
	}

	@Test
	void curseWithNoRouteAtAllLaysNothing() {
		boolean[] floor = floorOf( HERO, LIGHT );
		//a wall of non-floor splits the room, so no curse can matter: a route never exists, nothing is laid
		for (int y = 0; y < RH; y++) floor[y * RW + 6] = false;
		assertEquals( 0, count( PoolRules.curseTiles( floor, floor, RW, HERO, LIGHT, 0.6f, 1L ) ) );
	}

	@Test
	void curseDoesNotChangeTheInputs() {
		boolean[] floor = floorOf( HERO, LIGHT );
		boolean[] copy = floor.clone();
		PoolRules.curseTiles( floor, floor, RW, HERO, LIGHT, 0.6f, 3L );
		assertTrue( java.util.Arrays.equals( copy, floor ) );
	}

	// ---- the pointer ----

	@Test
	void pointerIsTheFirstThreeCellsOfTheLineToTheTarget() {
		int hero = 5 * RW + 1, target = 5 * RW + 10;
		assertArrayEquals( new int[]{ 5 * RW + 2, 5 * RW + 3, 5 * RW + 4 }, PoolRules.pointer( hero, target, RW, 3 ) );
	}

	@Test
	void pointerStopsAtTheTargetAndIsEmptyOnIt() {
		int hero = 5 * RW + 1;
		assertArrayEquals( new int[]{ 5 * RW + 2, 5 * RW + 3 }, PoolRules.pointer( hero, 5 * RW + 3, RW, 3 ) );
		assertEquals( 0, PoolRules.pointer( hero, hero, RW, 3 ).length );
		assertEquals( 0, PoolRules.pointer( -1, hero, RW, 3 ).length );
		assertEquals( 0, PoolRules.pointer( hero, -1, RW, 3 ).length );
		assertEquals( 0, PoolRules.pointer( hero, 5 * RW + 9, RW, 0 ).length );
	}

	@Test
	void pointerFollowsADiagonalAndEachCellIsOneStepOn() {
		int hero = 1 * RW + 1, target = 6 * RW + 10;
		int[] cells = PoolRules.pointer( hero, target, RW, 3 );
		assertEquals( 3, cells.length );
		int prev = hero;
		for (int c : cells) {
			assertEquals( 1, Math.max( Math.abs( c % RW - prev % RW ), Math.abs( c / RW - prev / RW ) ), "a step from " + prev );
			assertTrue( c / RW >= prev / RW && c % RW >= prev % RW, "heading toward the target" );
			prev = c;
		}
	}

	@Test
	void theFirstSetShowsLongerThanTheLaterOnes() {
		assertEquals( 4, PoolRules.flashTurns( 0 ) );
		assertEquals( 2, PoolRules.flashTurns( 1 ) );
		assertEquals( 2, PoolRules.flashTurns( 2 ) );
		assertEquals( 2, PoolRules.flashTurns( 7 ) );
	}

	@Test
	void theFirstSetWaitsUntilTheHeroIsTwoStepsInside() {
		int door = 14 * RW + 7;
		assertFalse( PoolRules.firstCurseReady( door, door, RW ), "on the door cell" );
		assertFalse( PoolRules.firstCurseReady( 13 * RW + 7, door, RW ), "the first step inside" );
		assertFalse( PoolRules.firstCurseReady( 13 * RW + 6, door, RW ), "one row in, one column across" );
		assertTrue( PoolRules.firstCurseReady( 12 * RW + 7, door, RW ), "two steps in" );
		assertTrue( PoolRules.firstCurseReady( 13 * RW + 9, door, RW ), "two columns across counts as two away" );
		assertTrue( PoolRules.firstCurseReady( 5 * RW + 7, door, RW ) );
		assertFalse( PoolRules.firstCurseReady( -1, door, RW ) );
		assertFalse( PoolRules.firstCurseReady( 12 * RW + 7, -1, RW ) );
	}

	@Test
	void exactlyOneScrollIsOwedWhetherOrNotTheWordsAreKnown() {
		assertEquals( 1, PoolRules.SCROLLS_OWED, "the altar offers one Remove Curse, never two" );
		assertEquals( 1, PoolRules.scrollsMissing( 0 ) );
		assertEquals( 0, PoolRules.scrollsMissing( 1 ) );
		assertEquals( 0, PoolRules.scrollsMissing( 5 ) );
		assertEquals( 1, PoolRules.scrollsMissing( -3 ), "a negative count counts as none" );
	}

	//Eight-way steps from from to to over walkable cells, counted independently of the code under test; -1 for none.
	private static int stepsBetween( boolean[] walk, int from, int to ) {
		int[] dist = new int[walk.length];
		java.util.Arrays.fill( dist, -1 );
		java.util.ArrayDeque<Integer> queue = new java.util.ArrayDeque<>();
		queue.add( from );
		dist[from] = 0;
		while (!queue.isEmpty()) {
			int c = queue.poll();
			for (int dy = -1; dy <= 1; dy++) {
				for (int dx = -1; dx <= 1; dx++) {
					int nx = c % RW + dx, ny = c / RW + dy;
					if (nx < 0 || nx >= RW || ny < 0) continue;
					int n = ny * RW + nx;
					if (n >= walk.length || dist[n] >= 0 || !walk[n]) continue;
					dist[n] = dist[c] + 1;
					queue.add( n );
				}
			}
		}
		return dist[to];
	}

	private static int chebyshev( int a, int b ) {
		return Math.max( Math.abs( a % RW - b % RW ), Math.abs( a / RW - b / RW ) );
	}


	@Test
	void routeWindowBothBounds() {
		boolean[] floor = floorOf( HERO, LIGHT );
		boolean[] candidates = floor.clone();
		int straight = chebyshev( HERO, LIGHT );
		assertEquals( 2, PoolRules.ROUTE_MIN_EXTRA );
		assertEquals( 5, PoolRules.ROUTE_MAX_EXTRA );
		for (long seed = 0; seed < 200; seed++) {
			for (float fill : new float[]{ 0.50f, 0.65f, 0.80f }) {
				boolean[] curse = PoolRules.curseTiles( floor, candidates, RW, HERO, LIGHT, fill, seed );
				boolean[] walk = new boolean[floor.length];
				for (int c = 0; c < walk.length; c++) walk[c] = floor[c] && !curse[c];
				int steps = stepsBetween( walk, HERO, LIGHT );
				assertTrue( steps >= straight + PoolRules.ROUTE_MIN_EXTRA && steps <= straight + PoolRules.ROUTE_MAX_EXTRA,
						"seed " + seed + " fill " + fill + " route " + steps + " straight " + straight );
			}
		}
	}

	@Test
	void aDetourAroundAPondKeepsTheWindowOnTheDetour() {
		//a wall of water between the hero and the stand forces a long detour; the window counts from that detour
		int hero = 3 * RW + 1, stand = 3 * RW + 5;
		boolean[] floor = floorOf( hero, stand );
		for (int y = 1; y <= 5; y++) for (int x = 2; x <= 4; x++) floor[y * RW + x] = false;
		int base = stepsBetween( floor, hero, stand );
		assertTrue( base > chebyshev( hero, stand ), "the pond costs steps: " + base );
		for (long seed = 0; seed < 200; seed++) {
			boolean[] curse = PoolRules.curseTiles( floor, floor.clone(), RW, hero, stand, 0.8f, seed );
			boolean[] walk = new boolean[floor.length];
			for (int c = 0; c < walk.length; c++) walk[c] = floor[c] && !curse[c];
			int steps = stepsBetween( walk, hero, stand );
			assertTrue( steps >= base && steps <= base + PoolRules.ROUTE_MAX_EXTRA, "seed " + seed + " route " + steps + " base " + base );
		}
	}

	@Test
	void tilesOnlyInZone() {
		int hero = 3 * RW + 1, stand = 3 * RW + 4;
		boolean[] floor = floorOf( hero, stand );
		boolean[] zone = PoolRules.curseZone( floor, floor.clone(), RW, hero, stand );
		assertFalse( zone[hero] );
		assertFalse( zone[stand] );
		assertTrue( zone[3 * RW + 2], "the way between them" );
		assertTrue( zone[2 * RW + 3], "beside the way" );
		assertFalse( zone[6 * RW + 11], "the far corner of the room is no part of it" );
		assertFalse( zone[0 * RW + 11] );
		for (long seed = 0; seed < 100; seed++) {
			boolean[] curse = PoolRules.curseTiles( floor, floor.clone(), RW, hero, stand, 0.8f, seed );
			for (int c = 0; c < curse.length; c++) assertFalse( curse[c] && !zone[c], "seed " + seed + " outside the zone at " + c );
		}
	}

	@Test
	void zoneStaysOnCandidates() {
		boolean[] floor = floorOf( HERO, LIGHT );
		boolean[] candidates = new boolean[floor.length];
		for (int c = 2 * RW; c < 4 * RW; c++) candidates[c] = true;
		boolean[] zone = PoolRules.curseZone( floor, candidates, RW, HERO, LIGHT );
		int n = 0;
		for (int c = 0; c < zone.length; c++) {
			assertFalse( zone[c] && !candidates[c] );
			if (zone[c]) n++;
		}
		assertTrue( n > 8 );
	}

	// ---- the ending ritual ----

	@Test
	void theAltarHoldsNoScrollWhenTheLairIsMade() {
		assertEquals( 0, PoolRules.ALTAR_SCROLLS_AT_START, "the ritual makes the scroll, not the level" );
	}

	@Test
	void theRitualMakesTheOneScrollOnceAndNeverStacksOnAReEntry() {
		assertEquals( 1, PoolRules.ritualScrolls( false, 0 ), "first death: the scroll is made" );
		assertEquals( 0, PoolRules.ritualScrolls( true, 0 ), "the ritual already ran: even a lost scroll is the recovery path's job" );
		assertEquals( 0, PoolRules.ritualScrolls( false, 1 ), "a scroll already held or lying there counts" );
		assertEquals( 0, PoolRules.ritualScrolls( false, 4 ) );
		assertEquals( 1, PoolRules.ritualScrolls( false, -2 ), "a negative count counts as none" );
	}

	@Test
	void aLostScrollAfterTheRitualStillComesBackExactlyOnce() {
		//the recovery path (layRemains) is independent of the ritual flag: remains waiting, nobody holds one
		assertTrue( PoolRules.needsSpareScroll( true, false, false ) );
		assertEquals( 1, PoolRules.scrollsMissing( 0 ) );
		assertFalse( PoolRules.needsSpareScroll( true, false, true ) );
	}
}
