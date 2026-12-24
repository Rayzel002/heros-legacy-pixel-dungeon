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

//The grove sheets written by art/dungeon/grove/pack_grove.py: full Shattered layouts with grove frames over them.
class GroveSheetTest {

	private static final String DIR = "src/main/assets/";

	private static BufferedImage load( String path ) throws IOException {
		File file = new File( DIR + path );
		assertTrue( file.exists(), "missing " + path );
		return ImageIO.read( file );
	}

	//True when the 16x16 frame differs between the two sheets.
	private static boolean differs( BufferedImage a, BufferedImage b, int frame ) {
		int cols = a.getWidth() / 16;
		int x0 = ( frame % cols ) * 16, y0 = ( frame / cols ) * 16;
		for (int y = 0; y < 16; y++) {
			for (int x = 0; x < 16; x++) {
				if (alphaRgb( a.getRGB( x0 + x, y0 + y ) ) != alphaRgb( b.getRGB( x0 + x, y0 + y ) )) return true;
			}
		}
		return false;
	}

	//Fully transparent pixels compare equal whatever their colour bits.
	private static int alphaRgb( int argb ) {
		return ( argb >>> 24 ) == 0 ? 0 : argb;
	}

	private static boolean clear( BufferedImage a, int frame ) {
		int cols = a.getWidth() / 16;
		int x0 = ( frame % cols ) * 16, y0 = ( frame / cols ) * 16;
		for (int y = 0; y < 16; y++) {
			for (int x = 0; x < 16; x++) {
				if (( a.getRGB( x0 + x, y0 + y ) >>> 24 ) != 0) return false;
			}
		}
		return true;
	}

	@Test
	void theGroveSheetHasTheSewerSheetsLayout() throws IOException {
		BufferedImage grove = load( "environment/custom_tiles/labyrinth_grove.png" );
		BufferedImage sewers = load( "environment/tiles_sewers.png" );

		assertEquals( sewers.getWidth(), grove.getWidth() );
		assertEquals( sewers.getHeight(), grove.getHeight() );
	}

	@Test
	void theGroveSheetCarriesGroveFramesAndDoorsAndKeepsTheOtherSewerDoors() throws IOException {
		BufferedImage grove = load( "environment/custom_tiles/labyrinth_grove.png" );
		BufferedImage sewers = load( "environment/tiles_sewers.png" );

		int[] grovePainted = { DungeonTileSheet.FLOOR, DungeonTileSheet.FLOOR_ALT_1, DungeonTileSheet.FLOOR_ALT_2,
				DungeonTileSheet.FLOOR_DECO, DungeonTileSheet.GRASS, DungeonTileSheet.RAISED_WALL,
				DungeonTileSheet.RAISED_WALL_ALT, DungeonTileSheet.RAISED_WALL_DECO, DungeonTileSheet.RAISED_STATUE,
				DungeonTileSheet.RAISED_STATUE_SP, DungeonTileSheet.RAISED_HIGH_GRASS, DungeonTileSheet.WALLS_INTERNAL + 15,
				DungeonTileSheet.STATUE_OVERHANG, DungeonTileSheet.HIGH_GRASS_OVERHANG, DungeonTileSheet.FLAT_WALL,
				//the grove doors: raised door, open and locked (112-114), their lintels (224-225), flat doors (56-58)
				DungeonTileSheet.RAISED_DOOR, DungeonTileSheet.RAISED_DOOR_OPEN, DungeonTileSheet.RAISED_DOOR_LOCKED,
				DungeonTileSheet.DOOR_OVERHANG, DungeonTileSheet.DOOR_OVERHANG_OPEN,
				DungeonTileSheet.FLAT_DOOR, DungeonTileSheet.FLAT_DOOR_OPEN, DungeonTileSheet.FLAT_DOOR_LOCKED };
		for (int frame : grovePainted) {
			assertTrue( differs( grove, sewers, frame ), "slot " + frame + " still holds the sewer art" );
		}
		java.util.List<Integer> sewerKept = new java.util.ArrayList<>( java.util.Arrays.asList(
				DungeonTileSheet.ENTRANCE, DungeonTileSheet.EMBERS,
				//crystal doors (115, 226, 229, 59)
				DungeonTileSheet.RAISED_DOOR_CRYSTAL, DungeonTileSheet.DOOR_OVERHANG_CRYSTAL,
				DungeonTileSheet.DOOR_SIDEWAYS_CRYSTAL, DungeonTileSheet.FLAT_DOOR_CRYSTAL,
				//sideways doors (116, 227, 228)
				DungeonTileSheet.RAISED_DOOR_SIDEWAYS, DungeonTileSheet.DOOR_SIDEWAYS, DungeonTileSheet.DOOR_SIDEWAYS_LOCKED,
				//wall above a door (88-91, 104)
				DungeonTileSheet.RAISED_WALL_DOOR, DungeonTileSheet.RAISED_WALL_DOOR + 1, DungeonTileSheet.RAISED_WALL_DOOR + 2,
				DungeonTileSheet.RAISED_WALL_DOOR + 3, DungeonTileSheet.RAISED_WALL_DOOR + 16 ) );
		//the sideways door overhangs (208-223)
		for (int i = 0; i < 16; i++) sewerKept.add( DungeonTileSheet.DOOR_SIDEWAYS_OVERHANG + i );
		for (int frame : sewerKept) {
			assertFalse( differs( grove, sewers, frame ), "slot " + frame + " should keep the sewer art" );
		}
	}

	@Test
	void theRingSheetHoldsFourLayersOfThirtyTwoBands() throws IOException {
		BufferedImage rings = load( "environment/custom_tiles/labyrinth_grove_rings.png" );

		assertEquals( 256, rings.getWidth() );
		assertEquals( 128, rings.getHeight() );
		//each layer (litter 32, fern 64, trampled 96) is the bare band with something on top
		BufferedImage bare = frame( rings, 0 );
		for (int layer = 32; layer < 128; layer += 32) {
			assertTrue( differs( bare, frame( rings, layer ), 0 ), "layer " + layer );
		}
	}

	private static BufferedImage frame( BufferedImage sheet, int index ) {
		int cols = sheet.getWidth() / 16;
		return sheet.getSubimage( ( index % cols ) * 16, ( index / cols ) * 16, 16, 16 );
	}

	@Test
	void theRaisedSheetCarriesGroveFernsInRegionZero() throws IOException {
		BufferedImage grove = load( "environment/custom_tiles/labyrinth_grove_raised.png" );
		BufferedImage stock = load( "environment/raised_terrain.png" );

		assertEquals( stock.getWidth(), grove.getWidth() );
		assertEquals( stock.getHeight(), grove.getHeight() );
		for (int frame = 0; frame < 4; frame++) assertTrue( differs( grove, stock, frame ), "raised slot " + frame );
		//the other regions keep Shattered's grass
		for (int frame = 8; frame < 12; frame++) assertFalse( differs( grove, stock, frame ), "raised slot " + frame );
	}

	@Test
	void theFeatureSheetDropsTheSewerStatueAndGrassAndKeepsTrapsAndPlants() throws IOException {
		BufferedImage grove = load( "environment/custom_tiles/labyrinth_grove_features.png" );
		BufferedImage stock = load( "environment/terrain_features.png" );

		assertEquals( stock.getWidth(), grove.getWidth() );
		assertEquals( stock.getHeight(), grove.getHeight() );
		//stage 0: the statue double is gone, so cracked and whole stumps show as the tiles sheet draws them
		assertTrue( clear( grove, 136 ) );
		for (int frame = 128; frame < 134; frame++) assertTrue( differs( grove, stock, frame ), "feature " + frame );
		//traps (rows 0-6), plants (row 7) and the deeper stages are Shattered's
		for (int frame = 0; frame < 128; frame++) assertFalse( differs( grove, stock, frame ), "feature " + frame );
		for (int frame = 144; frame < 256; frame++) assertFalse( differs( grove, stock, frame ), "feature " + frame );
		//the rest of stage 0 is Shattered's too; crystal doors (141) keep the stock overlay
		for (int frame : new int[]{ 134, 135, 137, 138, 141, 142, 143 }) {
			assertFalse( differs( grove, stock, frame ), "feature " + frame );
		}
	}

	//TerrainFeaturesTilemap draws 139 (DOOR) and 140 (LOCKED_DOOR) over a door between two walls. In the grove
	//they are the grove door from the tiles sheet (raised door 112, locked 114) seen through Shattered's own cut-out,
	//as Shattered's features door is a copy of its tile door, so no sewer door shows over a grove door.
	@Test
	void theFeatureDoorsAreTheGroveDoorsThroughTheStockCutOut() throws IOException {
		BufferedImage features = load( "environment/custom_tiles/labyrinth_grove_features.png" );
		BufferedImage stock = load( "environment/terrain_features.png" );
		BufferedImage tiles = load( "environment/custom_tiles/labyrinth_grove.png" );

		int[][] pairs = { { 139, DungeonTileSheet.RAISED_DOOR }, { 140, DungeonTileSheet.RAISED_DOOR_LOCKED } };
		for (int[] pair : pairs) {
			BufferedImage got = frame( features, pair[0] ), cut = frame( stock, pair[0] ), door = frame( tiles, pair[1] );
			assertTrue( differs( features, stock, pair[0] ), "feature " + pair[0] + " still holds the sewer door" );
			int shown = 0;
			for (int y = 0; y < 16; y++) {
				for (int x = 0; x < 16; x++) {
					int mask = cut.getRGB( x, y ) >>> 24;
					if (mask == 0) {
						assertEquals( 0, got.getRGB( x, y ) >>> 24, "feature " + pair[0] + " outside the cut-out at " + x + "," + y );
					} else {
						shown++;
						assertEquals( door.getRGB( x, y ), got.getRGB( x, y ), "feature " + pair[0] + " at " + x + "," + y );
					}
				}
			}
			assertTrue( shown > 0, "feature " + pair[0] + " cut-out is empty" );
		}
	}
}
