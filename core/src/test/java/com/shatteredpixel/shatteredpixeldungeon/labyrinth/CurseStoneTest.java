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

import org.junit.jupiter.api.Test;

class CurseStoneTest {

	private static final int W = 6;

	@Test
	void frameIsSubTileTimesSixteenPlusTheTaperMask() {
		assertEquals( 0, CurseStone.frame( 0, 0, 0 ) );
		assertEquals( 15, CurseStone.frame( 0, 0, 15 ) );
		assertEquals( MotherRoomTiles.floorFrame( 5, 6 ) * 16 + 5, CurseStone.frame( 5, 6, 5 ) );
		assertEquals( 255, CurseStone.frame( 3, 3, 15 ) );
		for (int x = 0; x < 4; x++) for (int y = 0; y < 4; y++) for (int m = 0; m < 16; m++) {
			int f = CurseStone.frame( x, y, m );
			assertTrue( f >= 0 && f < CurseStone.WARN_BASE, "a curse frame stays before the warnings" );
		}
	}

	@Test
	void taperMaskMarksEverySideThatBordersCleanStone() {
		boolean[] cursed = new boolean[W * 4];
		int c = 2 * W + 2;
		cursed[c] = true;
		assertEquals( CurseStone.LEFT | CurseStone.RIGHT | CurseStone.TOP | CurseStone.BOTTOM, CurseStone.cleanMask( cursed, W, c ),
				"a lone tile tapers on all four sides" );
		cursed[c + 1] = true;
		assertEquals( CurseStone.LEFT | CurseStone.TOP | CurseStone.BOTTOM, CurseStone.cleanMask( cursed, W, c ) );
		assertEquals( CurseStone.RIGHT | CurseStone.TOP | CurseStone.BOTTOM, CurseStone.cleanMask( cursed, W, c + 1 ) );
		cursed[c - W] = true;
		cursed[c + W] = true;
		cursed[c - 1] = true;
		assertEquals( 0, CurseStone.cleanMask( cursed, W, c ), "surrounded: veins run on into the neighbours" );
	}

	@Test
	void theMapEdgeCountsAsCleanAndRowsNeverWrap() {
		boolean[] cursed = new boolean[W * 3];
		cursed[W - 1] = true;          //right end of row 0
		cursed[W] = true;              //left end of row 1, not its neighbour
		assertTrue( ( CurseStone.cleanMask( cursed, W, W - 1 ) & CurseStone.RIGHT ) != 0 );
		assertTrue( ( CurseStone.cleanMask( cursed, W, W ) & CurseStone.LEFT ) != 0 );
		assertTrue( ( CurseStone.cleanMask( cursed, W, W - 1 ) & CurseStone.TOP ) != 0 );
	}

	@Test
	void framesAreMinusOneOffTheCurse() {
		boolean[] cursed = new boolean[W * 3];
		cursed[W + 1] = true;
		cursed[W + 2] = true;
		int[] frames = CurseStone.frames( cursed, W );
		assertEquals( cursed.length, frames.length );
		for (int c = 0; c < cursed.length; c++) {
			if (!cursed[c]) assertEquals( -1, frames[c] );
		}
		assertEquals( CurseStone.frame( 1, 1, CurseStone.LEFT | CurseStone.TOP | CurseStone.BOTTOM ), frames[W + 1] );
		assertEquals( CurseStone.frame( 2, 1, CurseStone.RIGHT | CurseStone.TOP | CurseStone.BOTTOM ), frames[W + 2] );
	}

	@Test
	void warningFramesFollowTheCurseFramesOnePerSubTile() {
		assertEquals( 256, CurseStone.WARN_BASE );
		assertEquals( 256, CurseStone.warnFrame( 0, 0 ) );
		assertEquals( 256 + MotherRoomTiles.floorFrame( 6, 3 ), CurseStone.warnFrame( 6, 3 ) );
		assertEquals( 271, CurseStone.warnFrame( 3, 3 ) );
		assertEquals( 272, CurseStone.FRAMES, "16 x 16 tapered + 16 warnings" );
	}

	@Test
	void warningPulseStaysBetweenItsBoundsAndReachesBoth() {
		float low = 1f, high = 0f;
		for (float t = 0; t < 10f; t += 0.01f) {
			float a = CurseStone.warnAlpha( t );
			assertTrue( a >= CurseStone.WARN_MIN - 1e-4f && a <= CurseStone.WARN_MAX + 1e-4f, "t " + t + " a " + a );
			low = Math.min( low, a );
			high = Math.max( high, a );
		}
		assertEquals( CurseStone.WARN_MIN, low, 0.01f );
		assertEquals( CurseStone.WARN_MAX, high, 0.01f );
		assertTrue( CurseStone.WARN_MAX < PoolRules.PUDDLE_BASE, "a warning is weaker than the curse itself" );
	}

	@Test
	void curseTilesDrawSolidAndGlowVioletInASlowPulse() {
		assertEquals( 1f, PoolRules.PUDDLE_BASE, 0.0001f, "the cursed stone is drawn at full alpha" );
		float low = 1f, high = 0f;
		for (float t = 0; t < 10f; t += 0.01f) {
			float g = PoolRules.curseGlow( t );
			assertTrue( g >= PoolRules.CURSE_GLOW_MIN - 1e-4f && g <= PoolRules.CURSE_GLOW_MAX + 1e-4f, "t " + t );
			low = Math.min( low, g );
			high = Math.max( high, g );
		}
		assertEquals( PoolRules.CURSE_GLOW_MIN, low, 0.01f );
		assertEquals( PoolRules.CURSE_GLOW_MAX, high, 0.01f );
		assertTrue( PoolRules.CURSE_GLOW_MAX <= 0.4f, "a tint, never a flood of violet" );
		assertTrue( PoolRules.CURSE_GLOW_PERIOD >= 1.5f && PoolRules.CURSE_GLOW_PERIOD <= 2f );
		assertEquals( PoolRules.curseGlow( 0.3f ), PoolRules.curseGlow( 0.3f + PoolRules.CURSE_GLOW_PERIOD ), 1e-4f, "periodic" );
	}

	@Test
	void flashedCellsArePublishedForTheirWispsAndClearedAfter() {
		FadingCurse.publishFlashing( new int[]{ 2, 5, 99 }, 10 );
		assertTrue( FadingCurse.flashing( 2 ) );
		assertTrue( FadingCurse.flashing( 5 ) );
		assertTrue( !FadingCurse.flashing( 3 ) && !FadingCurse.flashing( 99 ) && !FadingCurse.flashing( -1 ) );
		FadingCurse.publishFlashing( new int[0], 10 );
		assertTrue( !FadingCurse.flashing( 2 ) );
	}

	@Test
	void flashFramesTaperAgainstTheFlashedSet() {
		int[] cells = { W + 1, W + 2, 2 * W + 4 };
		int[] frames = FadingCurse.flashFrames( cells, W * 3, W );
		boolean[] set = new boolean[W * 3];
		for (int c : cells) set[c] = true;
		int[] expected = CurseStone.frames( set, W );
		for (int c = 0; c < frames.length; c++) assertEquals( expected[c], frames[c], "cell " + c );
		assertEquals( W * 3, FadingCurse.flashFrames( new int[0], W * 3, W ).length );
		int[] outOfRange = FadingCurse.flashFrames( new int[]{ -1, W * 3 + 5 }, W * 3, W );
		for (int f : outOfRange) assertEquals( -1, f, "cells off the map are ignored" );
	}
}
