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

class CageRulesTest {

	private static final int W = 12, H = 10;

	private static int cell( int x, int y ) {
		return y * W + x;
	}

	// ---- seals ----

	@Test
	void sealBlowCountsOneWhateverTheDamage() {
		assertEquals( 1, CageRules.sealDamage( 1 ) );
		assertEquals( 1, CageRules.sealDamage( 2 ) );
		assertEquals( 1, CageRules.sealDamage( 400 ), "a huge hit still takes one of the three blows" );
		assertEquals( 0, CageRules.sealDamage( 0 ) );
		assertEquals( 0, CageRules.sealDamage( -5 ) );
	}

	@Test
	void sealTakesExactlyThreeBlows() {
		assertEquals( 3, CageRules.SEAL_BLOWS );
		assertEquals( 3, CageRules.SEAL_COUNT );
		assertEquals( CageRules.SEAL_COUNT, SanctuaryLayout.lightSpots( 1 ).length, "one seal on each stand" );
	}

	@Test
	void onlyTheLitSealCanBeStruck() {
		assertTrue( CageRules.sealActive( 0, 0, false ) );
		assertFalse( CageRules.sealActive( 1, 0, false ), "the east seal waits for the north one" );
		assertFalse( CageRules.sealActive( 2, 0, false ) );
		assertTrue( CageRules.sealActive( 1, 1, false ) );
		assertTrue( CageRules.sealActive( 2, 2, false ) );
	}

	@Test
	void noSealIsActiveOncePhaseTwoBegins() {
		for (int i = 0; i < CageRules.SEAL_COUNT; i++) assertFalse( CageRules.sealActive( i, i, true ) );
	}

	@Test
	void sealsStillStandingAfterBreaks() {
		assertArrayEquals( new int[]{ 0, 1, 2 }, CageRules.sealsStanding( 0, false, true ) );
		assertArrayEquals( new int[]{ 1, 2 }, CageRules.sealsStanding( 1, false, true ) );
		assertArrayEquals( new int[]{ 2 }, CageRules.sealsStanding( 2, false, true ) );
		assertArrayEquals( new int[0], CageRules.sealsStanding( 3, false, true ) );
	}

	@Test
	void noSealsStandInPhaseTwoOrAfterHerDeath() {
		assertArrayEquals( new int[0], CageRules.sealsStanding( 0, true, true ) );
		assertArrayEquals( new int[0], CageRules.sealsStanding( 0, false, false ) );
	}

	@Test
	void missingSealsAreTheStandingOnesNotPresent() {
		assertArrayEquals( new int[]{ 1, 2 }, CageRules.missingSeals( 0, false, true, new boolean[]{ true, false, false } ) );
		assertArrayEquals( new int[0], CageRules.missingSeals( 1, false, true, new boolean[]{ false, true, true } ),
				"a broken seal is not missing, it is gone" );
		assertArrayEquals( new int[]{ 2 }, CageRules.missingSeals( 1, false, true, new boolean[]{ false, true, false } ) );
	}

	@Test
	void noMissingSealsInPhaseTwoOrAfterHerDeath() {
		assertArrayEquals( new int[0], CageRules.missingSeals( 0, true, true, new boolean[3] ) );
		assertArrayEquals( new int[0], CageRules.missingSeals( 0, false, false, new boolean[3] ) );
	}

	@Test
	void cageBarSitsBesideHerTowardItsSeal() {
		int width = 15;
		assertEquals( 7 * width + 7, CageRules.barCell( 8 * width + 7, 4 * width + 7, width ), "north seal: the bar is north of her" );
		assertEquals( 8 * width + 8, CageRules.barCell( 8 * width + 7, 8 * width + 11, width ), "east seal" );
		assertEquals( 8 * width + 6, CageRules.barCell( 8 * width + 7, 8 * width + 3, width ), "west seal" );
		assertEquals( 7 * width + 8, CageRules.barCell( 8 * width + 7, 4 * width + 12, width ), "a diagonal seal gives a diagonal bar" );
	}

	@Test
	void lastSealBreakReachesHalfHealth() {
		int hp = MotherRules.HP;
		for (int i = 0; i < CageRules.SEAL_COUNT; i++) hp -= MotherRules.phaseOneDamage( CageRules.sealDamage( 400 ), hp, MotherRules.HP );
		assertEquals( MotherRules.phaseTwoHp( MotherRules.HP ), hp );
	}

	@Test
	void lashesTakenAreCountedFromHerHealth() {
		assertEquals( 0, CageRules.lashesTaken( 70, 70 ) );
		assertEquals( 1, CageRules.lashesTaken( 58, 70 ) );
		assertEquals( 2, CageRules.lashesTaken( 46, 70 ) );
		assertEquals( 3, CageRules.lashesTaken( 35, 70 ) );
		assertEquals( 1, CageRules.lashesTaken( 60, 70 ), "a little above the second chunk: one lash felt" );
	}

	@Test
	void brokenSealNeverReturnsAfterAReloadMidBreak() {
		//the seal broke and she was lashed (58), but the light index had not moved on when the game was saved
		int effective = Math.max( 0, CageRules.lashesTaken( 58, 70 ) );
		assertArrayEquals( new int[0], CageRules.missingSeals( effective, false, true, new boolean[]{ false, true, true } ) );
		assertArrayEquals( new int[]{ 1, 2 }, CageRules.sealsStanding( effective, false, true ) );
	}

	@Test
	void onlyTheSealsAfterTheLitOneBlockTheHero() {
		int[] spots = { 40, 50, 60 };
		assertArrayEquals( new int[]{ 50, 60 }, CageRules.blockingStands( spots, 0 ) );
		assertArrayEquals( new int[]{ 60 }, CageRules.blockingStands( spots, 1 ) );
		assertArrayEquals( new int[0], CageRules.blockingStands( spots, 2 ) );
	}

	@Test
	void safeRouteNeverRunsThroughAStandingSeal() {
		int w = 7, h = 5;
		boolean[] floor = new boolean[w * h];
		java.util.Arrays.fill( floor, true );
		//a one-cell-wide corridor on row 2 with a standing seal in the middle, the target at its end
		for (int x = 0; x < w; x++) {
			for (int y = 0; y < h; y++) floor[y * w + x] = y == 2;
		}
		int seal = 2 * w + 3;
		for (int c : CageRules.blockingStands( new int[]{ 2 * w + 6, seal }, 0 )) floor[c] = false;
		assertFalse( PoolRules.dryRoute( floor, w, 2 * w, 2 * w + 5 ), "the seal shuts the corridor: no route may pass it" );
	}

	// ---- the beam's use ----

	//inArena, rootedOnCurse, helpless (rooted, paralysed or held), blind, phaseTwo, nearSeal, frontBeam, areaBeam, ready
	private static CageRules.Use pick( boolean inArena, boolean rootedOnCurse, boolean helpless, boolean blind, boolean phaseTwo,
			boolean nearSeal, boolean front, boolean area, boolean ready ) {
		return CageRules.chooseUse( inArena, rootedOnCurse, helpless, blind, phaseTwo, nearSeal, front, area, ready );
	}

	@Test
	void heldOnACurseTileDrawsTheBeamWhenReady() {
		assertEquals( CageRules.Use.HELD, pick( true, true, true, false, false, false, false, false, true ) );
	}

	@Test
	void noBeamWhenNotReady() {
		assertEquals( CageRules.Use.NONE, pick( true, true, true, false, false, false, true, true, false ) );
		assertEquals( CageRules.Use.NONE, pick( true, false, false, false, false, false, true, false, false ) );
		assertEquals( CageRules.Use.NONE, pick( true, false, false, false, false, true, false, true, false ) );
	}

	@Test
	void noBeamOutsideTheArena() {
		assertEquals( CageRules.Use.NONE, pick( false, true, true, false, false, false, true, true, true ) );
		assertEquals( CageRules.Use.NONE, pick( false, false, false, false, false, false, true, false, true ) );
		assertEquals( CageRules.Use.NONE, pick( false, false, false, false, false, true, false, true, true ) );
	}

	@Test
	void noBeamInPhaseTwo() {
		assertEquals( CageRules.Use.NONE, pick( true, true, true, false, true, true, true, true, true ) );
		assertEquals( CageRules.Use.NONE, pick( true, false, false, false, true, false, true, false, true ) );
	}

	@Test
	void noTellAtABlindHero() {
		assertEquals( CageRules.Use.NONE, pick( true, true, true, true, false, false, true, true, true ), "they could not see the warning" );
		assertEquals( CageRules.Use.NONE, pick( true, false, false, true, false, false, true, false, true ) );
		assertEquals( CageRules.Use.NONE, pick( true, false, false, true, false, true, false, true, true ) );
	}

	@Test
	void aRootedHeroOffACurseTileDrawsNothing() {
		assertEquals( CageRules.Use.NONE, pick( true, false, true, false, false, false, true, true, true ) );
		assertEquals( CageRules.Use.NONE, pick( true, false, true, false, false, true, true, true, true ) );
	}

	@Test
	void theBlockingBeamFallsAhead() {
		assertEquals( CageRules.Use.BLOCK, pick( true, false, false, false, false, false, true, false, true ) );
	}

	@Test
	void noBlockingBeamAtTheSealOrWithoutALineOfWalk() {
		assertEquals( CageRules.Use.NONE, pick( true, false, false, false, false, true, true, false, true ), "beside the seal: no block" );
		assertEquals( CageRules.Use.NONE, pick( true, false, false, false, false, false, false, false, true ), "no front cell is clear" );
	}

	@Test
	void theAreaBeamFallsBesideTheSealOnlyWithASafeTile() {
		assertEquals( CageRules.Use.AREA, pick( true, false, false, false, false, true, false, true, true ) );
		assertEquals( CageRules.Use.NONE, pick( true, false, false, false, false, true, true, false, true ), "no clean safe tile: no beam" );
	}

	@Test
	void noBlockingOrAreaBeamAtAHelplessHero() {
		for (boolean near : new boolean[]{ false, true }) {
			assertEquals( CageRules.Use.NONE, pick( true, false, true, false, false, near, true, true, true ),
					"rooted, paralysed or held, near the seal: " + near );
		}
	}

	@Test
	void heldBeatsAreaBeatsBlock() {
		assertEquals( CageRules.Use.HELD, pick( true, true, true, false, false, true, true, true, true ), "held beats area" );
		assertEquals( CageRules.Use.AREA, pick( true, false, false, false, false, true, true, true, true ), "area beats block" );
	}

	@Test
	void heldBeamCannotChainWithinOneRoot() {
		assertTrue( CageRules.BEAM_COOLDOWN > PoolRules.GRIP_ROOT_TURNS + 1 );
	}

	@Test
	void beamNumbersAreTheApprovedOnes() {
		assertEquals( 3, CageRules.BEAM_DAMAGE );
		assertEquals( 1, CageRules.BEAM_BLIND_TURNS );
		assertEquals( 4, CageRules.BEAM_COOLDOWN );
		assertEquals( CageRules.BEAM_COOLDOWN, CageRules.BREAK_GRACE );
		assertEquals( 3, CageRules.AREA_RADIUS );
		assertEquals( PoolRules.FIRST_CURSE_FLASH_TURNS, CageRules.FIRST_BEAM_DELAY );
	}

	// ---- the blocking beam ----

	private static boolean[] floorRow( int y ) {
		boolean[] floor = new boolean[W * H];
		for (int x = 0; x < W; x++) floor[cell( x, y )] = true;
		return floor;
	}

	private static boolean[] floorAll() {
		boolean[] floor = new boolean[W * H];
		java.util.Arrays.fill( floor, true );
		return floor;
	}

	@Test
	void frontCellIsTheFirstStepTowardTheSeal() {
		int[] fronts = CageRules.frontCandidates( cell( 3, 5 ), cell( 9, 5 ), floorRow( 5 ), W, new java.util.Random( 1 ) );
		assertEquals( cell( 4, 5 ), fronts[0] );
	}

	@Test
	void frontCellIgnoresHiddenCurse() {
		//the route is over the bare floor handed in: a curse tile is never part of the input, so it can never shape the answer
		boolean[] bare = floorRow( 5 );
		int[] fronts = CageRules.frontCandidates( cell( 3, 5 ), cell( 9, 5 ), bare, W, new java.util.Random( 2 ) );
		assertEquals( cell( 4, 5 ), fronts[0], "straight on even if the cell ahead is cursed" );
	}

	@Test
	void frontCellPicksAmongEqualSteps() {
		java.util.Set<Integer> firsts = new java.util.HashSet<>();
		for (long seed = 0; seed < 60; seed++) {
			int[] fronts = CageRules.frontCandidates( cell( 3, 5 ), cell( 9, 5 ), floorAll(), W, new java.util.Random( seed ) );
			firsts.add( fronts[0] );
		}
		assertEquals( new java.util.HashSet<>( java.util.Arrays.asList( cell( 4, 4 ), cell( 4, 5 ), cell( 4, 6 ) ) ), firsts,
				"every equally near step turns up, and nothing farther" );
	}

	@Test
	void sameSeedSameFrontCell() {
		assertArrayEquals( CageRules.frontCandidates( cell( 3, 5 ), cell( 9, 5 ), floorAll(), W, new java.util.Random( 5 ) ),
				CageRules.frontCandidates( cell( 3, 5 ), cell( 9, 5 ), floorAll(), W, new java.util.Random( 5 ) ) );
	}

	@Test
	void noFrontCellWhenAlreadyAtTheSeal() {
		assertEquals( 0, CageRules.frontCandidates( cell( 8, 5 ), cell( 9, 5 ), floorAll(), W, new java.util.Random( 1 ) ).length,
				"beside the seal" );
		assertEquals( 0, CageRules.frontCandidates( cell( 9, 5 ), cell( 9, 5 ), floorAll(), W, new java.util.Random( 1 ) ).length );
	}

	@Test
	void noFrontCellWhenTheSealCannotBeReached() {
		boolean[] floor = floorAll();
		for (int y = 0; y < H; y++) floor[cell( 6, y )] = false;
		assertEquals( 0, CageRules.frontCandidates( cell( 3, 5 ), cell( 9, 5 ), floor, W, new java.util.Random( 1 ) ).length );
	}

	@Test
	void blockingBeamNeverCoversTheHeroTile() {
		int her = cell( 2, 2 ), hero = cell( 6, 2 );
		int[] path = CageRules.blockPath( her, hero, new int[]{ cell( 5, 2 ), cell( 5, 3 ) }, W, H, open() );
		assertFalse( contains( path, hero ) );
		assertTrue( contains( path, cell( 5, 3 ) ), "the straight line ran through them, so the next front cell is used" );
	}

	@Test
	void blockingBeamCrossesTheWayForward() {
		int her = cell( 2, 2 ), hero = cell( 4, 3 ), seal = cell( 9, 6 );
		for (long seed = 0; seed < 40; seed++) {
			int[] fronts = CageRules.frontCandidates( hero, seal, floorAll(), W, new java.util.Random( seed ) );
			int[] path = CageRules.blockPath( her, hero, fronts, W, H, open() );
			assertTrue( path.length > 0, "seed " + seed );
			assertFalse( contains( path, hero ), "seed " + seed );
			boolean ahead = false;
			for (int c : path) {
				boolean beside = Math.max( Math.abs( c % W - 4 ), Math.abs( c / W - 3 ) ) == 1;
				boolean closer = Math.max( Math.abs( c % W - 9 ), Math.abs( c / W - 6 ) ) < Math.max( Math.abs( 4 - 9 ), Math.abs( 3 - 6 ) );
				ahead |= beside && closer;
			}
			assertTrue( ahead, "the line crosses a cell next to him on his way to the seal, seed " + seed );
		}
	}

	@Test
	void aHeroWhoStepsSlowlyGetsNoAreaBeam() {
		assertTrue( CageRules.warningFits( 1f ) );
		assertTrue( CageRules.warningFits( 3f ) );
		assertFalse( CageRules.warningFits( 3.5f ), "a step of more than three turns cannot reach the safe tile in time" );
		assertFalse( CageRules.warningFits( 5f ) );
	}

	@Test
	void noBlockingBeamWhenEveryLineHitsTheHero() {
		int[] path = CageRules.blockPath( cell( 2, 2 ), cell( 6, 2 ), new int[]{ cell( 5, 2 ) }, W, H, open() );
		assertEquals( 0, path.length );
		assertEquals( 0, CageRules.blockPath( cell( 2, 2 ), cell( 6, 2 ), new int[0], W, H, open() ).length );
	}

	@Test
	void blockingBeamNeverIncludesHerOwnCell() {
		int her = cell( 2, 2 );
		assertFalse( contains( CageRules.blockPath( her, cell( 8, 8 ), new int[]{ cell( 4, 4 ) }, W, H, open() ), her ) );
	}

	// ---- the seal defence ----

	private static boolean[] stoneAll() {
		return floorAll();
	}

	@Test
	void safeTileIsAStoneNeighbour() {
		int hero = cell( 5, 5 );
		for (long seed = 0; seed < 40; seed++) {
			int safe = CageRules.safeTile( hero, stoneAll(), new boolean[W * H], new boolean[W * H], -1, -1, W, H, new java.util.Random( seed ) );
			assertEquals( 1, Math.max( Math.abs( safe % W - 5 ), Math.abs( safe / W - 5 ) ) );
		}
	}

	@Test
	void safeTileIsNeverACurseTile() {
		int hero = cell( 5, 5 );
		boolean[] cursed = new boolean[W * H];
		for (int dy = -1; dy <= 1; dy++) for (int dx = -1; dx <= 1; dx++) cursed[cell( 5 + dx, 5 + dy )] = true;
		cursed[cell( 6, 6 )] = false;
		for (long seed = 0; seed < 30; seed++) {
			assertEquals( cell( 6, 6 ), CageRules.safeTile( hero, stoneAll(), cursed, new boolean[W * H], -1, -1, W, H, new java.util.Random( seed ) ) );
		}
	}

	@Test
	void safeTileIsNeverTheSealOrHerCellOrOccupied() {
		int hero = cell( 5, 5 );
		boolean[] occupied = new boolean[W * H];
		occupied[cell( 6, 5 )] = true;
		for (long seed = 0; seed < 60; seed++) {
			int safe = CageRules.safeTile( hero, stoneAll(), new boolean[W * H], occupied, cell( 5, 4 ), cell( 4, 5 ), W, H,
					new java.util.Random( seed ) );
			assertTrue( safe != cell( 6, 5 ) && safe != cell( 5, 4 ) && safe != cell( 4, 5 ) && safe >= 0, "seed " + seed );
		}
	}

	@Test
	void safeTileMustBeStone() {
		boolean[] stone = new boolean[W * H];
		stone[cell( 4, 4 )] = true;
		assertEquals( cell( 4, 4 ), CageRules.safeTile( cell( 5, 5 ), stone, new boolean[W * H], new boolean[W * H], -1, -1, W, H,
				new java.util.Random( 3 ) ) );
	}

	@Test
	void noSafeTileMeansNoAreaBeam() {
		int safe = CageRules.safeTile( cell( 5, 5 ), new boolean[W * H], new boolean[W * H], new boolean[W * H], -1, -1, W, H,
				new java.util.Random( 3 ) );
		assertEquals( -1, safe );
		assertEquals( CageRules.Use.NONE, pick( true, false, false, false, false, true, false, safe >= 0, true ) );
	}

	@Test
	void areaAlwaysCoversTheHeroTile() {
		for (long seed = 0; seed < 40; seed++) {
			int[] cells = CageRules.area( cell( 5, 5 ), cell( 6, 6 ), stoneAll(), W, H, CageRules.AREA_RADIUS, new java.util.Random( seed ) );
			assertTrue( contains( cells, cell( 5, 5 ) ) );
		}
	}

	@Test
	void areaAlwaysCoversEveryNeighbourButTheSafeOne() {
		for (long seed = 0; seed < 40; seed++) {
			int[] cells = CageRules.area( cell( 5, 5 ), cell( 6, 6 ), stoneAll(), W, H, CageRules.AREA_RADIUS, new java.util.Random( seed ) );
			for (int dy = -1; dy <= 1; dy++) {
				for (int dx = -1; dx <= 1; dx++) {
					int c = cell( 5 + dx, 5 + dy );
					assertEquals( c != cell( 6, 6 ), contains( cells, c ), "seed " + seed + " cell " + dx + "," + dy );
				}
			}
		}
	}

	@Test
	void areaNeverCoversTheSafeTile() {
		for (long seed = 0; seed < 40; seed++) {
			assertFalse( contains( CageRules.area( cell( 5, 5 ), cell( 4, 5 ), stoneAll(), W, H, CageRules.AREA_RADIUS, new java.util.Random( seed ) ),
					cell( 4, 5 ) ) );
		}
	}

	@Test
	void areaStaysInsideItsBoxAndOnStone() {
		boolean[] stone = stoneAll();
		stone[cell( 6, 4 )] = false;
		for (long seed = 0; seed < 40; seed++) {
			for (int c : CageRules.area( cell( 5, 5 ), cell( 6, 6 ), stone, W, H, CageRules.AREA_RADIUS, new java.util.Random( seed ) )) {
				assertTrue( Math.max( Math.abs( c % W - 5 ), Math.abs( c / W - 5 ) ) <= CageRules.AREA_RADIUS );
				assertTrue( c != cell( 6, 4 ), "only stone" );
			}
		}
	}

	@Test
	void areaThinsOutWithDistance() {
		int near = 0, far = 0;
		for (long seed = 0; seed < 200; seed++) {
			int[] cells = CageRules.area( cell( 5, 5 ), cell( 6, 6 ), stoneAll(), W, H, CageRules.AREA_RADIUS, new java.util.Random( seed ) );
			if (contains( cells, cell( 7, 5 ) )) near++;
			if (contains( cells, cell( 8, 5 ) )) far++;
		}
		assertTrue( near > far, "distance 2 is covered more often than distance 3" );
		assertTrue( far > 0 && near < 200, "and neither always nor never" );
	}

	@Test
	void sameSeedSameArea() {
		assertArrayEquals( CageRules.area( cell( 5, 5 ), cell( 6, 6 ), stoneAll(), W, H, CageRules.AREA_RADIUS, new java.util.Random( 9 ) ),
				CageRules.area( cell( 5, 5 ), cell( 6, 6 ), stoneAll(), W, H, CageRules.AREA_RADIUS, new java.util.Random( 9 ) ) );
	}

	// ---- the ray ----

	private static boolean[] open() {
		return new boolean[W * H];
	}

	@Test
	void rayPassesThroughItsAimCell() {
		int[] path = CageRules.ray( cell( 2, 2 ), cell( 4, 2 ), W, H, open() );
		assertTrue( contains( path, cell( 3, 2 ) ) );
		assertTrue( contains( path, cell( 4, 2 ) ), "the aim cell itself" );
		assertTrue( contains( path, cell( 5, 2 ) ), "and on beyond it" );
	}

	@Test
	void rayStopsAtTheFirstWall() {
		boolean[] stops = open();
		stops[cell( 6, 2 )] = true;
		int[] path = CageRules.ray( cell( 2, 2 ), cell( 4, 2 ), W, H, stops );
		assertArrayEquals( new int[]{ cell( 3, 2 ), cell( 4, 2 ), cell( 5, 2 ) }, path, "the wall itself is not lit" );
	}

	@Test
	void rayNeverIncludesItsSource() {
		int[] path = CageRules.ray( cell( 2, 2 ), cell( 5, 5 ), W, H, open() );
		assertFalse( contains( path, cell( 2, 2 ) ) );
	}

	@Test
	void rayRunsToTheEdgeOfTheMap() {
		int[] path = CageRules.ray( cell( 2, 2 ), cell( 4, 2 ), W, H, open() );
		assertEquals( cell( W - 1, 2 ), path[path.length - 1] );
		assertEquals( W - 1 - 2, path.length );
	}

	@Test
	void straightAndDiagonalRaysAreExact() {
		assertArrayEquals( new int[]{ cell( 2, 3 ), cell( 2, 4 ), cell( 2, 5 ), cell( 2, 6 ), cell( 2, 7 ), cell( 2, 8 ), cell( 2, 9 ) },
				CageRules.ray( cell( 2, 2 ), cell( 2, 3 ), W, H, open() ) );
		assertArrayEquals( new int[]{ cell( 1, 2 ), cell( 0, 2 ) }, CageRules.ray( cell( 2, 2 ), cell( 1, 2 ), W, H, open() ) );
		assertArrayEquals( new int[]{ cell( 3, 3 ), cell( 4, 4 ), cell( 5, 5 ), cell( 6, 6 ), cell( 7, 7 ), cell( 8, 8 ), cell( 9, 9 ) },
				CageRules.ray( cell( 2, 2 ), cell( 3, 3 ), W, H, open() ) );
	}

	@Test
	void rayAtItsOwnSourceIsEmpty() {
		assertEquals( 0, CageRules.ray( cell( 2, 2 ), cell( 2, 2 ), W, H, open() ).length );
	}

	@Test
	void rayDoesNotWrapAroundTheRowEnd() {
		int[] path = CageRules.ray( cell( W - 2, 2 ), cell( W - 1, 2 ), W, H, open() );
		assertArrayEquals( new int[]{ cell( W - 1, 2 ) }, path );
	}

	private static boolean contains( int[] cells, int cell ) {
		for (int c : cells) if (c == cell) return true;
		return false;
	}
}
