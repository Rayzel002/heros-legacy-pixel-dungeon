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

import org.junit.jupiter.api.Test;

//The deer's turn choice and numbers. He never walks: the choice has no step in it, and his walk mask allows none.
class DeerRulesTest {

	@Test
	void groveConstantsPositive() {
		assertTrue( DeerRules.GROVE_HEAL > 0 && DeerRules.GROVE_GROW_TURNS > 0 && DeerRules.GROVE_RADIUS > 0 );
		assertTrue( DeerRules.GROVE_REGROW_DELAY > 0 && DeerRules.ALTAR_RELIGHT_TURNS > 0 && DeerRules.ALTAR_FIRST_DELAY > 0 );
		assertEquals( 1, DeerRules.MAX_FLAMES );
		assertEquals( 10, DeerRules.ALTAR_RELIGHT_TURNS );
		assertEquals( 3, DeerRules.GROVE_RADIUS );
	}

	@Test
	void phaseTwoHpIsHalf() {
		assertEquals( DeerRules.HP / 2, DeerRules.PHASE_TWO_HP );
		assertEquals( 21, DeerRules.PHASE_TWO_HP );
		assertEquals( DeerRules.PHASE_TWO_HP, DeerRules.GROVE_HEAL_CAP, "Ray: the grove never heals him back into phase one" );
	}

	@Test
	void deerNeverStepsTowardTheHero() {
		//every state of the world: the only things he ever does are thrust or stand
		for (int wait = 0; wait <= 4; wait++) {
			for (int bits = 0; bits < 4; bits++) {
				boolean visible = ( bits & 1 ) != 0, adjacent = ( bits & 2 ) != 0;
				DeerRules.Turn turn = DeerRules.choose( visible, adjacent, wait );
				assertTrue( turn == DeerRules.Turn.THRUST || turn == DeerRules.Turn.STAND );
				if (turn == DeerRules.Turn.THRUST) assertTrue( adjacent && visible, "a thrust needs the hero beside him" );
			}
		}
		assertEquals( 2, DeerRules.Turn.values().length, "no walking turn exists" );
	}

	@Test
	void walkMaskAllowsNoStepAnywhere() {
		boolean[] mask = DeerRules.frozenMask( 300 );

		assertEquals( 300, mask.length );
		for (boolean cell : mask) assertFalse( cell );
	}

	@Test
	void standWhenNotAdjacent() {
		assertEquals( DeerRules.Turn.STAND, DeerRules.choose( true, false, 9 ) );
		assertEquals( DeerRules.Turn.STAND, DeerRules.choose( false, false, 9 ) );
		assertEquals( DeerRules.Turn.STAND, DeerRules.choose( false, true, 9 ), "beside him but unseen" );
	}

	@Test
	void thrustEverySecondAdjacentTurn() {
		int wait = DeerRules.THRUST_EVERY;
		StringBuilder pattern = new StringBuilder();
		for (int turn = 0; turn < 6; turn++) {
			boolean thrust = DeerRules.choose( true, true, wait ) == DeerRules.Turn.THRUST;
			pattern.append( thrust ? 'T' : '.' );
			wait = DeerRules.nextWait( thrust, wait );
		}
		assertEquals( "T.T.T.", pattern.toString() );
	}

	@Test
	void theFirstAdjacentTurnThrustsAtOnce() {
		assertEquals( DeerRules.Turn.THRUST, DeerRules.choose( true, true, DeerRules.THRUST_EVERY ) );
	}

	@Test
	void waitCapsSoItNeverOverflows() {
		int wait = 0;
		for (int i = 0; i < 1000; i++) wait = DeerRules.nextWait( false, wait );
		assertEquals( DeerRules.THRUST_EVERY, wait );
	}

	@Test
	void namedDefaultsMatchThePlan() {
		assertEquals( 4, DeerRules.GAZE_DAMAGE );
		assertEquals( 3, DeerRules.ARC_DAMAGE );
		assertEquals( 2, DeerRules.THRUST_EVERY );
		assertEquals( 1, DeerRules.THRUST_PUSH );
		assertEquals( 1, DeerRules.GAZE_LEAD );
		assertEquals( 0.35f, DeerRules.SHADOW_ALPHA, 0f );
		assertNotEquals( DeerRules.GAZE_COLOR, DeerRules.ARC_COLOR );
	}

	@Test
	void theMirrorNumbers() {
		assertEquals( 6, DeerRules.REFLECT_DAMAGE );
		assertEquals( GazePlan.OCTANTS, DeerRules.GAZE_GRACE_TURNS, "one grace circle" );
		assertEquals( 42, DeerRules.HP );
	}

	@Test
	void newConstantsPositive() {
		for (int value : new int[]{ DeerRules.FAWN_HP, DeerRules.FAWN_DAMAGE_MIN, DeerRules.FAWN_DAMAGE_MAX, DeerRules.FAWN_ATTACK,
				DeerRules.FAWN_DEFENSE, DeerRules.FAWN_START, DeerRules.MAX_FAWNS, DeerRules.FAWN_CALL_TURNS, DeerRules.FAWN_WARN_TURNS,
				DeerRules.FAWN_CALL_MIN_DEER_DIST, DeerRules.MAX_MIRRORS, DeerRules.MIRROR_MIN_DEER_DIST }) {
			assertTrue( value > 0 );
		}
		assertTrue( DeerRules.FAWN_DAMAGE_MAX >= DeerRules.FAWN_DAMAGE_MIN );
		assertEquals( 2, DeerRules.FAWN_START );
		assertTrue( DeerRules.FAWN_START <= DeerRules.MAX_FAWNS );
	}

	@Test
	void callTurnsAboveWarnTurns() {
		assertTrue( DeerRules.FAWN_CALL_TURNS > DeerRules.FAWN_WARN_TURNS );
	}

	@Test
	void graceKeepsFawnsAsleepAndTheCallClockStill() {
		assertTrue( DeerRules.fawnsHeld( DeerRules.GAZE_GRACE_TURNS, true ) );
		assertTrue( DeerRules.fawnsHeld( 1, true ) );
		assertFalse( DeerRules.fawnsHeld( 0, true ), "the grace circle is over" );
		assertFalse( DeerRules.fawnsHeld( DeerRules.GAZE_GRACE_TURNS, false ), "a sleeping deer holds nothing" );
		assertFalse( DeerRules.callTicks( 3 ) );
		assertTrue( DeerRules.callTicks( 0 ) );
	}

	@Test
	void fawnsWakeWhenTheLastGraceLandingIsDone() {
		GazeClock clock = new GazeClock();
		int wakes = 0, landings = 0;
		for (int i = 0; i < DeerRules.GAZE_GRACE_TURNS + 3; i++) {
			boolean grace = clock.takeGrace();
			if (DeerRules.fawnsWake( grace, clock.graceLeft )) wakes++;
			landings++;
			if (wakes > 0) break;
		}
		assertEquals( 1, wakes );
		assertEquals( DeerRules.GAZE_GRACE_TURNS, landings, "on the landing that ends the circle" );
	}

	@Test
	void maxMirrorsIsTwo() {
		assertEquals( 2, DeerRules.MAX_MIRRORS );
	}

	@Test
	void eachReflectionIsASeventhOfHisHealth() {
		assertEquals( 7, ( DeerRules.HP + DeerRules.REFLECT_DAMAGE - 1 ) / DeerRules.REFLECT_DAMAGE, "seven reflections kill from full" );
	}

	@Test
	void crystalTuning() {
		assertEquals( 6, DeerRules.FAWN_HP );
		assertEquals( 2, DeerRules.FAWN_DAMAGE_MAX );
		assertEquals( 2, DeerRules.FAWN_DEFENSE );
		assertTrue( DeerRules.FAWN_ATTACK <= 8 );
	}

	@Test
	void warnIsAtLeastOneAndCapped() {
		assertEquals( 1, DeerRules.warn( 0f ) );
		assertEquals( 1, DeerRules.warn( 1f ) );
		assertEquals( 2, DeerRules.warn( 1.5f ) );
		assertEquals( DeerRules.MAX_WARN_TURNS, DeerRules.warn( 10f ) );
	}
}
