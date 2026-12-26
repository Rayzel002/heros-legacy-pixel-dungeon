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

//The deer's gaze clock and arc clock: a warned octant lands the turn after, and a reload never fires anything unseen.
class DeerClocksTest {

	private static final int[] CELLS = { 20, 21, 22 };
	private static final int[] PATH = { 20, 21, 22 };

	// ---- the gaze clock ----

	@Test
	void aFreshClockHasNotStarted() {
		GazeClock clock = new GazeClock();

		assertFalse( clock.started() );
		assertFalse( clock.pending() );
		assertFalse( clock.warn( CELLS, 5f ), "nothing can be warned before the octant is chosen" );
	}

	@Test
	void gazeWarnThenLandNextTurn() {
		GazeClock clock = new GazeClock();
		clock.start( 3 );

		assertTrue( clock.warn( CELLS, 10f ) );
		assertEquals( 3, clock.warnedOctant );
		assertFalse( clock.dueToLand( 10f ), "never the turn it was warned" );
		assertFalse( clock.dueToLand( 10.5f ) );
		assertTrue( clock.dueToLand( 11f ) );
		assertEquals( 3, clock.land() );
		assertFalse( clock.pending() );
		assertEquals( 4, clock.next, "the light moves one octant clockwise" );
	}

	@Test
	void firstWarningLeadIsOne() {
		GazeClock first = new GazeClock();
		first.start( 0 );
		first.warn( CELLS, 4f );
		float firstLead = first.landAt - 4f;
		first.land();
		first.warn( CELLS, 5f );

		assertEquals( DeerRules.GAZE_LEAD, firstLead, 0f );
		assertEquals( firstLead, first.landAt - 5f, 0f, "every later warning gives the same lead" );
	}

	@Test
	void aWarningIsRefusedWhilePending() {
		GazeClock clock = new GazeClock();
		clock.start( 0 );
		clock.warn( CELLS, 1f );

		assertFalse( clock.warn( CELLS, 1f ) );
	}

	@Test
	void theLightWrapsAfterTheEighthOctant() {
		GazeClock clock = new GazeClock();
		clock.start( 6 );
		for (int i = 0; i < 3; i++) {
			clock.warn( CELLS, i );
			clock.land();
		}

		assertEquals( 1, clock.next );
	}

	@Test
	void stunDropsAndRewarns() {
		GazeClock clock = new GazeClock();
		clock.start( 2 );
		clock.warn( CELLS, 10f );

		clock.cancel();

		assertFalse( clock.pending() );
		assertEquals( 0, clock.cells.length );
		assertEquals( 2, clock.next, "the same octant is warned again after the stun" );
		assertTrue( clock.warn( CELLS, 14f ) );
		assertEquals( 15f, clock.landAt, 0f );
	}

	@Test
	void skipOctantMovesOnWithoutLanding() {
		GazeClock clock = new GazeClock();
		clock.start( 2 );
		clock.warn( CELLS, 10f );

		clock.skip();

		assertFalse( clock.pending() );
		assertEquals( 3, clock.next );
	}

	@Test
	void shiftTimeMovesTheLandingWithTheClock() {
		GazeClock clock = new GazeClock();
		clock.start( 2 );
		clock.warn( CELLS, 100f );

		clock.shiftTime( 90f );

		assertEquals( 11f, clock.landAt, 0f );
		GazeClock idle = new GazeClock();
		idle.start( 1 );
		idle.shiftTime( 50f );
		assertFalse( idle.pending() );
	}

	@Test
	void restoreDropsWarnedOctantKeepsIndex() {
		GazeClock clock = new GazeClock();
		clock.start( 5 );
		clock.warn( CELLS, 10f );
		Bundle bundle = new Bundle();
		clock.storeInBundle( bundle );

		GazeClock loaded = new GazeClock();
		loaded.restoreFromBundle( bundle );

		assertFalse( loaded.pending(), "a reload never fires a warning unseen" );
		assertTrue( loaded.started() );
		assertEquals( 5, loaded.next, "the octant that was warned is warned again" );
	}

	@Test
	void bundleRoundTripKeepsTheIndexOfAnIdleClock() {
		GazeClock clock = new GazeClock();
		clock.start( 4 );
		clock.warn( CELLS, 10f );
		clock.land();
		Bundle bundle = new Bundle();
		clock.storeInBundle( bundle );

		GazeClock loaded = new GazeClock();
		loaded.restoreFromBundle( bundle );

		assertEquals( 5, loaded.next );
		assertFalse( loaded.pending() );
	}

	@Test
	void graceCounterRunsDownOncePerLandingAndIsSaved() {
		GazeClock clock = new GazeClock();
		clock.start( 0 );
		for (int i = 0; i < 3; i++) {
			assertTrue( clock.takeGrace() );
		}
		assertEquals( DeerRules.GAZE_GRACE_TURNS - 3, clock.graceLeft );
		Bundle bundle = new Bundle();
		clock.storeInBundle( bundle );

		GazeClock loaded = new GazeClock();
		loaded.restoreFromBundle( bundle );

		assertEquals( DeerRules.GAZE_GRACE_TURNS - 3, loaded.graceLeft );
		for (int i = 0; i < DeerRules.GAZE_GRACE_TURNS - 3; i++) assertTrue( loaded.takeGrace() );
		assertFalse( loaded.takeGrace(), "the grace circle is over" );
		assertEquals( 0, loaded.graceLeft );
	}

	@Test
	void aFreshClockHasAFullGraceAndAnOlderStartedFightHasNone() {
		assertEquals( DeerRules.GAZE_GRACE_TURNS, new GazeClock().graceLeft );
		GazeClock asleep = new GazeClock();
		asleep.restoreFromBundle( new Bundle() );
		assertEquals( DeerRules.GAZE_GRACE_TURNS, asleep.graceLeft, "the light never started: the grace circle is still to come" );

		Bundle bundle = new Bundle();
		bundle.put( "deer_gaze_next", 3 );
		bundle.put( "deer_gaze_warned", -1 );
		GazeClock older = new GazeClock();
		older.restoreFromBundle( bundle );
		assertEquals( 0, older.graceLeft, "a save from before the grace circle with the fight on: no grace" );
	}

	@Test
	void missingKeysGiveAFreshClock() {
		GazeClock loaded = new GazeClock();
		loaded.restoreFromBundle( new Bundle() );

		assertFalse( loaded.started() );
		assertFalse( loaded.pending() );
	}

	// ---- the arc clock ----

	@Test
	void arcCellsAreFixedAtTheWarningAndLandWhenDue() {
		ArcClock arcs = new ArcClock();
		assertTrue( arcs.warn( PATH, new int[]{ 19, 23 }, 7f ) );

		assertTrue( arcs.pending() );
		assertFalse( arcs.due( 6.5f ) );
		assertTrue( arcs.due( 7f ) );
		assertArrayEquals( PATH, arcs.cells );
		assertArrayEquals( new int[]{ 19, 23 }, arcs.ends );
		arcs.land();
		assertFalse( arcs.pending() );
		assertEquals( 0, arcs.cells.length );
	}

	@Test
	void anArcWarningIsRefusedWhileOneIsPending() {
		ArcClock arcs = new ArcClock();
		arcs.warn( PATH, new int[]{ 19, 23 }, 7f );

		assertFalse( arcs.warn( new int[]{ 1 }, new int[]{ 0, 2 }, 9f ) );
		assertFalse( arcs.warn( new int[0], new int[0], 9f ) );
	}

	@Test
	void arcShiftTimeRestoredAndBundle() {
		ArcClock arcs = new ArcClock();
		arcs.warn( PATH, new int[]{ 19, 23 }, 107f );
		arcs.shiftTime( 100f );
		assertEquals( 7f, arcs.arcAt, 0f );

		Bundle bundle = new Bundle();
		arcs.storeInBundle( bundle );
		ArcClock loaded = new ArcClock();
		loaded.restoreFromBundle( bundle );
		assertTrue( loaded.pending() );
		assertArrayEquals( PATH, loaded.cells );
		assertArrayEquals( new int[]{ 19, 23 }, loaded.ends );

		arcs.restored();
		assertFalse( arcs.pending(), "a reload drops a pending arc" );
		ArcClock fresh = new ArcClock();
		fresh.restoreFromBundle( new Bundle() );
		assertFalse( fresh.pending() );
	}

	@Test
	void cancelDropsAPendingArc() {
		ArcClock arcs = new ArcClock();
		arcs.warn( PATH, new int[]{ 19, 23 }, 7f );

		arcs.cancel();

		assertFalse( arcs.pending() );
	}
}
