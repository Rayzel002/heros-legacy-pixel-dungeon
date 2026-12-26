/*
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
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class BrazierArtTest {

	@Test
	void sheetLayoutIsUnlitThenFourLitFramesThenSurge() {
		assertEquals( 0, BrazierArt.FRAME_UNLIT );
		assertArrayEquals( new int[] { 1, 2, 3, 4 }, BrazierArt.litLoop() );
		assertEquals( 5, BrazierArt.FRAME_SURGE );
	}

	@Test
	void unlitStaysUnlitAndNeverSurges() {
		assertEquals( BrazierArt.Show.UNLIT, BrazierArt.show( false, false, false ) );
		assertEquals( BrazierArt.Show.UNLIT, BrazierArt.show( false, false, true ), "a surge asked of an unlit brazier shows nothing" );
	}

	@Test
	void theSurgePlaysOnlyOnTheLightingTransition() {
		assertEquals( BrazierArt.Show.SURGE, BrazierArt.show( false, true, true ) );
		assertEquals( BrazierArt.Show.NONE, BrazierArt.show( true, true, false ), "already burning: nothing restarts" );
		assertEquals( BrazierArt.Show.NONE, BrazierArt.show( true, true, true ), "a second surge on a burning brazier is ignored" );
	}

	@Test
	void aReloadWhileLitGoesStraightToTheLoop() {
		assertEquals( BrazierArt.Show.LOOP, BrazierArt.show( false, true, false ) );
	}

	@Test
	void aLitBrazierGlowsAndAnUnlitOneDoesNot() {
		assertTrue( BrazierArt.haloBrightness( true ) > 0f );
		assertTrue( BrazierArt.haloRadius( true ) > 0f );
		assertEquals( 0f, BrazierArt.haloBrightness( false ), 0.0001f );
	}

	@Test
	void spriteOriginMatchesTheEnginesPlacementForA10x26Sprite() {
		// cell 3 of a 10-wide level: column 3, row 0
		float[] origin = BrazierArt.spriteOrigin( 3, 10 );
		assertEquals( 3.5f * 16 - 5, origin[0], 0.001f );
		assertEquals( 16 - 26 - 5, origin[1], 0.001f, "bottom edge = row bottom less the 5/16 raise" );
	}

	@Test
	void theGlowSitsOverTheHoveringBlocks() {
		float[] glow = BrazierArt.glowCentre( 100f, 200f );
		assertEquals( 105f, glow[0], 0.001f, "horizontally centred" );
		assertTrue( glow[1] > 200f && glow[1] < 200f + 13, "in the upper half, where the blocks hover" );
	}

	@Test
	void theMoteStreamRunsFromTheBrazierToHerAndClamps() {
		assertArrayEquals( new float[] { 10f, 20f }, BrazierArt.streamPoint( 10f, 20f, 110f, 220f, 0f ), 0.001f );
		assertArrayEquals( new float[] { 60f, 120f }, BrazierArt.streamPoint( 10f, 20f, 110f, 220f, BrazierArt.STREAM_TIME / 2 ), 0.001f );
		assertArrayEquals( new float[] { 110f, 220f }, BrazierArt.streamPoint( 10f, 20f, 110f, 220f, 99f ), 0.001f );
		assertArrayEquals( new float[] { 10f, 20f }, BrazierArt.streamPoint( 10f, 20f, 110f, 220f, -1f ), 0.001f );
	}
}
