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

class MotherStateTest {

	@Test
	void turnsPassedCountWholeTurnsSinceTheLastAsk() {
		MotherState state = new MotherState();
		assertEquals( 0, state.elapsed( 10.4f ), "the first ask has nothing behind it" );
		assertEquals( 0, state.elapsed( 10.9f ) );
		assertEquals( 1, state.elapsed( 11.2f ) );
		assertEquals( 2, state.elapsed( 13.0f ) );
	}

	@Test
	void latchCooldownRunsDownAndStopsAtZero() {
		MotherState state = new MotherState();
		state.startLatchCooldown();
		assertFalse( state.latchReady() );
		state.coolLatch( 2 );
		assertFalse( state.latchReady() );
		state.coolLatch( 5 );
		assertTrue( state.latchReady() );
		assertEquals( 0, state.latchCooldown );
	}

	@Test
	void theTurnsSpentHoldingDoNotCoolTheLatch() {
		MotherState state = new MotherState();
		state.startLatchCooldown();
		//she held for several turns: none of them count
		assertEquals( 0, state.freeTurns( true, 1 ) );
		assertEquals( 0, state.freeTurns( true, 1 ) );
		//her first act after the hold ends reports the held turn behind it: it does not count either
		assertEquals( 0, state.freeTurns( false, 1 ) );
		state.coolLatch( state.freeTurns( false, 1 ) );
		assertFalse( state.latchReady() );
		state.coolLatch( state.freeTurns( false, 1 ) );
		assertFalse( state.latchReady() );
		state.coolLatch( state.freeTurns( false, 1 ) );
		assertFalse( state.latchReady() );
		state.coolLatch( state.freeTurns( false, 1 ) );
		assertTrue( state.latchReady(), "four whole free turns after the hold" );
	}

	@Test
	void freeTurnsPassThroughWhenNothingWasHeld() {
		MotherState state = new MotherState();
		assertEquals( 2, state.freeTurns( false, 2 ) );
		assertEquals( 0, state.freeTurns( false, 0 ) );
	}

	@Test
	void bundleRoundTrip() {
		MotherState state = new MotherState();
		state.startLatchCooldown();
		state.enterPhaseTwo();
		Bundle bundle = new Bundle();
		state.storeInBundle( bundle );
		MotherState loaded = new MotherState();
		loaded.restoreFromBundle( bundle );
		assertEquals( state.latchCooldown, loaded.latchCooldown );
		assertTrue( loaded.phaseTwo );
	}

	@Test
	void missingKeysLeaveAFreshState() {
		MotherState loaded = new MotherState();
		loaded.latchCooldown = 3;
		loaded.phaseTwo = true;
		loaded.restoreFromBundle( new Bundle() );
		assertEquals( 0, loaded.latchCooldown );
		assertFalse( loaded.phaseTwo );
	}

	@Test
	void theBeamClockIsSavedWithHerAndAReloadDropsAPendingBeam() {
		MotherState state = new MotherState();
		state.clock.tell( CageRules.Use.HELD, new int[]{ 4, 5 }, 10f, 1 );
		Bundle bundle = new Bundle();
		state.storeInBundle( bundle );
		MotherState loaded = new MotherState();
		loaded.restoreFromBundle( bundle );
		assertFalse( loaded.clock.pending(), "never fired unseen" );
		assertEquals( 1, loaded.clock.cooldown );
		loaded.restoreFromBundle( new Bundle() );
		assertTrue( loaded.clock.ready() || loaded.clock.cooldown == 1, "an old save has a clock too" );
	}
}
