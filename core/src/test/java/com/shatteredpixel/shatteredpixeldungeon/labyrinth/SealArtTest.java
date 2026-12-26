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

class SealArtTest {

	private static final int[] STANDS = { 100, 200, 300 };

	// ---- stele frame ----

	@Test
	void frameIsWholeWhenDimLitWhenStruckAndBrokenWhenDead() {
		assertEquals( 0, SealArt.frame( false, true ) );
		assertEquals( 1, SealArt.frame( true, true ) );
		assertEquals( 2, SealArt.frame( false, false ) );
		assertEquals( 2, SealArt.frame( true, false ), "a dead seal is broken, lit or not" );
	}

	// ---- orb ----

	@Test
	void orbIsCentredAboveTheSteleWithAThreePixelGap() {
		float stele = 50f, top = 80f;
		assertEquals( stele + 0.5f, SealArt.orbX( stele ), 0.001f, "9 px orb centred on a 10 px stele" );
		assertEquals( top - 9 - 3, SealArt.orbY( top, 0 ), 0.001f, "3 px clear above the stele" );
	}

	@Test
	void orbBobsOnePixelAndNoMore() {
		int low = Integer.MAX_VALUE, high = Integer.MIN_VALUE;
		for (float t = 0; t < 20f; t += 0.05f) {
			int bob = SealArt.bob( t );
			low = Math.min( low, bob );
			high = Math.max( high, bob );
		}
		assertEquals( 0, low );
		assertEquals( 1, high, "both bob positions are reached, and never a second pixel" );
		assertEquals( SealArt.orbY( 80f, 0 ) + 1, SealArt.orbY( 80f, 1 ), 0.001f );
	}

	@Test
	void litOrbAndHaloAreBrighterAndBiggerThanDimOnes() {
		assertTrue( SealArt.haloBrightness( true ) > SealArt.haloBrightness( false ) );
		assertTrue( SealArt.haloRadius( true ) > SealArt.haloRadius( false ) );
		assertTrue( SealArt.orbAlpha( true ) > SealArt.orbAlpha( false ) );
		assertEquals( 1f, SealArt.orbAlpha( true ), 0.001f );
	}

	@Test
	void onlyTheLitSealEmitsMotes() {
		assertTrue( SealArt.emitsMotes( true, true ) );
		assertEquals( false, SealArt.emitsMotes( false, true ) );
		assertEquals( false, SealArt.emitsMotes( true, false ), "a broken seal has no light left" );
	}

	// ---- stumps ----

	@Test
	void stumpsAreTheStandsBehindTheLight() {
		assertArrayEquals( new int[0], SealArt.stumpCells( STANDS, 0, false, true ) );
		assertArrayEquals( new int[] { 100 }, SealArt.stumpCells( STANDS, 1, false, true ) );
		assertArrayEquals( new int[] { 100, 200 }, SealArt.stumpCells( STANDS, 2, false, true ) );
		assertArrayEquals( new int[] { 100, 200, 300 }, SealArt.stumpCells( STANDS, 3, false, true ) );
	}

	@Test
	void stumpsNeverShowOnceSheIsAwakeOrGone() {
		assertArrayEquals( new int[0], SealArt.stumpCells( STANDS, 2, true, true ), "the brazier takes over in phase two" );
		assertArrayEquals( new int[0], SealArt.stumpCells( STANDS, 2, false, false ) );
	}

	@Test
	void stumpsStayInRangeWhateverTheLightIndex() {
		assertArrayEquals( new int[] { 100, 200, 300 }, SealArt.stumpCells( STANDS, 9, false, true ) );
		assertArrayEquals( new int[0], SealArt.stumpCells( STANDS, -4, false, true ) );
		assertArrayEquals( new int[0], SealArt.stumpCells( new int[0], 2, false, true ) );
	}

	@Test
	void stumpsAreExactlyTheStandsWithoutASealStandingAccordingToTheCageRules() {
		for (int light = 0; light <= 3; light++) {
			int[] standing = CageRules.sealsStanding( light, false, true );
			int[] stumps = SealArt.stumpCells( STANDS, light, false, true );
			assertEquals( STANDS.length, standing.length + stumps.length, "light " + light );
		}
	}

	// ---- placement ----

	@Test
	void spriteOriginMatchesWhereTheEngineWouldPlaceIt() {
		int width = 40, cell = 7 * width + 12;
		//CharSprite.worldToCamera: x = (col + 0.5) * 16 - w / 2, y = (row + 1) * 16 - h - 16 * raise
		float[] origin = SealArt.spriteOrigin( cell, width );
		assertEquals( ( 12 + 0.5f ) * 16 - 5f, origin[0], 0.001f );
		assertEquals( ( 7 + 1 ) * 16 - 20f - 16 * ( 5 / 16f ), origin[1], 0.001f );
	}
}
