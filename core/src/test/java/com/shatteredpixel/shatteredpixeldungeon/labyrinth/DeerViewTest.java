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
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertSame;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

//What the render thread may know of the deer's lair: a copy-on-write list of shadow cells, tagged with the lair.
class DeerViewTest {

	private static final int KEY = SanctuaryRules.branchOf( DeerRules.LAIR );

	@AfterEach
	void reset() {
		DeerView.clear();
	}

	@Test
	void publishedShadowsAreACopy() {
		int[] cells = { 5, 6, 7 };
		DeerView.publishShadows( KEY, cells );

		cells[0] = 99;

		assertArrayEquals( new int[]{ 5, 6, 7 }, DeerView.shadows( KEY ) );
	}

	@Test
	void aNewPublishIsANewArrayAndTheSameOneIsShared() {
		DeerView.publishShadows( KEY, new int[]{ 1 } );
		int[] first = DeerView.shadows( KEY );
		assertSame( first, DeerView.shadows( KEY ), "readers can compare references" );

		DeerView.publishShadows( KEY, new int[]{ 1 } );

		assertNotSame( first, DeerView.shadows( KEY ) );
	}

	@Test
	void lairKeyMismatchGivesNone() {
		DeerView.publishShadows( KEY, new int[]{ 1, 2 } );

		assertEquals( 0, DeerView.shadows( KEY + 1 ).length );
		assertEquals( 0, DeerView.shadows( -1 ).length );
	}

	@Test
	void clearGivesNone() {
		DeerView.publishShadows( KEY, new int[]{ 1, 2 } );

		DeerView.clear();

		assertEquals( 0, DeerView.shadows( KEY ).length );
	}
}
