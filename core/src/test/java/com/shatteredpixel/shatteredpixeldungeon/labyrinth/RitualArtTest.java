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

import org.junit.jupiter.api.Test;

class RitualArtTest {

	private static final int W = 20;

	@Test
	void everyLitStandShootsAndWhenNoneIsLitAllThreeDo() {
		assertArrayEquals( new int[]{ 0, 2 }, RitualArt.sources( 0b101, 3 ) );
		assertArrayEquals( new int[]{ 1 }, RitualArt.sources( 0b010, 3 ) );
		assertArrayEquals( new int[]{ 0, 1, 2 }, RitualArt.sources( 0, 3 ), "a debug kill or a phase-one death: every stand gives its light" );
		assertArrayEquals( new int[]{ 0, 1, 2 }, RitualArt.sources( 0b111, 3 ) );
		assertArrayEquals( new int[]{ 0 }, RitualArt.sources( 0b1001, 1 ), "bits past the stands are ignored" );
	}

	@Test
	void theGatherPointHangsAboveTheAltarCentre() {
		int altar = 5 * W + 7;
		float[] point = RitualArt.gatherPoint( altar, W );
		assertEquals( 7 * 16 + 8, point[0], 0.001f, "centred on its column" );
		assertTrue( point[1] < 5 * 16, "above the top of its cell" );
		assertEquals( 5 * 16 - RitualArt.RISE, point[1], 0.001f );
	}

	@Test
	void theLitRuneBreathesSoftlyButNeverGoesDark() {
		float low = 9f, high = -1f;
		for (int i = 0; i < 400; i++) {
			float p = RitualArt.runePulse( i * 0.05f );
			low = Math.min( low, p );
			high = Math.max( high, p );
		}
		assertTrue( low >= RitualArt.PULSE_LOW - 0.001f && low < 0.8f );
		assertTrue( high <= 1.001f && high > 0.95f );
		assertTrue( RitualArt.PULSE_LOW > 0.4f, "a soft pulse, not a flash" );
	}

	@Test
	void theLitRuneSwapsItsTwoFramesEveryHalfBreath() {
		float half = RitualArt.PULSE_PERIOD / 2;
		assertEquals( 0, RitualArt.beat( 0f ) );
		assertEquals( 0, RitualArt.beat( half - 0.01f ) );
		assertEquals( 1, RitualArt.beat( half + 0.01f ) );
		assertEquals( 0, RitualArt.beat( 2 * half + 0.01f ) );
	}

	@Test
	void theHiddenScrollDropsOnlyIfItsSpriteIsStillItsHeapsAndAlive() {
		assertTrue( RitualArt.canDrop( true, true ) );
		assertFalse( RitualArt.canDrop( false, true ), "killed" );
		assertFalse( RitualArt.canDrop( true, false ), "picked up and recycled: no heap" );
	}

	@Test
	void theBallStopsJustAboveTheAltarWhereItCanBeRead() {
		int altar = 5 * W + 7;
		float[] stop = RitualArt.gatherPoint( altar, W );
		assertTrue( stop[1] < 5 * 16, "above the altar cell" );
		assertTrue( stop[1] > 5 * 16 - 20f, "but close enough to be on the same screen as the altar" );
	}
}
