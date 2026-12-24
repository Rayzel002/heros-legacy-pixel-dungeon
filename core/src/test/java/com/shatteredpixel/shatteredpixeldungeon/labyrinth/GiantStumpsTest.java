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
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.shatteredpixel.shatteredpixeldungeon.levels.Terrain;
import com.shatteredpixel.shatteredpixeldungeon.tiles.CustomTilemap;

import org.junit.jupiter.api.Test;

import java.awt.image.BufferedImage;
import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

import javax.imageio.ImageIO;

//The giant stump picture: one 2x2 drawing over a giant's four pillar cells, plus a tall top above characters.
class GiantStumpsTest {

	private static final int W = SanctuaryLayout.lairWidth( 0 );
	private static final int H = SanctuaryLayout.lairHeight( 0 );

	private static int cell( int x, int y ) {
		return y * W + x;
	}

	@Test
	void theSheetIsFourQuartersByFiveRows() throws IOException {
		File file = new File( "src/main/assets/" + GiantStumps.SHEET );
		assertTrue( file.exists(), "missing " + GiantStumps.SHEET );
		BufferedImage sheet = ImageIO.read( file );
		assertEquals( 64, sheet.getWidth() );
		assertEquals( 96, sheet.getHeight() );
	}

	@Test
	void eachCellOfAGiantIsOneQuarter() {
		int tl = cell( 3, 3 );
		assertEquals( GiantStumps.NW, GiantStumps.quarter( tl, W, tl ) );
		assertEquals( GiantStumps.NE, GiantStumps.quarter( tl, W, tl + 1 ) );
		assertEquals( GiantStumps.SW, GiantStumps.quarter( tl, W, tl + W ) );
		assertEquals( GiantStumps.SE, GiantStumps.quarter( tl, W, tl + W + 1 ) );
		assertEquals( -1, GiantStumps.quarter( tl, W, tl + 2 ) );
		assertEquals( -1, GiantStumps.quarter( tl, W, tl - W ) );
		assertEquals( -1, GiantStumps.quarter( tl, W, tl - 1 ) );
	}

	@Test
	void groundFramesFollowTheCellsTerrain() {
		for (int q = 0; q < 4; q++) {
			assertEquals( q, GiantStumps.groundFrame( q, Terrain.STATUE ) );
			assertEquals( 4 + q, GiantStumps.groundFrame( q, Terrain.STATUE_SP ) );
			assertEquals( 8 + q, GiantStumps.groundFrame( q, Terrain.EMPTY_DECO ) );
			assertEquals( -1, GiantStumps.groundFrame( q, Terrain.EMPTY ) );
		}
		assertEquals( -1, GiantStumps.groundFrame( -1, Terrain.STATUE ) );
	}

	@Test
	void theTopShowsOverAWholeOrCrackedGiantOnly() {
		assertEquals( 12, GiantStumps.overFrame( 0, Terrain.STATUE ) );
		assertEquals( 13, GiantStumps.overFrame( 1, Terrain.STATUE ) );
		assertEquals( 16, GiantStumps.overFrame( 0, Terrain.STATUE_SP ) );
		assertEquals( 17, GiantStumps.overFrame( 1, Terrain.STATUE_SP ) );
		assertEquals( -1, GiantStumps.overFrame( 0, Terrain.EMPTY_DECO ) );
		assertEquals( -1, GiantStumps.overFrame( 1, Terrain.EMPTY ) );
		assertEquals( -1, GiantStumps.overFrame( 2, Terrain.STATUE ) );
	}

	@Test
	void theStockStatueTopsAreSkippedAboveAndInsideTheGiant() {
		int tl = cell( 3, 3 );
		assertArrayEquals( new int[]{ tl - W, tl - W + 1, tl, tl + 1 }, GiantStumps.wallSkipCells( tl, W ) );
	}

	@Test
	void groveRingsRunOnUnderGiantCells() {
		for (int terrain : new int[]{ Terrain.STATUE, Terrain.STATUE_SP, Terrain.EMPTY_DECO }) {
			int[] map = SanctuaryLayout.lairTiles( 0 );
			for (int tl : SanctuaryLayout.giantTopLefts( 0 )) {
				for (int c : SanctuaryLayout.giantCells( 0, tl )) map[c] = terrain;
			}
			int[] frames = GroveRings.frames( map, W, H, new byte[map.length] );
			int[] floor = SanctuaryLayout.lairTiles( 0 );
			for (int tl : SanctuaryLayout.giantTopLefts( 0 )) {
				for (int c : SanctuaryLayout.giantCells( 0, tl )) floor[c] = Terrain.EMPTY;
			}
			int[] floorFrames = GroveRings.frames( floor, W, H, new byte[map.length] );
			int ringed = 0;
			for (int tl : SanctuaryLayout.giantTopLefts( 0 )) {
				for (int c : SanctuaryLayout.giantCells( 0, tl )) {
					assertEquals( floorFrames[c], frames[c], "ring on giant cell " + c );
					if (frames[c] >= 0) ringed++;
				}
			}
			assertTrue( ringed > 0, "some giant cell lies in a ring band" );
		}
	}

	private static class Other extends CustomTilemap {
	}

	private static List<CustomTilemap> of( Class<?> kind, List<CustomTilemap> tiles ) {
		List<CustomTilemap> found = new ArrayList<>();
		for (CustomTilemap t : tiles) if (kind.isInstance( t )) found.add( t );
		return found;
	}

	@Test
	void ensureAddsOneGroundAndOneTopPerGiant() {
		List<CustomTilemap> tiles = new ArrayList<>();
		List<CustomTilemap> walls = new ArrayList<>();
		Other other = new Other();
		tiles.add( new GroveRingTilemap() );
		tiles.add( new GiantStumpTilemap() );
		walls.add( other );
		walls.add( new GiantStumpTopTilemap() );

		GiantStumpTilemap.ensure( tiles, walls, 0 );
		GiantStumpTilemap.ensure( tiles, walls, 0 );

		List<CustomTilemap> ground = of( GiantStumpTilemap.class, tiles );
		List<CustomTilemap> spills = of( GiantStumpSpillTilemap.class, tiles );
		assertEquals( 2, spills.size() );
		for (int i = 0; i < 2; i++) {
			int[] tl = i == 0 ? new int[]{ 3, 3 } : new int[]{ 10, 10 };
			assertEquals( tl[0] - 1, spills.get( i ).tileX );
			assertEquals( tl[1], spills.get( i ).tileY );
			assertEquals( 4, spills.get( i ).tileW );
			assertEquals( 3, spills.get( i ).tileH );
		}
		List<CustomTilemap> tops = of( GiantStumpTopTilemap.class, walls );
		assertEquals( 2, ground.size() );
		assertEquals( 2, tops.size() );
		assertTrue( tiles.get( 0 ) instanceof GroveRingTilemap, "the rings stay under the giants" );
		assertTrue( walls.contains( other ) );
		int[][] corners = { { 3, 3 }, { 10, 10 } };
		for (int i = 0; i < 2; i++) {
			CustomTilemap g = ground.get( i ), t = tops.get( i );
			assertEquals( corners[i][0], g.tileX );
			assertEquals( corners[i][1], g.tileY );
			assertEquals( 2, g.tileW );
			assertEquals( 2, g.tileH );
			assertEquals( corners[i][0], t.tileX );
			assertEquals( corners[i][1] - 1, t.tileY );
			assertEquals( 2, t.tileW );
			assertEquals( 2, t.tileH );
		}
	}

	@Test
	void ensureAddsNoGiantsOutsideTheGrove() {
		List<CustomTilemap> tiles = new ArrayList<>();
		List<CustomTilemap> walls = new ArrayList<>();
		tiles.add( new GiantStumpTilemap() );
		tiles.add( new GiantStumpSpillTilemap() );
		walls.add( new GiantStumpTopTilemap() );

		GiantStumpTilemap.ensure( tiles, walls, 2 );

		assertTrue( tiles.isEmpty() );
		assertTrue( walls.isEmpty() );
	}

	@Test
	void theSpillSheetIsFourByThree() throws IOException {
		File file = new File( "src/main/assets/" + GiantStumps.SPILL_SHEET );
		assertTrue( file.exists(), "missing " + GiantStumps.SPILL_SHEET );
		BufferedImage sheet = ImageIO.read( file );
		assertEquals( 64, sheet.getWidth() );
		assertEquals( 48, sheet.getHeight() );
	}

	@Test
	void rootsSpillOntoTheEightCellsAroundTheSidesAndBottom() {
		//the window is 4 columns (x-1..x+2) by 3 rows (y..y+2); frames match it cell for cell
		for (int row = 0; row < 3; row++) {
			for (int col = 0; col < 4; col++) {
				boolean middle = row < 2 && col >= 1 && col <= 2;
				assertEquals( middle ? -1 : row * 4 + col, GiantStumps.spillFrame( col, row, Terrain.EMPTY ), col + "," + row );
			}
		}
		assertEquals( 0, GiantStumps.spillFrame( 0, 0, Terrain.GRASS ) );
		assertEquals( 9, GiantStumps.spillFrame( 1, 2, Terrain.FURROWED_GRASS ) );
	}

	@Test
	void spillWindowCellsOffTheMapAreNone() {
		//a 10x6 map; a giant at x=0 puts the window's left column at x=-1
		assertEquals( -1, GiantStumps.spillCell( 0, 0, -1, 2, 10, 6 ) );
		assertEquals( 2 * 10, GiantStumps.spillCell( 1, 0, -1, 2, 10, 6 ) );
		//a giant at the right edge: the window's right column is off the map, not wrapped onto the next row
		assertEquals( -1, GiantStumps.spillCell( 3, 0, 7, 2, 10, 6 ) );
		assertEquals( 2 * 10 + 9, GiantStumps.spillCell( 2, 0, 7, 2, 10, 6 ) );
		//a giant on the last two rows: the spill row below is off the map
		assertEquals( -1, GiantStumps.spillCell( 1, 2, 3, 4, 10, 6 ) );
		assertEquals( 5 * 10 + 4, GiantStumps.spillCell( 1, 1, 3, 4, 10, 6 ) );
		assertEquals( -1, GiantStumps.spillCell( 0, 0, 3, -1, 10, 6 ) );
	}

	@Test
	void noSpillOnWallsDoorsOrStumps() {
		for (int t : new int[]{ Terrain.WALL, Terrain.WALL_DECO, Terrain.DOOR, Terrain.LOCKED_DOOR, Terrain.ENTRANCE,
				Terrain.STATUE, Terrain.STATUE_SP, Terrain.EMPTY_DECO }) {
			assertEquals( -1, GiantStumps.spillFrame( 0, 0, t ), "terrain " + t );
			assertEquals( -1, GiantStumps.spillFrame( 2, 2, t ), "terrain " + t );
		}
		assertEquals( -1, GiantStumps.spillFrame( 4, 0, Terrain.EMPTY ) );
		assertEquals( -1, GiantStumps.spillFrame( 0, 3, Terrain.EMPTY ) );
		assertEquals( -1, GiantStumps.spillFrame( -1, 0, Terrain.EMPTY ) );
	}

	@Test
	void theTextKeyFollowsTheGiantsTerrain() {
		assertEquals( "whole", GiantStumps.textKey( Terrain.STATUE ) );
		assertEquals( "cracked", GiantStumps.textKey( Terrain.STATUE_SP ) );
		assertEquals( null, GiantStumps.textKey( Terrain.EMPTY_DECO ) );
	}
}
