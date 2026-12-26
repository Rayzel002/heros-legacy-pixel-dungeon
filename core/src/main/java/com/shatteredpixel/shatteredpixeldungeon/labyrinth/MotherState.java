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

import com.watabou.utils.Bundle;

//What the Drowned Mother remembers between turns: how long until she may latch again, whether she has woken, and her beam's clock.
//Pure data, saved with the beast. Time is counted in whole turns so a fast or slow Mother cools her latch at the
//same rate.
public class MotherState {

	private static final String LATCH = "dm_latch";
	private static final String PHASE_TWO = "dm_p2";

	int latchCooldown = 0;
	boolean phaseTwo = false;
	//The one clock behind every use of her corrupted beam in phase one (see BeamClock).
	final BeamClock clock = new BeamClock();
	//The last whole turn she asked about; not saved (the first ask after a load has nothing behind it).
	private int lastTurn = -1;
	//She held someone at her last act; not saved.
	private boolean wasHolding = false;

	//Whole turns since the last ask (0 the first time).
	int elapsed( float now ) {
		int turn = (int) Math.floor( now );
		int passed = lastTurn < 0 ? 0 : Math.max( 0, turn - lastTurn );
		lastTurn = turn;
		return passed;
	}

	void startLatchCooldown() {
		latchCooldown = MotherRules.LATCH_COOLDOWN;
	}

	//The turns that count toward the latch cooldown: none while she holds, and none on her first act after a
	//hold (the turn behind it was spent holding), so she is kept off for LATCH_COOLDOWN whole free turns.
	int freeTurns( boolean holding, int turns ) {
		if (holding) {
			wasHolding = true;
			return 0;
		}
		if (wasHolding) {
			wasHolding = false;
			return 0;
		}
		return Math.max( 0, turns );
	}

	void coolLatch( int turns ) {
		latchCooldown = Math.max( 0, latchCooldown - Math.max( 0, turns ) );
	}

	boolean latchReady() {
		return latchCooldown <= 0;
	}

	void enterPhaseTwo() {
		phaseTwo = true;
	}

	void storeInBundle( Bundle bundle ) {
		bundle.put( LATCH, latchCooldown );
		bundle.put( PHASE_TWO, phaseTwo );
		clock.storeInBundle( bundle );
	}

	//Missing keys (an old save) leave a fresh state.
	void restoreFromBundle( Bundle bundle ) {
		latchCooldown = bundle.contains( LATCH ) ? bundle.getInt( LATCH ) : 0;
		phaseTwo = bundle.contains( PHASE_TWO ) && bundle.getBoolean( PHASE_TWO );
		lastTurn = -1;
		clock.restoreFromBundle( bundle );
		clock.restored();
	}
}
