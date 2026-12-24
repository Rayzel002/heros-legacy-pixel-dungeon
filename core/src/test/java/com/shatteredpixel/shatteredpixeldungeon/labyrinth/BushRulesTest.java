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
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.shatteredpixel.shatteredpixeldungeon.levels.Terrain;
import org.junit.jupiter.api.Test;

public class BushRulesTest {

	private static final int[] CELLS = { 10, 20, 30 };

	@Test
	public void indexAtFindsBushAndMissesOthers() {
		assertEquals( 1, BushRules.indexAt( CELLS, 20 ) );
		assertEquals( -1, BushRules.indexAt( CELLS, 21 ) );
		assertEquals( -1, BushRules.indexAt( new int[0], 20 ) );
	}

	@Test
	public void steppingOnAStandingBushBreaksOnlyThatBush() {
		boolean[] after = BushRules.stepOn( new boolean[3], CELLS, 20 );
		assertArrayEquals( new boolean[] { false, true, false }, after );
	}

	@Test
	public void steppingOnBareGroundChangesNothing() {
		boolean[] before = new boolean[] { true, false, false };
		assertArrayEquals( before, BushRules.stepOn( before, CELLS, 99 ) );
	}

	@Test
	public void steppingOnABrokenBushKeepsItBroken() {
		boolean[] before = new boolean[] { false, true, false };
		assertArrayEquals( before, BushRules.stepOn( before, CELLS, 20 ) );
	}

	@Test
	public void stepOnNeverChangesTheInputArray() {
		boolean[] before = new boolean[3];
		boolean[] after = BushRules.stepOn( before, CELLS, 10 );
		assertNotSame( before, after );
		assertFalse( before[0] );
		assertTrue( after[0] );
	}

	@Test
	public void breaksOnIsTrueOnlyForAStandingBush() {
		boolean[] state = new boolean[] { false, true, false };
		assertTrue( BushRules.breaksOn( state, CELLS, 10 ) );
		assertFalse( BushRules.breaksOn( state, CELLS, 20 ) );
		assertFalse( BushRules.breaksOn( state, CELLS, 99 ) );
	}

	@Test
	public void regrowStandsEveryBushAgain() {
		assertArrayEquals( new boolean[3], BushRules.regrow( new boolean[] { true, true, false } ) );
	}

	@Test
	public void restoreKeepsAMatchingSave() {
		assertArrayEquals( new boolean[] { true, false, true }, BushRules.restore( new boolean[] { true, false, true }, 3 ) );
	}

	@Test
	public void restoreFallsBackToAllStandingWhenMissingOrWrongSize() {
		assertArrayEquals( new boolean[3], BushRules.restore( null, 3 ) );
		assertArrayEquals( new boolean[3], BushRules.restore( new boolean[] { true }, 3 ) );
		assertArrayEquals( new boolean[0], BushRules.restore( null, 0 ) );
	}

	@Test
	public void onlyReturningFromADiveRegrows() {
		assertTrue( BushRules.regrowsOn( DiveRules.Arrival.RETURNED_ALIVE ) );
		assertFalse( BushRules.regrowsOn( DiveRules.Arrival.NONE ) );
		assertFalse( BushRules.regrowsOn( DiveRules.Arrival.DIVE_STARTED ) );
	}

	@Test
	public void townHasBushesThatAreWalkableAndOffsetInsideTheCell() {
		int[][] bushes = TownLayout.bushes();
		assertEquals( 4, bushes.length );
		int[] terrain = TownLayout.tiles();
		for (int[] bush : bushes) {
			assertEquals( 4, bush.length );
			assertEquals( Terrain.EMPTY, terrain[bush[1] * TownLayout.WIDTH + bush[0]] );
			assertTrue( Math.abs( bush[2] ) <= 3 && Math.abs( bush[3] ) <= 3 );
		}
		assertEquals( 4, TownLayout.bushCells().length );
	}
}
