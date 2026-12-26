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

import org.junit.jupiter.api.Test;

//What the vents publish for the render thread: copies replaced whole, and a counter that moves when a new warning begins.
class MiasmaViewTest {

	@Test
	void publishedValuesAreCopies() {
		int[] cells = { 4, 5 };
		int[] warn = { 6 };
		MotherView.publishVents( cells, warn );
		cells[0] = 99;
		warn[0] = 99;
		assertArrayEquals( new int[] { 4, 5 }, MotherView.ventCells() );
		assertArrayEquals( new int[] { 6 }, MotherView.ventWarn() );
		assertNotSame( MotherView.ventCells(), MotherView.ventCells() );
	}

	@Test
	void theCounterMovesOnlyWhenAWarningBegins() {
		MotherView.publishVents( new int[] { 1 }, new int[0] );
		int before = MotherView.ventWarnSeq();
		MotherView.publishVents( new int[] { 1 }, new int[0] );
		assertEquals( before, MotherView.ventWarnSeq() );
		MotherView.publishVents( new int[] { 1 }, new int[] { 2, 3 } );
		assertEquals( before + 1, MotherView.ventWarnSeq() );
	}

	@Test
	void disarmingPublishesNothing() {
		MotherView.publishVents( new int[] { 1 }, new int[] { 2 } );
		new CurseMiasma().reset( new int[0] );
		assertEquals( 0, MotherView.ventCells().length );
		assertEquals( 0, MotherView.ventWarn().length );
	}
}
