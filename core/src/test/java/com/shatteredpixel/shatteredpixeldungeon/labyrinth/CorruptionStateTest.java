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

import com.watabou.utils.Bundle;

import org.junit.jupiter.api.Test;

class CorruptionStateTest {

	@Test
	void aNewStateIsClean() {
		assertEquals( 0, new CorruptionState().step() );
	}

	@Test
	void deathsRaiseItAndAKillLowersIt() {
		CorruptionState state = new CorruptionState();
		state.onDeath();
		state.onDeath();
		state.onCorruptedBossKill();

		assertEquals( 1, state.step() );
	}

	@Test
	void itNeverPassesTheTrackEndOrDropsBelowZero() {
		CorruptionState state = new CorruptionState();
		state.onCorruptedBossKill();
		assertEquals( 0, state.step() );
		for (int i = 0; i < 9; i++) state.onDeath();

		assertEquals( CorruptionRules.STEPS, state.step() );
	}

	@Test
	void setClampsToTheTrack() {
		CorruptionState state = new CorruptionState();
		state.set( 99 );
		assertEquals( CorruptionRules.STEPS, state.step() );
		state.set( -4 );
		assertEquals( 0, state.step() );
	}

	@Test
	void theStepSurvivesABundle() {
		CorruptionState state = new CorruptionState();
		state.set( 3 );
		Bundle bundle = new Bundle();
		bundle.put( CorruptionState.KEY, state );

		assertEquals( 3, CorruptionState.load( bundle ).step() );
	}

	@Test
	void aMissingBundleKeyMeansNoCorruption() {
		assertEquals( 0, CorruptionState.load( new Bundle() ).step() );
	}
}
