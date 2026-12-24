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

import com.shatteredpixel.shatteredpixeldungeon.tiles.DungeonTileSheet;

import org.junit.jupiter.api.Test;

import java.awt.image.BufferedImage;
import java.io.File;
import java.io.IOException;

import javax.imageio.ImageIO;

//The hall sheets written by art/dungeon/sanctuary/pack_hall.py: Shattered's city layout with hewn-rock frames over
//it, a strip of 16x16 parts for the hall's tilemaps, and the light shaft.
class HallSheetTest {

	private static final String DIR = "src/main/assets/environment/custom_tiles/";

	private static BufferedImage load( String name ) throws IOException {
		File file = new File( DIR + name );
		assertTrue( file.exists(), "missing " + name );
		return ImageIO.read( file );
	}

	private static BufferedImage frame( BufferedImage sheet, int index ) {
		int cols = sheet.getWidth() / 16;
		return sheet.getSubimage( ( index % cols ) * 16, ( index / cols ) * 16, 16, 16 );
	}

	private static boolean same( BufferedImage a, BufferedImage b ) {
		for (int y = 0; y < 16; y++) {
			for (int x = 0; x < 16; x++) {
				int pa = a.getRGB( x, y ), pb = b.getRGB( x, y );
				if (( pa >>> 24 ) == 0 && ( pb >>> 24 ) == 0) continue;
				if (pa != pb) return false;
			}
		}
		return true;
	}

	private static boolean clear( BufferedImage a ) {
		for (int y = 0; y < a.getHeight(); y++) {
			for (int x = 0; x < a.getWidth(); x++) {
				if (( a.getRGB( x, y ) >>> 24 ) != 0) return false;
			}
		}
		return true;
	}

	@Test
	void theHallSheetHasTheCitySheetsLayout() throws IOException {
		BufferedImage hall = load( "labyrinth_hall.png" );
		BufferedImage city = ImageIO.read( new File( "src/main/assets/environment/tiles_city.png" ) );

		assertEquals( city.getWidth(), hall.getWidth() );
		assertEquals( city.getHeight(), hall.getHeight() );
	}

	@Test
	void theHallSheetCarriesHewnFramesOverTheCityOnes() throws IOException {
		BufferedImage hall = load( "labyrinth_hall.png" );
		BufferedImage city = ImageIO.read( new File( "src/main/assets/environment/tiles_city.png" ) );

		int[] painted = { DungeonTileSheet.FLOOR, DungeonTileSheet.FLOOR_ALT_1, DungeonTileSheet.FLOOR_ALT_2,
				DungeonTileSheet.FLOOR_DECO, DungeonTileSheet.FLOOR_DECO_ALT, DungeonTileSheet.FLOOR_SP,
				DungeonTileSheet.FLOOR_SP_ALT, DungeonTileSheet.ENTRANCE, DungeonTileSheet.EXIT,
				DungeonTileSheet.RAISED_WALL, DungeonTileSheet.RAISED_WALL + 3, DungeonTileSheet.RAISED_WALL_DECO,
				DungeonTileSheet.RAISED_WALL_ALT, DungeonTileSheet.RAISED_WALL_DECO_ALT + 3,
				DungeonTileSheet.WALLS_INTERNAL + 1, DungeonTileSheet.WALLS_INTERNAL + 15,
				DungeonTileSheet.WALL_OVERHANG, DungeonTileSheet.WALL_OVERHANG + 3,
				DungeonTileSheet.WALL_OVERHANG_DECO, DungeonTileSheet.WALL_OVERHANG_DECO + 3,
				DungeonTileSheet.FLAT_WALL, DungeonTileSheet.FLAT_WALL_DECO,
				DungeonTileSheet.FLAT_WALL_ALT, DungeonTileSheet.FLAT_WALL_DECO_ALT };
		for (int slot : painted) {
			assertFalse( same( frame( hall, slot ), frame( city, slot ) ), "slot " + slot + " still holds the city art" );
		}
	}

	@Test
	void theSlotNumbersTheHallPackerWritesMatchShatteredsTileSheet() {
		assertEquals( 0, DungeonTileSheet.FLOOR );
		assertEquals( 16, DungeonTileSheet.ENTRANCE );
		assertEquals( 17, DungeonTileSheet.EXIT );
		assertEquals( 80, DungeonTileSheet.RAISED_WALL );
		assertEquals( 84, DungeonTileSheet.RAISED_WALL_DECO );
		assertEquals( 96, DungeonTileSheet.RAISED_WALL_ALT );
		assertEquals( 100, DungeonTileSheet.RAISED_WALL_DECO_ALT );
		assertEquals( 144, DungeonTileSheet.WALLS_INTERNAL );
		assertEquals( 192, DungeonTileSheet.WALL_OVERHANG );
		assertEquals( 196, DungeonTileSheet.WALL_OVERHANG_DECO );
		assertEquals( 48, DungeonTileSheet.FLAT_WALL );
		assertEquals( 49, DungeonTileSheet.FLAT_WALL_DECO );
		assertEquals( 52, DungeonTileSheet.FLAT_WALL_ALT );
		assertEquals( 53, DungeonTileSheet.FLAT_WALL_DECO_ALT );
	}

	@Test
	void thePartsSheetIsSixteenFramesWideAndHoldsTheBigPieces() throws IOException {
		BufferedImage parts = load( "labyrinth_hall_parts.png" );

		assertEquals( 256, parts.getWidth() );
		assertEquals( 0, parts.getHeight() % 16 );
		int frames = ( parts.getWidth() / 16 ) * ( parts.getHeight() / 16 );
		//3 raw floors, 2 steps, 3 faces, 4 candles, 12 statue frames, 2 braziers, 6 gates of 9, 10 altar, 9 stair
		assertTrue( frames >= HallTiles.FRAMES, "only " + frames + " frames" );
	}

	@Test
	void everyPieceHasAtLeastOneDrawnFrame() throws IOException {
		BufferedImage parts = load( "labyrinth_hall_parts.png" );

		for (int piece = 0; piece < 6; piece++) {
			boolean any = false;
			for (int i = 0; i < 9; i++) any |= !clear( frame( parts, 26 + piece * 9 + i ) );
			assertTrue( any, "gate " + piece + " is blank" );
		}
		boolean altar = false, stair = false;
		for (int i = 0; i < 10; i++) altar |= !clear( frame( parts, 80 + i ) );
		for (int i = 0; i < 9; i++) stair |= !clear( frame( parts, 90 + i ) );
		assertTrue( altar );
		assertTrue( stair );
	}

	@Test
	void theSevenFloorPicturesAreAppendedAndDrawn() throws IOException {
		BufferedImage parts = load( "labyrinth_hall_parts.png" );

		for (int i = 0; i < 7; i++) assertFalse( clear( frame( parts, HallTiles.FLOOR + i ) ), "floor " + i );
		for (int i = 0; i < 3; i++) assertFalse( clear( frame( parts, HallTiles.RAW + i ) ), "raw " + i );
	}

	@Test
	void theLightShaftIsAnEightyBySixtyFourBeam() throws IOException {
		BufferedImage shaft = load( "labyrinth_hall_shaft.png" );

		assertEquals( 80, shaft.getWidth() );
		assertEquals( 64, shaft.getHeight() );
		assertFalse( clear( shaft ) );
	}
}
