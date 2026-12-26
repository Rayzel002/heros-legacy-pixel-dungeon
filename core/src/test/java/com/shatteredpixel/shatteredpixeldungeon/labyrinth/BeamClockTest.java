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

class BeamClockTest {

	private static final int[] PATH = { 11, 12, 13 };

	private static void cool( BeamClock clock, int turns ) {
		for (int i = 0; i < turns; i++) clock.tick();
	}

	@Test
	void beamIsReadyOnlyWhenTheCooldownIsSpent() {
		BeamClock clock = new BeamClock();
		assertTrue( clock.ready(), "a fresh clock has nothing to wait for" );
		clock.tell( CageRules.Use.HELD, PATH, 10f, 1 );
		clock.fire();
		assertFalse( clock.ready() );
		cool( clock, CageRules.BEAM_COOLDOWN - 1 );
		assertFalse( clock.ready(), "one turn short" );
		clock.tick();
		assertTrue( clock.ready() );
	}

	@Test
	void aTellNeverLandsInTheSameTurn() {
		BeamClock clock = new BeamClock();
		assertTrue( clock.tell( CageRules.Use.HELD, PATH, 10f, 1 ) );
		assertFalse( clock.dueToLand( 10f ), "the turn it was told" );
		assertFalse( clock.dueToLand( 10.5f ) );
		assertTrue( clock.dueToLand( 11f ) );
	}

	@Test
	void aTellOfZeroTurnsStillWaitsOne() {
		BeamClock clock = new BeamClock();
		clock.tell( CageRules.Use.HELD, PATH, 10f, 0 );
		assertFalse( clock.dueToLand( 10f ) );
		assertTrue( clock.dueToLand( 11f ) );
	}

	@Test
	void aSlowHeroGetsALongerWarning() {
		BeamClock clock = new BeamClock();
		clock.tell( CageRules.Use.HELD, PATH, 10f, 2 );
		assertFalse( clock.dueToLand( 11f ) );
		assertTrue( clock.dueToLand( 12f ) );
	}

	@Test
	void nothingIsDueWhenNothingIsPending() {
		assertFalse( new BeamClock().dueToLand( 100f ) );
	}

	@Test
	void firingStartsTheSharedCooldown() {
		BeamClock clock = new BeamClock();
		clock.tell( CageRules.Use.HELD, PATH, 10f, 1 );
		clock.fire();
		assertFalse( clock.pending() );
		assertEquals( CageRules.BEAM_COOLDOWN, clock.cooldown );
		assertEquals( CageRules.Use.NONE, clock.use );
		assertEquals( 0, clock.cells.length );
	}

	@Test
	void oneBeamAtATime() {
		BeamClock clock = new BeamClock();
		assertTrue( clock.tell( CageRules.Use.HELD, PATH, 10f, 1 ) );
		assertFalse( clock.ready(), "a beam in the air is not a ready one" );
		assertFalse( clock.tell( CageRules.Use.HELD, new int[]{ 1, 2 }, 10f, 1 ), "a second tell is refused" );
		assertArrayEquals( PATH, clock.cells, "and the first stays as it was" );
	}

	@Test
	void noTellWhileCooling() {
		BeamClock clock = new BeamClock();
		clock.tell( CageRules.Use.HELD, PATH, 10f, 1 );
		clock.fire();
		assertFalse( clock.tell( CageRules.Use.HELD, PATH, 11f, 1 ) );
	}

	@Test
	void coolingNeverCountsWhilePending() {
		BeamClock clock = new BeamClock();
		clock.tell( CageRules.Use.HELD, PATH, 10f, 1 );
		cool( clock, 10 );
		assertTrue( clock.pending(), "ticks do not fire or drop a beam" );
		assertEquals( 0, clock.cooldown );
	}

	@Test
	void breakingASealCancelsAPendingBeamAndGrantsGrace() {
		BeamClock clock = new BeamClock();
		clock.tell( CageRules.Use.HELD, PATH, 10f, 1 );
		clock.afterBreak();
		assertFalse( clock.pending() );
		assertFalse( clock.dueToLand( 11f ) );
		assertFalse( clock.ready() );
		assertEquals( CageRules.BREAK_GRACE, clock.cooldown );
	}

	@Test
	void breakGraceNeverShortensALongerCooldown() {
		BeamClock clock = new BeamClock();
		clock.cooldown = CageRules.BREAK_GRACE + 3;
		clock.afterBreak();
		assertEquals( CageRules.BREAK_GRACE + 3, clock.cooldown );
	}

	@Test
	void firstBeamWaitsForTheFirstCurseFlash() {
		BeamClock clock = new BeamClock();
		clock.afterFirstCurse();
		assertFalse( clock.ready() );
		cool( clock, CageRules.FIRST_BEAM_DELAY - 1 );
		assertFalse( clock.ready() );
		clock.tick();
		assertTrue( clock.ready() );
	}

	@Test
	void aReloadedPendingBeamIsDroppedNotFiredUnseen() {
		BeamClock clock = new BeamClock();
		clock.tell( CageRules.Use.HELD, PATH, 10f, 1 );
		Bundle bundle = new Bundle();
		clock.storeInBundle( bundle );
		BeamClock loaded = new BeamClock();
		loaded.restoreFromBundle( bundle );
		loaded.restored();
		assertFalse( loaded.pending() );
		assertFalse( loaded.dueToLand( 99f ) );
		assertEquals( 1, loaded.cooldown, "a breath before the next beam" );
		assertEquals( 0, loaded.cells.length );
	}

	@Test
	void bundleRoundTripKeepsCooldownAndPending() {
		BeamClock clock = new BeamClock();
		clock.tell( CageRules.Use.HELD, PATH, 10f, 1 );
		Bundle pending = new Bundle();
		clock.storeInBundle( pending );
		BeamClock loaded = new BeamClock();
		loaded.restoreFromBundle( pending );
		assertTrue( loaded.pending() );
		assertEquals( CageRules.Use.HELD, loaded.use );
		assertArrayEquals( PATH, loaded.cells );
		assertTrue( loaded.dueToLand( 11f ) );

		clock.fire();
		cool( clock, 1 );
		Bundle cooling = new Bundle();
		clock.storeInBundle( cooling );
		BeamClock again = new BeamClock();
		again.restoreFromBundle( cooling );
		assertEquals( CageRules.BEAM_COOLDOWN - 1, again.cooldown );
		assertFalse( again.pending() );
	}

	@Test
	void missingKeysGiveAFreshClock() {
		BeamClock clock = new BeamClock();
		clock.tell( CageRules.Use.HELD, PATH, 1f, 1 );
		clock.cooldown = 3;
		clock.restoreFromBundle( new Bundle() );
		assertEquals( 0, clock.cooldown );
		assertFalse( clock.pending() );
		assertEquals( CageRules.Use.NONE, clock.use );
		assertEquals( 0, clock.cells.length );
		assertTrue( clock.ready() );
	}

	@Test
	void everyUseGetsTheSameQuietSpellAfterLanding() {
		for (CageRules.Use use : new CageRules.Use[]{ CageRules.Use.HELD, CageRules.Use.BLOCK, CageRules.Use.AREA }) {
			BeamClock clock = new BeamClock();
			assertTrue( clock.tell( use, PATH, 10f, 1 ) );
			assertFalse( clock.dueToLand( 10f ), use + ": never lands in the turn it is told" );
			assertTrue( clock.dueToLand( 11f ) );
			clock.fire();
			for (int i = 0; i < CageRules.BEAM_COOLDOWN - 1; i++) {
				clock.tick();
				assertFalse( clock.ready(), use + ": a free turn after any landing" );
			}
			clock.tick();
			assertTrue( clock.ready() );
		}
	}

	@Test
	void aSealBreakCancelsABlockOrAreaBeamToo() {
		for (CageRules.Use use : new CageRules.Use[]{ CageRules.Use.BLOCK, CageRules.Use.AREA }) {
			BeamClock clock = new BeamClock();
			clock.tell( use, PATH, 10f, 2 );
			clock.afterBreak();
			assertFalse( clock.pending() );
			assertFalse( clock.dueToLand( 99f ) );
			assertEquals( CageRules.BREAK_GRACE, clock.cooldown );
		}
	}

	@Test
	void everyUseSurvivesTheBundleAndAReloadDropsIt() {
		for (CageRules.Use use : new CageRules.Use[]{ CageRules.Use.BLOCK, CageRules.Use.AREA }) {
			BeamClock clock = new BeamClock();
			clock.tell( use, PATH, 10f, 1 );
			Bundle bundle = new Bundle();
			clock.storeInBundle( bundle );
			BeamClock loaded = new BeamClock();
			loaded.restoreFromBundle( bundle );
			assertEquals( use, loaded.use );
			assertArrayEquals( PATH, loaded.cells );
			loaded.restored();
			assertFalse( loaded.pending(), "never fired unseen" );
		}
	}

	@Test
	void neverTwoBeamsInARowOnTheSameHero() {
		BeamClock clock = new BeamClock();
		clock.tell( CageRules.Use.AREA, PATH, 10f, 1 );
		clock.fire();
		assertFalse( clock.tell( CageRules.Use.BLOCK, PATH, 11f, 1 ), "right after a landing" );
		assertFalse( clock.tell( CageRules.Use.HELD, PATH, 11f, 1 ) );
	}

	@Test
	void aToldBeamKeepsItsWarningWhenTheGameClockIsPulledBack() {
		BeamClock clock = new BeamClock();
		clock.tell( CageRules.Use.HELD, PATH, 10f, 2 );
		clock.shiftTime( 8f );
		assertFalse( clock.dueToLand( 3f ), "now 3 is one turn before the shifted landing (12 - 8 = 4)" );
		assertTrue( clock.dueToLand( 4f ), "still lands two turns after it was told, in the new time base" );
	}

	@Test
	void shiftingAnIdleClockChangesNothing() {
		BeamClock clock = new BeamClock();
		clock.shiftTime( 5f );
		assertFalse( clock.pending() );
		assertEquals( -1f, clock.landAt );
	}
}
