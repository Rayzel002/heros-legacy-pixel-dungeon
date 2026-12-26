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
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

import java.util.Random;

//The nave's timed curse gas: the clock, the vents on the rolled causeway, the cloud around each, and the proof that a crossing fits.
class MiasmaRulesTest {

	private static final int W = SanctuaryLayout.lairWidth( 1 );
	private static final int SEEDS = 200;

	private static Causeway roll( long seed ) {
		return Causeway.roll( new Random( seed ), new boolean[0] );
	}

	private static boolean contains( int[] cells, int cell ) {
		for (int c : cells) if (c == cell) return true;
		return false;
	}

	private static int indexOf( int[] cells, int cell ) {
		for (int i = 0; i < cells.length; i++) if (cells[i] == cell) return i;
		return -1;
	}

	@Test
	void numbersAreThePlanned() {
		assertEquals( 7, MiasmaRules.PERIOD );
		assertEquals( 2, MiasmaRules.DAMAGE );
		assertEquals( 3, MiasmaRules.VENTS );
	}

	@Test
	void theGasHurtsTwoTicksThenRestsFive() {
		//run the real chain: gas after each tick feeds the next
		int carried = 0;
		int[] seen = new int[MiasmaRules.PERIOD];
		for (int phase = 0; phase < MiasmaRules.PERIOD; phase++) {
			int during = MiasmaRules.gasDuring( carried, MiasmaRules.puffs( phase ) );
			seen[phase] = during;
			carried = MiasmaRules.gasAfter( during );
		}
		org.junit.jupiter.api.Assertions.assertArrayEquals( new int[] { 2, 1, 0, 0, 0, 0, 0 }, seen );
		assertEquals( 0, carried );
	}

	@Test
	void puffOnPhaseZeroWarnOnPhaseSixOnly() {
		for (int phase = 0; phase < MiasmaRules.PERIOD; phase++) {
			assertEquals( phase == 0, MiasmaRules.puffs( phase ) );
			assertEquals( phase == 6, MiasmaRules.warns( phase ) );
			assertEquals( phase <= 1, MiasmaRules.damages( phase ) );
		}
	}

	@Test
	void phaseWrapsAndEachStretchIsShiftedByTwo() {
		assertEquals( 0, MiasmaRules.phase( 0, 0 ) );
		assertEquals( 2, MiasmaRules.phase( 0, 1 ) );
		assertEquals( 4, MiasmaRules.phase( 0, 2 ) );
		assertEquals( 0, MiasmaRules.phase( 7, 0 ) );
		assertEquals( 6, MiasmaRules.phase( 4, 1 ) );
		for (int tick = 0; tick < 50; tick++) {
			for (int stretch = 0; stretch < 3; stretch++) {
				int phase = MiasmaRules.phase( tick, stretch );
				assertTrue( phase >= 0 && phase < MiasmaRules.PERIOD );
				assertEquals( phase, MiasmaRules.phase( tick + MiasmaRules.PERIOD, stretch ) );
			}
		}
	}

	@Test
	void oneVentPerStretchOnItsMiddleCell() {
		for (long seed = 0; seed < SEEDS; seed++) {
			Causeway causeway = roll( seed );
			int[] vents = MiasmaRules.pickVents( causeway );
			assertEquals( 3, vents.length, "seed " + seed );
			for (int k = 0; k < 3; k++) {
				int[] stretch = causeway.stretchCells( k );
				assertEquals( stretch[stretch.length / 2], vents[k], "seed " + seed + " stretch " + k );
				assertTrue( causeway.contains( vents[k] ) );
			}
		}
	}

	@Test
	void noCausewayGivesNoVents() {
		assertEquals( 0, MiasmaRules.pickVents( null ).length );
	}

	@Test
	void cloudIsTheSquareOfNaveWaterAroundTheVent() {
		for (long seed = 0; seed < SEEDS; seed++) {
			for (int vent : MiasmaRules.pickVents( roll( seed ) )) {
				int[] cloud = MiasmaRules.cloud( vent );
				assertTrue( contains( cloud, vent ), "the vent is in its own cloud" );
				assertTrue( cloud.length <= 9 );
				for (int c : cloud) {
					assertTrue( SanctuaryLayout.isNaveWater( 1, c ), "seed " + seed + " cell " + c );
					assertFalse( SanctuaryLayout.isIsland( 1, c ) );
					assertTrue( Math.abs( c % W - vent % W ) <= 1 && Math.abs( c / W - vent / W ) <= 1 );
				}
			}
		}
	}

	@Test
	void aCloudNeverCoversAPathCellOfAnotherStretch() {
		for (long seed = 0; seed < SEEDS; seed++) {
			Causeway causeway = roll( seed );
			int[] vents = MiasmaRules.pickVents( causeway );
			for (int k = 0; k < vents.length; k++) {
				for (int other = 0; other < 3; other++) {
					if (other == k) continue;
					for (int c : causeway.stretchCells( other )) {
						assertFalse( MiasmaRules.inCloud( vents[k], c ), "seed " + seed + " vent " + k + " reaches stretch " + other );
					}
				}
			}
		}
	}

	@Test
	void theWaitingCellsTwoAwayAreOutsideTheCloud() {
		for (long seed = 0; seed < SEEDS; seed++) {
			Causeway causeway = roll( seed );
			int[] vents = MiasmaRules.pickVents( causeway );
			for (int k = 0; k < vents.length; k++) {
				int[] path = causeway.stretchCells( k );
				int m = indexOf( path, vents[k] );
				assertTrue( m >= 2 && m + 2 < path.length, "seed " + seed + " stretch " + k + " has room to wait either side" );
				int[] cloud = MiasmaRules.cloud( vents[k] );
				assertFalse( contains( cloud, path[m - 2] ), "seed " + seed );
				assertFalse( contains( cloud, path[m + 2] ), "seed " + seed );
			}
		}
	}

	@Test
	void crossingFits() {
		for (long seed = 0; seed < SEEDS; seed++) {
			Causeway causeway = roll( seed );
			for (int k = 0; k < 3; k++) {
				assertTrue( MiasmaRules.crossingFits( causeway.stretchCells( k ), MiasmaRules.FIRST_CLEAR_PHASE ),
						"seed " + seed + " stretch " + k );
			}
		}
	}

	@Test
	void crossingFitsAtAnyStartWhileTheGasRests() {
		Causeway causeway = roll( 11 );
		int[] path = causeway.stretchCells( 0 );
		assertTrue( MiasmaRules.crossingFits( path, 2 ) );
		assertTrue( MiasmaRules.crossingFits( path, 3 ) );
		assertTrue( MiasmaRules.crossingFits( path, 4 ) );
	}

	@Test
	void crossingDoesNotFitIfItStartsWhileTheGasStillLingersOrTooLate() {
		Causeway causeway = roll( 11 );
		int[] path = causeway.stretchCells( 0 );
		//first step before the second hurting tick: stands in the cloud while it hurts
		assertFalse( MiasmaRules.crossingFits( path, 1 ) );
		assertFalse( MiasmaRules.crossingFits( path, 0 ) );
		//three cloud steps starting on phase 5 run into the next puff
		assertFalse( MiasmaRules.crossingFits( path, 5 ) );
		assertFalse( MiasmaRules.crossingFits( path, 6 ) );
	}

	@Test
	void crossingNeedsRoomOnBothSides() {
		assertFalse( MiasmaRules.crossingFits( new int[] { 1, 2, 3, 4 }, 2 ) );
		assertFalse( MiasmaRules.crossingFits( new int[0], 2 ) );
	}

	@Test
	void armedOnlyWhileTheMotherLivesAndTheWaterIsCursed() {
		assertTrue( MiasmaRules.armed( true, false ) );
		assertFalse( MiasmaRules.armed( false, false ), "she is down" );
		assertFalse( MiasmaRules.armed( true, true ), "the saint is free" );
		assertFalse( MiasmaRules.armed( false, true ) );
	}

	@Test
	void theFarShoreBottleIsMovedToThePriest() {
		assertFalse( MiasmaRules.PURITY_ON_FAR_SHORE );
	}
}
