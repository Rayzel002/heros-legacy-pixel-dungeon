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
import static org.junit.jupiter.api.Assertions.assertSame;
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

//Small stumps and split logs as see-through overlays (GroveStumpTilemap) over the grove floor and its rings.
class GroveStumpsTest {

	private static final int W = SanctuaryLayout.lairWidth( 0 );
	private static final int H = SanctuaryLayout.lairHeight( 0 );

	@Test
	void theSheetIsOneRowOfFiveFrames() throws IOException {
		File file = new File( "src/main/assets/" + GroveStumps.SHEET );
		assertTrue( file.exists(), "missing " + GroveStumps.SHEET );
		BufferedImage sheet = ImageIO.read( file );
		assertEquals( 80, sheet.getWidth() );
		assertEquals( 16, sheet.getHeight() );
	}

	@Test
	void eachStumpStateHasItsFrame() {
		assertEquals( 0, GroveStumps.frame( Terrain.STATUE, false, 80 ) );
		assertEquals( 3, GroveStumps.frame( Terrain.STATUE, false, 10 ) );
		assertEquals( 1, GroveStumps.frame( Terrain.STATUE_SP, false, 80 ) );
		assertEquals( 4, GroveStumps.frame( Terrain.STATUE_SP, false, 10 ) );
		assertEquals( 2, GroveStumps.frame( Terrain.EMPTY_DECO, false, 80 ) );
		assertEquals( 2, GroveStumps.frame( Terrain.EMPTY_DECO, false, 10 ) );
	}

	@Test
	void noSmallStumpOnGiantCellsOrOtherTerrain() {
		assertEquals( -1, GroveStumps.frame( Terrain.STATUE, true, 80 ) );
		assertEquals( -1, GroveStumps.frame( Terrain.STATUE_SP, true, 80 ) );
		assertEquals( -1, GroveStumps.frame( Terrain.EMPTY_DECO, true, 80 ) );
		for (int t : new int[]{ Terrain.EMPTY, Terrain.GRASS, Terrain.HIGH_GRASS, Terrain.WALL, Terrain.LOCKED_DOOR }) {
			assertEquals( -1, GroveStumps.frame( t, false, 80 ) );
		}
	}

	@Test
	void framesForTheLairDrawTheClustersOnly() {
		int[] map = SanctuaryLayout.lairTiles( 0 );
		int[] frames = GroveStumps.frames( map, 0, new byte[map.length] );
		int drawn = 0;
		for (int c = 0; c < map.length; c++) {
			boolean giant = SanctuaryLayout.giantTopLeft( 0, c ) >= 0;
			if (giant) assertEquals( -1, frames[c], "small stump on giant cell " + c );
			if (frames[c] >= 0) {
				drawn++;
				assertTrue( HornfatherRules.isPillar( map[c] ) );
			}
		}
		assertEquals( 8, drawn, "the two clusters' eight stumps" );
	}

	@Test
	void refreshRepicksAStumpThatSplit() {
		int[] map = SanctuaryLayout.lairTiles( 0 );
		byte[] variance = new byte[map.length];
		java.util.Arrays.fill( variance, (byte) 80 );
		int[] frames = GroveStumps.frames( map, 0, variance );
		int stump = 3 * W + 10;
		assertEquals( 1, frames[stump] );
		map[stump] = Terrain.EMPTY_DECO;
		assertTrue( GroveStumps.refresh( frames, map, 0, variance, stump ) );
		assertEquals( 2, frames[stump] );
		assertEquals( false, GroveStumps.refresh( frames, map, 0, variance, stump ) );
		assertEquals( false, GroveStumps.refresh( frames, map, 0, variance, -1 ) );
	}

	private static class Other extends CustomTilemap {
	}

	@Test
	void layersGoRingsThenStumpsThenGiants() {
		List<CustomTilemap> tiles = new ArrayList<>();
		List<CustomTilemap> walls = new ArrayList<>();
		Other other = new Other();
		tiles.add( new GiantStumpTilemap() );
		tiles.add( other );
		tiles.add( new GroveStumpTilemap() );
		tiles.add( new GroveRingTilemap() );

		GroveTiles.ensureLayers( tiles, walls, 0, W, H );
		GroveTiles.ensureLayers( tiles, walls, 0, W, H );

		assertSame( GroveRingTilemap.class, tiles.get( 0 ).getClass() );
		assertSame( GroveStumpTilemap.class, tiles.get( 1 ).getClass() );
		int rings = 0, stumps = 0, giants = 0, spills = 0, lastFloor = -1, firstGiant = -1;
		for (int i = 0; i < tiles.size(); i++) {
			CustomTilemap t = tiles.get( i );
			if (t instanceof GroveRingTilemap) { rings++; lastFloor = Math.max( lastFloor, i ); }
			if (t instanceof GroveStumpTilemap) { stumps++; lastFloor = Math.max( lastFloor, i ); }
			if (t instanceof GiantStumpTilemap) { giants++; if (firstGiant < 0) firstGiant = i; }
			if (t instanceof GiantStumpSpillTilemap) { spills++; if (firstGiant < 0) firstGiant = i; }
		}
		assertEquals( 1, rings );
		assertEquals( 1, stumps );
		assertEquals( 2, giants );
		assertEquals( 2, spills );
		assertTrue( lastFloor < firstGiant, "rings and small stumps lie under the giants" );
		assertTrue( tiles.contains( other ) );
		CustomTilemap stumpLayer = tiles.get( 1 );
		assertEquals( 0, stumpLayer.tileX );
		assertEquals( 0, stumpLayer.tileY );
		assertEquals( W, stumpLayer.tileW );
		assertEquals( H, stumpLayer.tileH );
		int tops = 0;
		for (CustomTilemap t : walls) if (t instanceof GiantStumpTopTilemap) tops++;
		assertEquals( 2, tops );
	}

	@Test
	void noGroveLayersOutsideTheGrove() {
		List<CustomTilemap> tiles = new ArrayList<>();
		List<CustomTilemap> walls = new ArrayList<>();
		tiles.add( new GroveRingTilemap() );
		tiles.add( new GroveStumpTilemap() );
		tiles.add( new GiantStumpTilemap() );
		walls.add( new GiantStumpTopTilemap() );

		GroveTiles.ensureLayers( tiles, walls, 3, 15, 16 );

		assertTrue( tiles.isEmpty() );
		assertTrue( walls.isEmpty() );
	}
}
