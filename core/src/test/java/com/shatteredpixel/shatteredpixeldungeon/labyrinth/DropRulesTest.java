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

class DropRulesTest {

	private static final int W = 10, H = 5;

	private static int at( int x, int y ) {
		return y * W + x;
	}

	private static boolean[] open() {
		boolean[] open = new boolean[W * H];
		java.util.Arrays.fill( open, true );
		return open;
	}

	//a wall down column 5, with a gap at row 0 closed by default
	private static boolean[] walled() {
		boolean[] open = open();
		for (int y = 0; y < H; y++) open[at( 5, y )] = false;
		return open;
	}

	private static boolean contains( int[] cells, int cell ) {
		for (int c : cells) if (c == cell) return true;
		return false;
	}

	@Test
	void reachableFollowsEightWaySteps() {
		boolean[] seen = DropRules.reachable( walled(), W, at( 2, 2 ) );
		assertTrue( seen[at( 4, 4 )] );
		assertFalse( seen[at( 7, 2 )], "behind the wall" );
		assertFalse( seen[at( 5, 2 )] );
	}

	@Test
	void reachableStartsFromTheHeroEvenOnABlockedCell() {
		boolean[] none = new boolean[W * H];
		assertTrue( DropRules.reachable( none, W, at( 1, 1 ) )[at( 1, 1 )] );
		assertEquals( 0, countTrue( DropRules.reachable( none, W, -1 ) ) );
	}

	private static int countTrue( boolean[] a ) {
		int n = 0;
		for (boolean b : a) if (b) n++;
		return n;
	}

	@Test
	void dropCellIsReachableFromTheHero() {
		boolean[] walkable = walled();
		int[] cells = DropRules.cells( at( 7, 2 ), at( 2, 2 ), W, walkable, DropRules.reachable( walkable, W, at( 2, 2 ) ), new int[0], 3 );
		assertEquals( 3, cells.length );
		for (int cell : cells) assertTrue( cell % W < 5, "on the hero's side of the wall: " + cell );
	}

	@Test
	void dropsLandNearestTheDeathCellWhenReachable() {
		boolean[] walkable = open();
		int[] cells = DropRules.cells( at( 6, 2 ), at( 2, 2 ), W, walkable, DropRules.reachable( walkable, W, at( 2, 2 ) ), new int[0], 3 );
		assertEquals( at( 6, 2 ), cells[0], "the death cell itself first" );
	}

	@Test
	void dropNeverLandsOnAStand() {
		boolean[] walkable = open();
		int stand = at( 6, 2 );
		int[] cells = DropRules.cells( stand, at( 2, 2 ), W, walkable, DropRules.reachable( walkable, W, at( 2, 2 ) ), new int[]{ stand }, 8 );
		assertFalse( contains( cells, stand ) );
		assertEquals( 8, cells.length );
	}

	@Test
	void whenNothingIsReachableTheCellsBesideTheHeroServe() {
		boolean[] free = walled();
		boolean[] reach = new boolean[W * H];
		int hero = at( 2, 2 );
		int[] cells = DropRules.cells( at( 7, 2 ), hero, W, free, reach, new int[0], 3 );
		assertEquals( 3, cells.length );
		for (int cell : cells) {
			assertEquals( 1, Math.max( Math.abs( cell % W - 2 ), Math.abs( cell / W - 2 ) ) );
		}
	}

	@Test
	void fallbackSkipsStandsAndCellsAlreadyChosen() {
		boolean[] free = open();
		boolean[] reach = new boolean[W * H];
		reach[at( 3, 2 )] = true;
		int[] cells = DropRules.cells( at( 3, 2 ), at( 2, 2 ), W, free, reach, new int[]{ at( 2, 1 ) }, 4 );
		assertEquals( 4, cells.length );
		assertFalse( contains( cells, at( 2, 1 ) ) );
		java.util.Set<Integer> seen = new java.util.HashSet<>();
		for (int cell : cells) assertTrue( seen.add( cell ), "no cell twice" );
	}
}
