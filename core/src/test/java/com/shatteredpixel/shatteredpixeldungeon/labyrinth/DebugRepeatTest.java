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
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class DebugRepeatTest {

	@BeforeEach
	void reset() {
		DebugRepeat.clear();
	}

	@Test
	void startsEmpty() {
		assertFalse( DebugRepeat.has() );
		assertNull( DebugRepeat.label() );
	}

	@Test
	void runningRemembersTheLastLeaf() {
		int[] hits = { 0 };
		DebugRepeat.run( "Full heal", () -> hits[0]++ );
		assertEquals( 1, hits[0] );
		assertTrue( DebugRepeat.has() );
		assertEquals( "Full heal", DebugRepeat.label() );
	}

	@Test
	void repeatRunsAgainWithoutChangingTheMemory() {
		int[] hits = { 0 };
		DebugRepeat.run( "Full heal", () -> hits[0]++ );
		DebugRepeat.repeat();
		DebugRepeat.repeat();
		assertEquals( 3, hits[0] );
		assertEquals( "Full heal", DebugRepeat.label() );
	}

	@Test
	void aNewActionReplacesTheOldOne() {
		int[] a = { 0 };
		int[] b = { 0 };
		DebugRepeat.run( "A", () -> a[0]++ );
		DebugRepeat.run( "B", () -> b[0]++ );
		DebugRepeat.repeat();
		assertEquals( 1, a[0] );
		assertEquals( 2, b[0] );
		assertEquals( "B", DebugRepeat.label() );
	}

	@Test
	void repeatWithNothingStoredDoesNothing() {
		DebugRepeat.repeat();
		assertFalse( DebugRepeat.has() );
	}

	@Test
	void anActionThatThrowsIsStillRemembered() {
		try {
			DebugRepeat.run( "Boom", () -> { throw new IllegalStateException( "x" ); } );
		} catch (IllegalStateException expected) {
			//the label was stored before the action ran, so a retry is possible
		}
		assertEquals( "Boom", DebugRepeat.label() );
	}

	@Test
	void clearForgets() {
		DebugRepeat.run( "A", () -> {} );
		DebugRepeat.clear();
		assertFalse( DebugRepeat.has() );
	}
}
