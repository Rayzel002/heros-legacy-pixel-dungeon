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

import org.junit.jupiter.api.Test;

class SanctuaryRulesTest {

	@Test
	void branchesTwoToEightAtDepthZeroAreTheSanctuary() {
		assertFalse( SanctuaryRules.isSanctuary( 0, 0 ) );
		assertFalse( SanctuaryRules.isSanctuary( 0, 1 ) );
		for (int branch = 2; branch <= 8; branch++) {
			assertTrue( SanctuaryRules.isSanctuary( 0, branch ), "branch " + branch );
		}
		assertFalse( SanctuaryRules.isSanctuary( 0, 9 ) );
		assertFalse( SanctuaryRules.isSanctuary( 3, 2 ) );
	}

	@Test
	void onlyBranchTwoIsTheHub() {
		assertTrue( SanctuaryRules.isHub( 0, 2 ) );
		assertFalse( SanctuaryRules.isHub( 0, 3 ) );
		assertFalse( SanctuaryRules.isHub( 1, 2 ) );
	}

	@Test
	void lairAndBranchRoundTrip() {
		for (int lair = 0; lair < SanctuaryRules.LAIRS; lair++) {
			int branch = SanctuaryRules.branchOf( lair );

			assertEquals( lair, SanctuaryRules.lairOf( 0, branch ) );
		}
		assertEquals( 3, SanctuaryRules.branchOf( 0 ) );
		assertEquals( 8, SanctuaryRules.branchOf( 5 ) );
	}

	@Test
	void hubAndOtherLevelsAreNoLair() {
		assertEquals( -1, SanctuaryRules.lairOf( 0, 2 ) );
		assertEquals( -1, SanctuaryRules.lairOf( 0, 0 ) );
		assertEquals( -1, SanctuaryRules.lairOf( 0, 9 ) );
		assertEquals( -1, SanctuaryRules.lairOf( 4, 3 ) );
	}

	@Test
	void gateLeadsToTheSanctuaryOnlyWithoutACore() {
		assertTrue( SanctuaryRules.gateLeadsToSanctuary( false, false ) );
		assertFalse( SanctuaryRules.gateLeadsToSanctuary( true, false ) );
	}

	@Test
	void gateLeadsToRegionsOnceTheSanctuaryIsDone() {
		assertFalse( SanctuaryRules.gateLeadsToSanctuary( false, true ) );
		assertFalse( SanctuaryRules.gateLeadsToSanctuary( true, true ) );
	}

	@Test
	void everyLairIsOpenUntilABeastDies() {
		for (int lair = 0; lair < SanctuaryRules.LAIRS; lair++) {
			assertTrue( SanctuaryRules.lairOpen( lair, -1 ) );
		}
	}

	@Test
	void afterAKillOnlyThatLairStaysOpen() {
		assertTrue( SanctuaryRules.lairOpen( 3, 3 ) );
		assertFalse( SanctuaryRules.lairOpen( 2, 3 ) );
		assertFalse( SanctuaryRules.lairOpen( 4, 3 ) );
	}

	@Test
	void aLairNumberOutOfRangeIsNeverOpen() {
		assertFalse( SanctuaryRules.lairOpen( -1, -1 ) );
		assertFalse( SanctuaryRules.lairOpen( 6, -1 ) );
	}

	@Test
	void deathResetsTheSanctuaryOnlyWithoutACore() {
		assertTrue( SanctuaryRules.resetsOnDeath( false ) );
		assertFalse( SanctuaryRules.resetsOnDeath( true ) );
	}

	@Test
	void resetForgetsBranchesTwoToEight() {
		assertArrayEquals( new int[]{ 2000, 3000, 4000, 5000, 6000, 7000, 8000 }, SanctuaryRules.sanctuaryKeys() );
	}

	@Test
	void aHeroComingHomeByPortalStandsOnTheArrivalCellBesideTheKeeper() {
		assertEquals( 77, SanctuaryRules.portalArrival( true, 12, 77 ) );
		assertEquals( 12, SanctuaryRules.portalArrival( false, 12, 77 ) );
	}

	@Test
	void aHeroLoadedIntoARebuiltHubLandsOnTheArrivalCell() {
		//an old hub's saved cell (here beyond the new, smaller map) means nothing after the rebuild
		assertEquals( 200, SanctuaryRules.rebuiltArrival( 2000, true, true, 200 ) );
		assertEquals( 200, SanctuaryRules.rebuiltArrival( 5, true, true, 200 ) );
		//coming back from a lair keeps the gate spot; an untouched hub keeps the hero where they are
		assertEquals( 5, SanctuaryRules.rebuiltArrival( 5, true, false, 200 ) );
		assertEquals( 5, SanctuaryRules.rebuiltArrival( 5, false, true, 200 ) );
	}

	@Test
	void hubArrivalPutsTheHeroAtTheLastGate() {
		assertEquals( 77, SanctuaryRules.hubArrival( 10, 10, 4, 77 ) );
		assertEquals( 10, SanctuaryRules.hubArrival( 10, 10, -1, 77 ) );
		assertEquals( 55, SanctuaryRules.hubArrival( 55, 10, 4, 77 ) );
	}

	@Test
	void comingInFromTheTownStepsOffTheStairsOntoTheArrivalCell() {
		assertEquals( 200, SanctuaryRules.fromEntrance( 211, 211, 200 ) );
		assertEquals( 55, SanctuaryRules.fromEntrance( 55, 211, 200 ) );
	}

	@Test
	void dropCellsAreTheNearestFreeCellsAndDistinct() {
		boolean[] free = new boolean[5 * 5];
		java.util.Arrays.fill( free, true );
		free[12] = false;

		int[] cells = SanctuaryRules.dropCells( 12, 5, free, 2 );

		assertEquals( 2, cells.length );
		assertNotEquals( cells[0], cells[1] );
		for (int cell : cells) {
			assertTrue( free[cell] );
			assertEquals( 1, Math.max( Math.abs( cell % 5 - 2 ), Math.abs( cell / 5 - 2 ) ) );
		}
	}

	@Test
	void dropCellsUseTheOriginWhenItIsFree() {
		boolean[] free = new boolean[9];
		java.util.Arrays.fill( free, true );

		assertEquals( 4, SanctuaryRules.dropCells( 4, 3, free, 2 )[0] );
	}

	@Test
	void dropCellsGiveFewerWhenTheFloorIsFull() {
		boolean[] free = new boolean[9];
		free[0] = true;

		assertEquals( 1, SanctuaryRules.dropCells( 4, 3, free, 2 ).length );
	}

	@Test
	void noExpInHub() {
		assertFalse( SanctuaryRules.grantsExp( 0, SanctuaryRules.HUB_BRANCH ) );
	}

	@Test
	void noExpInLairs() {
		for (int lair = 0; lair < SanctuaryRules.LAIRS; lair++) {
			assertFalse( SanctuaryRules.grantsExp( 0, SanctuaryRules.FIRST_LAIR_BRANCH + lair ), "lair " + lair );
		}
	}

	@Test
	void expInTownAndRegions() {
		assertTrue( SanctuaryRules.grantsExp( 0, 0 ), "the town" );
		assertTrue( SanctuaryRules.grantsExp( 0, 1 ), "Shattered's own side branch" );
		assertTrue( SanctuaryRules.grantsExp( 1, 0 ) );
		assertTrue( SanctuaryRules.grantsExp( 4, 0 ) );
		assertTrue( SanctuaryRules.grantsExp( 3, SanctuaryRules.HUB_BRANCH ), "a deep floor on the same branch number" );
	}

	@Test
	void sanctuaryMobsDropNoLoot() {
		assertFalse( SanctuaryRules.dropsLoot( 0, 3 ) );
		assertFalse( SanctuaryRules.dropsLoot( 0, 2 ) );
		assertTrue( SanctuaryRules.dropsLoot( 4, 0 ) );
		assertTrue( SanctuaryRules.dropsLoot( 0, 0 ) );
	}

	@Test
	void quarryDoorOpensOnTheLastBeetleOnly() {
		assertTrue( SanctuaryRules.opensQuarryDoor( 0, true, 0, true ) );
		assertFalse( SanctuaryRules.opensQuarryDoor( 0, true, 1, true ) );
		assertFalse( SanctuaryRules.opensQuarryDoor( 0, false, 0, true ) );
	}

	@Test
	void noOpeningWhenTheDoorIsAlreadyOpen() {
		assertFalse( SanctuaryRules.opensQuarryDoor( 0, true, 0, false ) );
	}

	private static int cell( int x, int y ) {
		return y * SanctuaryLayout.lairWidth( 0 ) + x;
	}

	@Test
	void theQuarryBeastStaysDormantUntilTheHeroIsInsideItsRoom() {
		assertTrue( SanctuaryRules.beastStaysDormant( 0, cell( 7, 19 ), true ) );
		assertTrue( SanctuaryRules.beastStaysDormant( 0, cell( 7, 14 ), true ), "the doorway is not inside" );
		assertTrue( SanctuaryRules.beastStaysDormant( 0, cell( 7, 15 ), true ) );
		assertFalse( SanctuaryRules.beastStaysDormant( 0, cell( 7, 13 ), true ) );
		assertFalse( SanctuaryRules.beastStaysDormant( 0, SanctuaryLayout.beastCell( 0 ), true ) );
	}

	@Test
	void anAwakeBeastIsNeverHeldDormant() {
		assertFalse( SanctuaryRules.beastStaysDormant( 0, cell( 7, 19 ), false ) );
	}

	@Test
	void otherLairsAndNoHeroAreNotHeldDormant() {
		assertFalse( SanctuaryRules.beastStaysDormant( 1, 5, true ) );
		assertFalse( SanctuaryRules.beastStaysDormant( 0, -1, true ) );
	}

	@Test
	void noOpeningInOtherLairs() {
		for (int lair = -1; lair < SanctuaryRules.LAIRS; lair++) {
			if (lair == 0) continue;
			assertFalse( SanctuaryRules.opensQuarryDoor( lair, true, 0, true ), "lair " + lair );
		}
	}

	@Test
	void anOldQuarryWithoutTheBarbarianGetsHimAndNoOtherLairDoes() {
		assertTrue( SanctuaryRules.needsBarbarian( 0, false ) );
		assertFalse( SanctuaryRules.needsBarbarian( 0, true ) );
		for (int lair = 1; lair < SanctuaryRules.LAIRS; lair++) {
			assertFalse( SanctuaryRules.needsBarbarian( lair, false ), "lair " + lair );
		}
	}

	@Test
	void broodDoorOpensOnTheLastLampreyInLairOneOnly() {
		assertTrue( SanctuaryRules.opensBroodDoor( 1, true, 0, true ) );
		assertFalse( SanctuaryRules.opensBroodDoor( 1, true, 1, true ), "another brood Lamprey still lives" );
		assertFalse( SanctuaryRules.opensBroodDoor( 1, false, 0, true ), "a sewer lamprey or the Mother does not count" );
		assertFalse( SanctuaryRules.opensBroodDoor( 1, true, 0, false ), "the door is already open" );
		for (int lair : new int[]{ 0, 2, 3, 4, 5 }) {
			assertFalse( SanctuaryRules.opensBroodDoor( lair, true, 0, true ), "lair " + lair );
		}
		//and the beetles' rule still belongs to lair 0
		assertFalse( SanctuaryRules.opensQuarryDoor( 1, true, 0, true ) );
	}

	@Test
	void shoreOpensTheBroodDoorInLairOneOnly() {
		int door = SanctuaryLayout.lockedDoorCell( 1 );
		int w = SanctuaryLayout.lairWidth( 1 );
		for (int x = 1; x < w - 1; x++) {
			assertTrue( SanctuaryRules.opensOnShore( 1, door + w - 7 + x, true ), "far shore column " + x );
		}
		assertFalse( SanctuaryRules.opensOnShore( 1, door + w - 7 + 3, false ), "the door is already open" );
		assertFalse( SanctuaryRules.opensOnShore( 1, door + 2 * w, true ), "still in the water" );
		assertFalse( SanctuaryRules.opensOnShore( 1, door - w, true ), "inside her room" );
		assertFalse( SanctuaryRules.opensOnShore( 1, -1, true ) );
		for (int lair : new int[]{ 0, 2, 3, 4, 5 }) {
			assertFalse( SanctuaryRules.opensOnShore( lair, door + w, true ), "lair " + lair );
		}
	}

	//A toy nave 15 wide: rows 4-9 are water, ground above (row 3) and below (row 10).
	private static final int TW = 15;

	private static int[] row( int y, int from, int to ) {
		int[] cells = new int[to - from + 1];
		for (int i = 0; i < cells.length; i++) cells[i] = y * TW + from + i;
		return cells;
	}

	private static boolean touches( int[] ground, int cell ) {
		for (int g : ground) {
			if (Math.max( Math.abs( g % TW - cell % TW ), Math.abs( g / TW - cell / TW ) ) == 1) return true;
		}
		return false;
	}

	@Test
	void causewayClimbsFromTheStartGroundToTheEndGround() {
		int[] start = row( 10, 1, 13 ), end = row( 3, 5, 8 );
		for (long seed = 0; seed < 100; seed++) {
			int[] path = SanctuaryRules.causeway( TW, 4, 9, start, end, new boolean[TW * 14], new java.util.Random( seed ) );
			assertTrue( path.length >= 6 && path.length <= 10, "length " + path.length );
			assertEquals( 9, path[0] / TW, "starts on the bottom row" );
			assertEquals( 4, path[path.length - 1] / TW, "ends on the top row" );
			assertTrue( touches( start, path[0] ) );
			assertTrue( touches( end, path[path.length - 1] ) );
			for (int i = 0; i < path.length; i++) {
				assertTrue( path[i] % TW >= 1 && path[i] % TW <= TW - 2, "inside the walls" );
				assertTrue( path[i] / TW >= 4 && path[i] / TW <= 9, "inside the rows" );
				if (i > 0) {
					assertTrue( touches( new int[]{ path[i - 1] }, path[i] ), "eight-way steps" );
					assertFalse( touches( start, path[i] ), "only the first cell meets the start ground" );
				}
				if (i < path.length - 1) assertFalse( touches( end, path[i] ), "only the last cell meets the end ground" );
				for (int j = i + 2; j < path.length; j++) {
					assertFalse( touches( new int[]{ path[i] }, path[j] ), "no cell touches a later one but the next" );
				}
			}
		}
	}

	@Test
	void causewayAvoidsBlockedCellsAndSeedsDiffer() {
		int[] start = row( 10, 1, 13 ), end = row( 3, 1, 13 );
		boolean[] blocked = new boolean[TW * 14];
		for (int c : row( 7, 1, 6 )) blocked[c] = true;
		java.util.Set<String> seen = new java.util.HashSet<>();
		for (long seed = 0; seed < 50; seed++) {
			int[] path = SanctuaryRules.causeway( TW, 4, 9, start, end, blocked, new java.util.Random( seed ) );
			for (int c : path) assertFalse( blocked[c], "seed " + seed );
			seen.add( java.util.Arrays.toString( path ) );
		}
		assertTrue( seen.size() > 20 );
	}

	@Test
	void causewayFallsBackToAStraightLineWhenNoWalkFits() {
		//a band one row tall can only hold one cell, never the six a walk needs: the straight line is used
		int[] start = row( 10, 1, 13 ), end = row( 8, 1, 13 );
		int[] path = SanctuaryRules.causeway( TW, 9, 9, start, end, new boolean[TW * 14], new java.util.Random( 1 ) );
		assertEquals( 1, path.length );
		assertEquals( 9, path[0] / TW );
	}

	@Test
	void causewayIsEmptyWhenEveryWayIsBlocked() {
		int[] start = row( 10, 1, 13 ), end = row( 3, 1, 13 );
		boolean[] blocked = new boolean[TW * 14];
		for (int c : row( 6, 1, 13 )) blocked[c] = true;
		assertEquals( 0, SanctuaryRules.causeway( TW, 4, 9, start, end, blocked, new java.util.Random( 1 ) ).length );
	}

	@Test
	void lurkBandIsEveryCellWithinTheRadiusOfThePathButNotThePath() {
		int[] path = { 5 * TW + 7, 4 * TW + 7 };
		boolean[] band = SanctuaryRules.lurkBand( TW, TW * 10, path, 2 );
		for (int c = 0; c < band.length; c++) {
			boolean onPath = c == path[0] || c == path[1];
			int dx = Math.abs( c % TW - 7 );
			int near = Math.min( Math.max( dx, Math.abs( c / TW - 5 ) ), Math.max( dx, Math.abs( c / TW - 4 ) ) );
			assertEquals( !onPath && near <= 2, band[c], "cell " + c % TW + "," + c / TW );
		}
		assertFalse( band[5 * TW + 10], "three columns away is out" );
		assertTrue( band[5 * TW + 9], "two columns away is in" );
	}

	@Test
	void lurkBandStaysInsideTheRowsAndIsEmptyForNoPath() {
		boolean[] edge = SanctuaryRules.lurkBand( TW, TW * 10, new int[]{ 0 }, 2 );
		assertTrue( edge[2 * TW + 2] );
		assertFalse( edge[TW - 1], "no wrap round the row end" );
		assertFalse( edge[TW + TW - 2] );
		assertEquals( 10 * TW, edge.length );
		for (boolean b : SanctuaryRules.lurkBand( TW, TW * 10, new int[0], 2 )) assertFalse( b );
	}

	// ---- debug jumps into a lair ----

	@Test
	void lairArrivalCellIsInRangeAndOnlyTheDeerLairIsRegeneratedOnAJump() {
		for (int lair = 0; lair < SanctuaryRules.LAIRS; lair++) {
			int cell = SanctuaryRules.lairJumpArrival( lair );
			assertTrue( cell >= 0 && cell < SanctuaryLayout.lairWidth( lair ) * SanctuaryLayout.lairHeight( lair ), "lair " + lair );
			assertEquals( lair == 4, SanctuaryRules.lairJumpRebuilds( lair ), "lair " + lair );
		}
	}

	// ---- the Sacred Deer's door (lair 4) opens on approach ----

	@Test
	void theDeerDoorOpensWhenTheHeroReachesTheRowBelowIt() {
		int row = SanctuaryLayout.doorApproachRow( 4 );
		int w = SanctuaryLayout.lairWidth( 4 );
		for (int x = 1; x < w - 1; x++) {
			assertTrue( SanctuaryRules.opensOnApproach( 4, row * w + x, true ), "approach column " + x );
		}
	}

	@Test
	void theDeerDoorStaysShutAwayFromTheApproachRow() {
		int row = SanctuaryLayout.doorApproachRow( 4 );
		int w = SanctuaryLayout.lairWidth( 4 );
		assertFalse( SanctuaryRules.opensOnApproach( 4, ( row + 2 ) * w + 7, true ), "the arrival cell, two rows down" );
		assertFalse( SanctuaryRules.opensOnApproach( 4, ( row - 1 ) * w + 7, true ), "the doorway itself" );
		assertFalse( SanctuaryRules.opensOnApproach( 4, row * w + 7, false ), "already open" );
		assertFalse( SanctuaryRules.opensOnApproach( 4, -1, true ) );
	}

	@Test
	void onlyTheDeerLairOpensOnApproach() {
		for (int lair : new int[]{ -1, 0, 1, 2, 3, 5 }) {
			assertFalse( SanctuaryRules.opensOnApproach( lair, 15 * 15 + 7, true ), "lair " + lair );
		}
	}

	@Test
	void theDeerStaysAsleepUntilTheHeroIsNorthOfTheDoor() {
		int w = SanctuaryLayout.lairWidth( 4 );
		assertTrue( SanctuaryRules.beastStaysDormant( 4, 17 * w + 7, true ), "the arrival cell" );
		assertTrue( SanctuaryRules.beastStaysDormant( 4, 15 * w + 7, true ), "the approach row" );
		assertTrue( SanctuaryRules.beastStaysDormant( 4, 14 * w + 7, true ), "the doorway is not inside" );
		assertFalse( SanctuaryRules.beastStaysDormant( 4, 13 * w + 7, true ), "one step in wakes him" );
	}
}
