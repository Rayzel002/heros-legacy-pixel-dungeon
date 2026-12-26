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

import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.BlobImmunity;
import com.watabou.utils.Bundle;

import org.junit.jupiter.api.Test;

import java.util.Random;

//The curse gas blob: its clock, its vents, what a thrown Purity does to it, and what is saved. The damage loop and the level
//wiring need a running game and are checked on the phone.
class CurseMiasmaTest {

	private static CurseMiasma armed( long seed ) {
		Causeway causeway = Causeway.roll( new Random( seed ), new boolean[0] );
		CurseMiasma blob = new CurseMiasma();
		blob.reset( MiasmaRules.pickVents( causeway ) );
		return blob;
	}

	private static int gasOn( CurseMiasma blob ) {
		int sum = 0;
		for (int g : blob.cur) sum += g;
		return sum;
	}

	@Test
	void purityImmunityCoversTheMiasma() {
		//the upstream hook: BlobImmunity lists it, so the drink protects and the throw (built from the same list) clears it
		assertTrue( new BlobImmunity().immunities().contains( CurseMiasma.class ) );
	}

	@Test
	void theBroodAreImmune() {
		assertTrue( new BroodLamprey().isImmune( CurseMiasma.class ) );
	}

	@Test
	void anArmedBlobCountsAsVolumeSoAThrownPurityFindsIt() {
		CurseMiasma blob = armed( 3 );
		assertTrue( blob.volume > 0, "a thrown Purity only looks at blobs with volume" );
		assertEquals( 3, blob.ventCells().length );
	}

	@Test
	void theCloudPuffsOnPhaseZeroThenThinsThenGoes() {
		CurseMiasma blob = armed( 5 );
		int[] vents = blob.ventCells();
		int[] cloud0 = MiasmaRules.cloud( vents[0] );
		//tick 7 is stretch 0's first puff
		for (int tick = 1; tick <= 6; tick++) {
			blob.tickClock();
			blob.decay();
			if (MiasmaRules.phase( tick, 0 ) != 0) {
				for (int c : cloud0) assertEquals( 0, blob.cur[c], "tick " + tick );
			}
		}
		blob.tickClock();
		for (int c : cloud0) assertEquals( MiasmaRules.GAS, blob.cur[c] );
		blob.decay();
		for (int c : cloud0) assertEquals( 1, blob.cur[c] );
		blob.tickClock();
		blob.decay();
		for (int c : cloud0) assertEquals( 0, blob.cur[c] );
	}

	@Test
	void theWarnCellsAreTheCloudTheTickBeforeAPuff() {
		CurseMiasma blob = armed( 5 );
		int[] vents = blob.ventCells();
		for (int tick = 1; tick <= 14; tick++) {
			blob.tickClock();
			blob.decay();
			int[] warn = blob.warnCells();
			boolean any = false;
			for (int k = 0; k < vents.length; k++) any |= MiasmaRules.warns( MiasmaRules.phase( tick, k ) );
			assertEquals( any, warn.length > 0, "tick " + tick );
			for (int k = 0; k < vents.length; k++) {
				if (MiasmaRules.warns( MiasmaRules.phase( tick, k ) )) {
					for (int c : MiasmaRules.cloud( vents[k] )) assertTrue( contains( warn, c ) );
				}
			}
		}
	}

	private static boolean contains( int[] cells, int cell ) {
		for (int c : cells) if (c == cell) return true;
		return false;
	}

	@Test
	void aThrownPuritySwitchesTheVentOffAndClearsItsGas() {
		CurseMiasma blob = armed( 7 );
		int[] vents = blob.ventCells();
		//run to the first puff of the middle stretch, so there is gas to clear
		int tick = 0;
		while (!MiasmaRules.puffs( MiasmaRules.phase( tick + 1, 1 ) )) {
			blob.tickClock();
			blob.decay();
			tick++;
		}
		blob.tickClock();
		assertTrue( gasOn( blob ) > 0 );
		blob.clear( vents[1] );
		for (int c : MiasmaRules.cloud( vents[1] )) assertEquals( 0, blob.cur[c] );
		assertFalse( blob.ventOn( 1 ) );
		assertTrue( blob.ventOn( 0 ) );
		assertTrue( blob.ventOn( 2 ) );
		//and it never puffs again this arrival
		for (int i = 0; i < 40; i++) {
			blob.tickClock();
			for (int c : MiasmaRules.cloud( vents[1] )) assertEquals( 0, blob.cur[c] );
			blob.decay();
		}
	}

	@Test
	void clearingACellThatIsNoVentLeavesTheVentsOn() {
		CurseMiasma blob = armed( 7 );
		blob.clear( 0 );
		assertTrue( blob.ventOn( 0 ) && blob.ventOn( 1 ) && blob.ventOn( 2 ) );
	}

	@Test
	void whenEveryVentIsOffTheBlobIsEmpty() {
		CurseMiasma blob = armed( 7 );
		for (int vent : blob.ventCells()) blob.clear( vent );
		assertEquals( 0, blob.volume );
	}

	@Test
	void disarmingStopsEverything() {
		CurseMiasma blob = armed( 9 );
		for (int i = 0; i < 9; i++) {
			blob.tickClock();
			blob.decay();
		}
		blob.reset( new int[0] );
		assertEquals( 0, blob.ventCells().length );
		assertEquals( 0, blob.volume );
		assertEquals( 0, gasOn( blob ) );
		for (int i = 0; i < 30; i++) {
			blob.tickClock();
			blob.decay();
			assertEquals( 0, gasOn( blob ) );
			assertEquals( 0, blob.warnCells().length );
		}
	}

	@Test
	void theClockVentsAndSwitchesSurviveASave() {
		CurseMiasma blob = armed( 13 );
		for (int i = 0; i < 10; i++) {
			blob.tickClock();
			blob.decay();
		}
		int[] vents = blob.ventCells();
		blob.clear( vents[2] );
		Bundle bundle = new Bundle();
		blob.storeInBundle( bundle );

		CurseMiasma back = new CurseMiasma();
		back.restoreFromBundle( bundle );
		assertArrayEquals( vents, back.ventCells() );
		assertTrue( back.ventOn( 0 ) );
		assertTrue( back.ventOn( 1 ) );
		assertFalse( back.ventOn( 2 ) );
		assertEquals( blob.tick(), back.tick() );
		assertTrue( back.volume > 0, "still armed after a load" );
		//the rhythm goes on where it stopped
		blob.tickClock();
		back.tickClock();
		assertArrayEquals( blob.cur, back.cur );
	}

	@Test
	void aBlobSavedWithNoVentsLoadsWithNone() {
		CurseMiasma blob = new CurseMiasma();
		Bundle bundle = new Bundle();
		blob.storeInBundle( bundle );
		CurseMiasma back = new CurseMiasma();
		back.restoreFromBundle( bundle );
		assertEquals( 0, back.ventCells().length );
		assertEquals( 0, back.volume );
	}
}
