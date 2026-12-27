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
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.watabou.utils.Bundle;
import org.junit.jupiter.api.Test;

//The deer's call for new fawns: a clock that runs while fewer than two fawns are alive, a warned wall cell, and a hero who blocks it.
class FawnCallTest {

	private static final int[] CELLS = { 10, 20, 30 };
	private static final int FEW = DeerRules.MAX_FAWNS - 1;

	private static FawnCall.Outcome turn( FawnCall call, int alive ) {
		return call.turn( alive, false, CELLS, 0 );
	}

	//Runs turns until the call is warned; returns how many it took (at most limit + 1, then -1).
	private static int turnsToWarn( FawnCall call, int alive, int limit ) {
		for (int t = 1; t <= limit; t++) if (turn( call, alive ).kind == FawnCall.Kind.WARN) return t;
		return -1;
	}

	@Test
	void clockTicksOnlyBelowMaxFawns() {
		FawnCall full = new FawnCall();
		for (int t = 0; t < 5 * DeerRules.FAWN_CALL_TURNS; t++) assertEquals( FawnCall.Kind.NONE, turn( full, DeerRules.MAX_FAWNS ).kind );
		assertEquals( 0, full.clock(), "two fawns alive: the clock stands still" );

		FawnCall ticking = new FawnCall();
		turn( ticking, FEW );
		assertEquals( 1, ticking.clock() );
	}

	@Test
	void callsEveryFourTurnsAfterShift() {
		int turns = DeerRules.callTurns( true );
		assertEquals( 4, turns );
		assertEquals( DeerRules.FAWN_CALL_TURNS, DeerRules.callTurns( false ) );
		FawnCall call = new FawnCall();

		for (int t = 1; t < turns; t++) assertEquals( FawnCall.Kind.NONE, call.turn( FEW, false, CELLS, 0, turns ).kind, "turn " + t );
		assertEquals( FawnCall.Kind.WARN, call.turn( FEW, false, CELLS, 0, turns ).kind );
		for (int t = 1; t < DeerRules.FAWN_WARN_TURNS; t++) call.turn( FEW, false, CELLS, 0, turns );
		assertEquals( FawnCall.Kind.SPAWN, call.turn( FEW, false, CELLS, 0, turns ).kind );
		//and again four turns later
		for (int t = 1; t < turns; t++) assertEquals( FawnCall.Kind.NONE, call.turn( FEW, false, CELLS, 0, turns ).kind );
		assertEquals( FawnCall.Kind.WARN, call.turn( FEW, false, CELLS, 0, turns ).kind );
		assertEquals( FawnCall.Kind.NONE, call.turn( DeerRules.MAX_FAWNS, false, CELLS, 0, turns ).kind, "max fawns still holds" );
	}

	@Test
	void warnsAtCallTurns() {
		FawnCall call = new FawnCall();

		for (int t = 1; t < DeerRules.FAWN_CALL_TURNS; t++) assertEquals( FawnCall.Kind.NONE, turn( call, FEW ).kind, "turn " + t );
		FawnCall.Outcome warn = turn( call, FEW );

		assertEquals( FawnCall.Kind.WARN, warn.kind );
		assertEquals( CELLS[0], warn.cell );
		assertTrue( call.pending() );
		assertEquals( CELLS[0], call.pendingCell() );
	}

	@Test
	void spawnsAfterWarnTurns() {
		FawnCall call = new FawnCall();
		turnsToWarn( call, FEW, 100 );

		for (int t = 1; t < DeerRules.FAWN_WARN_TURNS; t++) assertEquals( FawnCall.Kind.NONE, turn( call, FEW ).kind, "warn turn " + t );
		FawnCall.Outcome spawn = turn( call, FEW );

		assertEquals( FawnCall.Kind.SPAWN, spawn.kind );
		assertEquals( CELLS[0], spawn.cell );
		assertFalse( call.pending() );
		assertEquals( 0, call.clock(), "a new count starts" );
	}

	@Test
	void heroOnCellBlocksThenRetriesNextTurnAtOtherCell() {
		FawnCall call = new FawnCall();
		turnsToWarn( call, FEW, 100 );
		for (int t = 1; t < DeerRules.FAWN_WARN_TURNS; t++) turn( call, FEW );

		FawnCall.Outcome blocked = call.turn( FEW, true, CELLS, 0 );

		assertEquals( FawnCall.Kind.BLOCKED, blocked.kind );
		assertEquals( CELLS[0], blocked.cell );
		assertFalse( call.pending() );
		assertEquals( DeerRules.FAWN_CALL_TURNS, call.clock(), "the clock stays full" );
		FawnCall.Outcome retry = call.turn( FEW, false, CELLS, 0 );
		assertEquals( FawnCall.Kind.WARN, retry.kind, "next turn he calls again" );
		assertNotEquals( CELLS[0], retry.cell, "at another cell" );
		for (int t = 1; t < DeerRules.FAWN_WARN_TURNS; t++) turn( call, FEW );
		assertEquals( FawnCall.Kind.SPAWN, call.turn( FEW, false, CELLS, 0 ).kind, "and it is not blocked a second time" );
	}

	@Test
	void callCellsWallEdgeFarFromDeerNotLaneNotTaken() {
		GazeArena arena = MirrorPlanTest.arena();
		int w = arena.width;
		boolean[] occupied = new boolean[w * arena.height];
		occupied[1 * w + 4] = true;

		int[] cells = FawnCall.candidates( arena, occupied );

		assertTrue( cells.length > 20 );
		java.util.Set<Integer> lane = new java.util.HashSet<>();
		for (int c : SanctuaryLayout.doorLane( DeerRules.LAIR )) lane.add( c );
		for (int c : cells) {
			assertTrue( arena.inRoom[c] && !arena.solid[c], "open floor of his room" );
			boolean wall = arena.solid[c - 1] || arena.solid[c + 1] || arena.solid[c - w] || arena.solid[c + w];
			assertTrue( wall, "next to a wall: " + c % w + "," + c / w );
			int far = Math.max( Math.abs( c % w - arena.deer % w ), Math.abs( c / w - arena.deer / w ) );
			assertTrue( far >= DeerRules.FAWN_CALL_MIN_DEER_DIST );
			assertFalse( lane.contains( c ) );
			assertFalse( occupied[c] );
		}
		int[] sorted = cells.clone();
		java.util.Arrays.sort( sorted );
		assertTrue( java.util.Arrays.binarySearch( sorted, 1 * w + 5 ) >= 0, "(5,1) is wall-edge floor" );
		assertTrue( java.util.Arrays.binarySearch( sorted, 1 * w + 4 ) < 0, "(4,1) is taken" );
		assertTrue( java.util.Arrays.binarySearch( sorted, 7 * w + 7 ) < 0, "not under the deer" );
	}

	@Test
	void altarIsNeverACallCell() {
		GazeArena arena = MirrorPlanTest.arena();
		int altar = SanctuaryLayout.flameCell( DeerRules.LAIR );
		assertTrue( altar >= 0 );

		for (int c : FawnCall.candidates( arena, new boolean[arena.width * arena.height] )) assertTrue( c != altar );
	}

	@Test
	void noCandidateWaitsAndRetries() {
		FawnCall call = new FawnCall();
		call.full();

		for (int t = 0; t < 5; t++) assertEquals( FawnCall.Kind.NONE, call.turn( FEW, false, new int[0], 0 ).kind );
		assertFalse( call.pending() );
		assertEquals( FawnCall.Kind.WARN, turn( call, FEW ).kind, "the moment a cell opens he calls" );
	}

	@Test
	void fullClockCallsNextTurn() {
		FawnCall call = new FawnCall();
		call.full();

		assertEquals( FawnCall.Kind.WARN, call.turn( 0, false, CELLS, 1 ).kind );
		assertEquals( CELLS[1], call.pendingCell(), "the pick chooses by index" );
	}

	@Test
	void onlyBlockedCellLeftStillCallsAfterOneTurn() {
		FawnCall call = new FawnCall();
		int[] one = { 10 };
		call.full();
		call.turn( FEW, false, one, 0 );
		call.turn( FEW, false, one, 0 );
		assertEquals( FawnCall.Kind.BLOCKED, call.turn( FEW, true, one, 0 ).kind );

		assertEquals( FawnCall.Kind.NONE, call.turn( FEW, false, one, 0 ).kind, "the blocked cell is skipped for one turn" );
		assertEquals( FawnCall.Kind.WARN, call.turn( FEW, false, one, 0 ).kind, "then it is allowed again" );
	}

	@Test
	void restoreDropsPendingAndCallsNextTurn() {
		FawnCall call = new FawnCall();
		turnsToWarn( call, FEW, 100 );
		assertTrue( call.pending() );
		Bundle bundle = new Bundle();

		call.storeInBundle( bundle );
		FawnCall loaded = new FawnCall();
		loaded.restoreFromBundle( bundle );

		assertFalse( loaded.pending(), "never spawned unseen" );
		assertEquals( FawnCall.Kind.WARN, turn( loaded, FEW ).kind, "re-warned next turn" );
	}

	@Test
	void restoreKeepsAPartialClock() {
		FawnCall call = new FawnCall();
		for (int t = 0; t < 4; t++) turn( call, FEW );
		Bundle bundle = new Bundle();

		call.storeInBundle( bundle );
		FawnCall loaded = new FawnCall();
		loaded.restoreFromBundle( bundle );

		assertEquals( 4, loaded.clock() );
	}

	@Test
	void restoreMissingKeysGivesFreshClock() {
		FawnCall loaded = new FawnCall();
		loaded.full();

		loaded.restoreFromBundle( new Bundle() );

		assertEquals( 0, loaded.clock() );
		assertFalse( loaded.pending() );
		assertEquals( DeerRules.FAWN_CALL_TURNS, turnsToWarn( loaded, FEW, 100 ) );
	}

	@Test
	void restoreClampsAWildClock() {
		Bundle bundle = new Bundle();
		bundle.put( "deer_fawn_clock", 9999 );
		bundle.put( "deer_fawn_pending", false );

		FawnCall loaded = new FawnCall();
		loaded.restoreFromBundle( bundle );

		assertEquals( DeerRules.FAWN_CALL_TURNS, loaded.clock() );
	}
}
