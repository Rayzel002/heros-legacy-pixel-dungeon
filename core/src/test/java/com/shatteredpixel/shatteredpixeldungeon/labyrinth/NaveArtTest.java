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

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.shatteredpixel.shatteredpixeldungeon.levels.Terrain;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

class NaveArtTest {

	@AfterEach
	void reset() {
		MotherView.publishReveal( new int[0], 0f );
	}

	// ---- safe-tile circle ----

	@Test
	void circleShowsOnlyWhileTheHeroStandsOnASafeCell() {
		assertEquals( -1, NaveArt.circleFrame( false, false ), "off the causeway there is no circle" );
		assertEquals( -1, NaveArt.circleFrame( false, true ) );
		assertEquals( NaveArt.FRAME_LIT, NaveArt.circleFrame( true, false ) );
		assertEquals( NaveArt.FRAME_LIT1, NaveArt.circleFrame( true, true ) );
	}

	@Test
	void pulseFlipsEveryHalfSecond() {
		assertFalse( NaveArt.pulseAlt( 0f ) );
		assertFalse( NaveArt.pulseAlt( 0.49f ) );
		assertTrue( NaveArt.pulseAlt( 0.51f ) );
		assertTrue( NaveArt.pulseAlt( 0.99f ) );
		assertFalse( NaveArt.pulseAlt( 1.01f ) );
		assertFalse( NaveArt.pulseAlt( -3f ) == NaveArt.pulseAlt( -3.4f ), "negative time still alternates" );
	}

	// ---- reveal ----

	@Test
	void revealShowsBeforeUntilAndNotAfter() {
		assertTrue( NaveArt.revealed( 10f, 12f ) );
		assertFalse( NaveArt.revealed( 12f, 12f ), "the turn it ends it is gone" );
		assertFalse( NaveArt.revealed( 13f, 12f ) );
	}

	@Test
	void revealStaysOneTurnAndEndsAfterTwoTurns() {
		float end = NaveArt.revealEnd( 10f );
		assertEquals( 12f, end, 0.001f );
		assertTrue( NaveArt.revealed( 11f, end ), "still shown one turn later" );
		assertTrue( NaveArt.revealed( 11.9f, end ) );
		assertFalse( NaveArt.revealed( 12f, end ), "gone after two turns" );
	}

	@Test
	void revealEndFollowsTheGameClockWhenTimeIsFixed() {
		MotherView.publishReveal( new int[] { 7 }, NaveArt.revealEnd( 50f ) );
		MotherView.shiftReveal( 48f );
		assertTrue( MotherView.revealedCell( 7, 3f ), "game time is now 2 + 1" );
		assertFalse( MotherView.revealedCell( 7, 4f ), "still ends two turns after it was shown" );
	}

	@Test
	void shiftingWithNothingPublishedChangesNothing() {
		MotherView.shiftReveal( 10f );
		assertFalse( MotherView.revealedCell( 7, 0f ) );
	}

	@Test
	void publishedRevealIsPerCellAndExpires() {
		int[] cells = { 40, 41 };
		MotherView.publishReveal( cells, 12f );
		cells[0] = 99;
		assertTrue( MotherView.revealedCell( 40, 11f ), "a copy was published" );
		assertTrue( MotherView.revealedCell( 41, 11f ) );
		assertFalse( MotherView.revealedCell( 99, 11f ) );
		assertFalse( MotherView.revealedCell( 40, 12f ), "expired" );
		assertFalse( MotherView.revealedCell( -1, 11f ) );
	}

	// ---- islands ----

	@Test
	void islandPieceFollowsItsIslandNeighbours() {
		assertEquals( NaveArt.PIECE_LEFT, NaveArt.islandPiece( false, true ) );
		assertEquals( NaveArt.PIECE_RIGHT, NaveArt.islandPiece( true, false ) );
		assertEquals( NaveArt.PIECE_MID, NaveArt.islandPiece( true, true ) );
		assertEquals( NaveArt.PIECE_MID, NaveArt.islandPiece( false, false ), "a lone cell uses the middle piece" );
	}

	@Test
	void islandFramesAreTheNineSheetFramesAfterTheCircles() {
		assertEquals( 3, NaveArt.islandFrame( NaveArt.PIECE_LEFT, NaveArt.STATE_PLAIN ) );
		assertEquals( 4, NaveArt.islandFrame( NaveArt.PIECE_RIGHT, NaveArt.STATE_PLAIN ) );
		assertEquals( 5, NaveArt.islandFrame( NaveArt.PIECE_MID, NaveArt.STATE_PLAIN ) );
		assertEquals( 6, NaveArt.islandFrame( NaveArt.PIECE_LEFT, NaveArt.STATE_LIT ) );
		assertEquals( 10, NaveArt.islandFrame( NaveArt.PIECE_RIGHT, NaveArt.STATE_LIT1 ) );
		assertEquals( 11, NaveArt.islandFrame( NaveArt.PIECE_MID, NaveArt.STATE_LIT1 ) );
	}

	@Test
	void islandsPulseWhileSheLivesAndStayPlainAfter() {
		assertEquals( NaveArt.STATE_LIT, NaveArt.islandState( true, false ) );
		assertEquals( NaveArt.STATE_LIT1, NaveArt.islandState( true, true ) );
		assertEquals( NaveArt.STATE_PLAIN, NaveArt.islandState( false, false ) );
		assertEquals( NaveArt.STATE_PLAIN, NaveArt.islandState( false, true ) );
	}

	@Test
	void dropIsClampedToZeroThroughSixPixelsAndIsRaysPick() {
		assertEquals( 4, NaveArt.ISLAND_DROP_PX );
		assertEquals( 0, NaveArt.clampDrop( -4 ) );
		assertEquals( 3, NaveArt.clampDrop( 3 ) );
		assertEquals( 6, NaveArt.clampDrop( 6 ) );
		assertEquals( 6, NaveArt.clampDrop( 40 ) );
	}

	@Test
	void everyIslandCellGetsAPieceFromTheLayoutAndOthersGetNone() {
		int w = SanctuaryLayout.lairWidth( 1 );
		boolean[] islands = new boolean[w * SanctuaryLayout.lairHeight( 1 )];
		for (int c : SanctuaryLayout.islandCells( 1 )) islands[c] = true;
		int lefts = 0, rights = 0;
		for (int c = 0; c < islands.length; c++) {
			int frame = NaveArt.islandFrameAt( islands, w, c, true, false );
			if (!islands[c]) {
				assertEquals( -1, frame, "no piece off the islands" );
			} else {
				assertTrue( frame >= NaveArt.ISLAND_FIRST && frame < NaveArt.ISLAND_FIRST + 9 );
				if (frame == NaveArt.islandFrame( NaveArt.PIECE_LEFT, NaveArt.STATE_LIT )) lefts++;
				if (frame == NaveArt.islandFrame( NaveArt.PIECE_RIGHT, NaveArt.STATE_LIT )) rights++;
			}
		}
		assertEquals( 2, lefts, "each of the two islands has a left end" );
		assertEquals( 2, rights, "and a right end" );
	}

	@Test
	void islandEdgeCellsDoNotWrapToTheNextRow() {
		int w = 5;
		boolean[] islands = new boolean[w * 2];
		islands[4] = true;
		islands[5] = true;
		assertEquals( NaveArt.islandFrame( NaveArt.PIECE_MID, NaveArt.STATE_PLAIN ), NaveArt.islandFrameAt( islands, w, 4, false, false ) );
		assertEquals( NaveArt.islandFrame( NaveArt.PIECE_MID, NaveArt.STATE_PLAIN ), NaveArt.islandFrameAt( islands, w, 5, false, false ) );
	}

	// ---- terrain ----

	@Test
	void islandsAreBareFloorWithNoShoreLipAndStillWalkable() {
		int[] tiles = SanctuaryLayout.lairTiles( 1 );
		for (int c : SanctuaryLayout.islandCells( 1 )) {
			assertEquals( Terrain.EMPTY_SP, tiles[c], "no shore lip: EMPTY_SP is not water-stitched" );
			assertTrue( ( Terrain.flags[Terrain.EMPTY_SP] & Terrain.PASSABLE ) != 0 );
			assertTrue( SanctuaryLayout.isIsland( 1, c ) );
		}
	}

	//The island frames carry no water of their own: the dais is a ground layer drawn lower than its cell, so a baked-in backdrop
	//would hide the real water and the curse layers in the 4 px it overhangs into the next row.
	@Test
	void islandFramesAreTransparentAroundTheDais() throws Exception {
		java.awt.image.BufferedImage sheet = javax.imageio.ImageIO.read(
				new java.io.File( "src/main/assets/environment/custom_tiles/labyrinth_mother_nave.png" ) );
		int firstIsland = 3, frames = 9, transparent = 0;
		for (int f = firstIsland; f < firstIsland + frames; f++) {
			for (int y = 0; y < 16; y++) {
				for (int x = 0; x < 16; x++) {
					int argb = sheet.getRGB( f * 16 + x, y );
					if ((argb >>> 24) == 0) transparent++;
					else assertTrue( ( argb & 0xFFFFFF ) != 0x312b38 && ( argb & 0xFFFFFF ) != 0x4f4860, "water backdrop in frame " + f );
				}
			}
		}
		assertTrue( transparent > 0 );
	}
}
