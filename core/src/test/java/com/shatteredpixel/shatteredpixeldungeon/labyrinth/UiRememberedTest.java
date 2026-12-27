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
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class UiRememberedTest {

	@BeforeEach
	@AfterEach
	void clear() {
		UiRemembered.clear();
	}

	private static List<float[]> one() {
		List<float[]> o = new ArrayList<>();
		o.add( new float[]{ 0, 0, 10, 10 } );
		return o;
	}

	@Test
	void nothingIsRememberedAtFirst() {
		assertEquals( 0, UiRemembered.count() );
	}

	@Test
	void layoutsAreKeptAndFilteredBySize() {
		UiRemembered.add( 160, 355, "boss", true, one() );
		UiRemembered.add( 160, 355, "plain", false, one() );
		UiRemembered.add( 400, 180, "landscape", false, one() );
		assertEquals( 3, UiRemembered.count() );
		assertEquals( 2, UiRemembered.sameSize( 160, 355 ).size() );
		assertEquals( 1, UiRemembered.otherSizes( 160, 355 ) );
		assertEquals( "boss", UiRemembered.sameSize( 160, 355 ).get( 0 ).tag );
		assertTrue( UiRemembered.sameSize( 160, 355 ).get( 0 ).boss );
	}

	@Test
	void onlyTheLastEightAreKept() {
		for (int i = 0; i < 11; i++) UiRemembered.add( 160, 355, "set" + i, false, one() );
		assertEquals( 8, UiRemembered.count() );
		assertEquals( "set3", UiRemembered.sameSize( 160, 355 ).get( 0 ).tag );
		assertEquals( "set10", UiRemembered.sameSize( 160, 355 ).get( 7 ).tag );
	}

	@Test
	void aRememberedSetIsACopyOfWhatWasGiven() {
		List<float[]> o = one();
		UiRemembered.add( 160, 355, "a", false, o );
		o.clear();
		assertEquals( 1, UiRemembered.sameSize( 160, 355 ).get( 0 ).obstacles.size() );
	}

	@Test
	void allObstaclesOfTheSameSizeCanBeJoined() {
		List<float[]> a = one();
		List<float[]> b = new ArrayList<>();
		b.add( new float[]{ 50, 50, 5, 5 } );
		UiRemembered.add( 160, 355, "a", false, a );
		UiRemembered.add( 160, 355, "b", false, b );
		UiRemembered.add( 400, 180, "other", false, b );
		assertEquals( 2, UiRemembered.joined( 160, 355 ).size() );
	}
}
