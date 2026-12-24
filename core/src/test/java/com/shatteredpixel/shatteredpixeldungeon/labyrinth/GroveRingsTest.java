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
import static org.junit.jupiter.api.Assumptions.assumeTrue;

import com.shatteredpixel.shatteredpixeldungeon.levels.Terrain;

import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.List;

class GroveRingsTest {

	//# wall, . floor; out-of-map counts as wall
	private static int[] parse( String... rows ) {
		int w = rows[0].length();
		int[] map = new int[w * rows.length];
		for (int y = 0; y < rows.length; y++) {
			for (int x = 0; x < w; x++) {
				char c = rows[y].charAt( x );
				map[y * w + x] = c == '#' ? Terrain.WALL : c == 'o' ? Terrain.STATUE : Terrain.EMPTY;
			}
		}
		return map;
	}

	private static final String[] ROOM = {
			"#########",
			"#.......#",
			"#.......#",
			"#.......#",
			"#.......#",
			"#.......#",
			"#.......#",
			"#.......#",
			"#########"
	};

	private static final int RW = 9, RH = 9;

	private static boolean[] walls( int[] map ) {
		return GroveRings.wallMap( map );
	}

	@Test
	void distanceIsOneNextToAWallTwoOneStepInAndZeroFurther() {
		boolean[] wall = walls( parse( ROOM ) );

		assertEquals( 1, GroveRings.distance( wall, RW, RH, 1 * RW + 1 ) );
		assertEquals( 1, GroveRings.distance( wall, RW, RH, 4 * RW + 7 ) );
		assertEquals( 2, GroveRings.distance( wall, RW, RH, 4 * RW + 2 ) );
		assertEquals( 2, GroveRings.distance( wall, RW, RH, 2 * RW + 2 ) );
		assertEquals( 0, GroveRings.distance( wall, RW, RH, 4 * RW + 4 ) );
		assertEquals( 0, GroveRings.distance( wall, RW, RH, 3 * RW + 3 ) );
	}

	@Test
	void outsideTheMapCountsAsWall() {
		int[] map = parse( ".....", ".....", "....." );
		boolean[] wall = walls( map );

		assertEquals( 1, GroveRings.distance( wall, 5, 3, 0 ) );
		assertEquals( 2, GroveRings.distance( wall, 5, 3, 1 * 5 + 1 ) );
	}

	@Test
	void stumpsAreNotWallsButDoorsAndTheEntranceAre() {
		assertFalse( GroveRings.wallLike( Terrain.STATUE ) );
		assertFalse( GroveRings.wallLike( Terrain.STATUE_SP ) );
		assertFalse( GroveRings.wallLike( Terrain.EMPTY_DECO ) );
		assertTrue( GroveRings.wallLike( Terrain.WALL ) );
		assertTrue( GroveRings.wallLike( Terrain.WALL_DECO ) );
		assertTrue( GroveRings.wallLike( Terrain.LOCKED_DOOR ) );
		assertTrue( GroveRings.wallLike( Terrain.DOOR ) );
		assertTrue( GroveRings.wallLike( Terrain.OPEN_DOOR ) );
		assertTrue( GroveRings.wallLike( Terrain.ENTRANCE ) );

		//a stump in the middle of the room makes no band around itself
		String[] room = ROOM.clone();
		room[4] = "#...o...#";
		boolean[] wall = walls( parse( room ) );
		assertEquals( 0, GroveRings.distance( wall, RW, RH, 3 * RW + 4 ) );
		assertEquals( 0, GroveRings.distance( wall, RW, RH, 4 * RW + 5 ) );
	}

	@Test
	void sidesAtTheBandDistancePickTheDirection() {
		boolean[] wall = walls( parse( ROOM ) );

		assertEquals( "N", GroveRings.orientation( wall, RW, RH, 1 * RW + 4, 1 ) );
		assertEquals( "S", GroveRings.orientation( wall, RW, RH, 7 * RW + 4, 1 ) );
		assertEquals( "W", GroveRings.orientation( wall, RW, RH, 4 * RW + 1, 1 ) );
		assertEquals( "E", GroveRings.orientation( wall, RW, RH, 4 * RW + 7, 1 ) );
		assertEquals( "NW", GroveRings.orientation( wall, RW, RH, 1 * RW + 1, 1 ) );
		assertEquals( "SE", GroveRings.orientation( wall, RW, RH, 7 * RW + 7, 1 ) );
		assertEquals( "N", GroveRings.orientation( wall, RW, RH, 2 * RW + 4, 2 ) );
		assertEquals( "W", GroveRings.orientation( wall, RW, RH, 4 * RW + 2, 2 ) );
		assertEquals( "NE", GroveRings.orientation( wall, RW, RH, 2 * RW + 6, 2 ) );
	}

	@Test
	void oppositeSidesCancelAndTheCornerDecides() {
		//a one-cell corridor: north and south both hold a wall, so both drop; the corner (NW first) decides
		boolean[] corridor = walls( parse( "#####", ".....", "#####" ) );
		assertEquals( "NW", GroveRings.orientation( corridor, 5, 3, 1 * 5 + 2, 1 ) );

		//a column: east and west cancel, north stays
		boolean[] column = walls( parse( "###", "#.#", "#.#", "#.#", "#.#" ) );
		assertEquals( "N", GroveRings.orientation( column, 3, 5, 1 * 3 + 1, 1 ) );
	}

	@Test
	void aWallOnlyAtTheDiagonalUsesTheCorner() {
		boolean[] wall = walls( parse( ".......", ".#.....", ".......", ".......", ".......", ".......", "......." ) );
		//(2,2) sees the wall at (1,1) only on its diagonal
		assertEquals( 1, GroveRings.distance( wall, 7, 7, 2 * 7 + 2 ) );
		assertEquals( "NW", GroveRings.orientation( wall, 7, 7, 2 * 7 + 2, 1 ) );
		//(3,3) sees it at the corner of its distance-2 ring
		assertEquals( 2, GroveRings.distance( wall, 7, 7, 3 * 7 + 3 ) );
		assertEquals( "NW", GroveRings.orientation( wall, 7, 7, 3 * 7 + 3, 2 ) );
	}

	@Test
	void framesFollowTheFloorWoodOrderWithTheAltNextToEachBand() {
		assertEquals( "band1_N", GroveRings.frameName( 0 ) );
		assertEquals( "band1_N_alt", GroveRings.frameName( 1 ) );
		assertEquals( "band1_S", GroveRings.frameName( 2 ) );
		assertEquals( "band1_SW_alt", GroveRings.frameName( 15 ) );
		assertEquals( "band2_N", GroveRings.frameName( 16 ) );
		assertEquals( "band2_SW_alt", GroveRings.frameName( 31 ) );
	}

	@Test
	void frameNamesMatchFloorWoodPx() throws IOException {
		Path px = Paths.get( "../art/dungeon/grove/floor_wood.px" );
		assumeTrue( Files.exists( px ), "art/ is not in this checkout" );
		List<String> names = new ArrayList<>();
		for (String line : Files.readAllLines( px )) {
			if (line.startsWith( "frame " )) names.add( line.split( "\\s+" )[1] );
		}
		assertEquals( GroveRings.BANDS, names.size() );
		for (int i = 0; i < names.size(); i++) assertEquals( names.get( i ), GroveRings.frameName( i ), "frame " + i );
	}

	@Test
	void theFrameAddsTheAltAndTheTerrainLayer() {
		int[] map = parse( ROOM );
		boolean[] wall = walls( map );
		int north = 1 * RW + 4; //band1_N, frame 0

		assertEquals( 0, GroveRings.frame( wall, RW, RH, north, Terrain.EMPTY, 50 ) );
		assertEquals( 1, GroveRings.frame( wall, RW, RH, north, Terrain.EMPTY, 49 ) );
		assertEquals( 32, GroveRings.frame( wall, RW, RH, north, Terrain.GRASS, 99 ) );
		assertEquals( 64 + 1, GroveRings.frame( wall, RW, RH, north, Terrain.HIGH_GRASS, 0 ) );
		assertEquals( 96, GroveRings.frame( wall, RW, RH, north, Terrain.FURROWED_GRASS, 50 ) );
		//band2_N is frame 16
		assertEquals( 16, GroveRings.frame( wall, RW, RH, 2 * RW + 4, Terrain.EMPTY, 70 ) );
	}

	@Test
	void noRingOnDoorsEntrancesWallsOrTheMiddle() {
		int[] map = parse( ROOM );
		boolean[] wall = walls( map );
		int band = 1 * RW + 4;

		//stumps and split logs are see-through overlays: the floor and its ring run on under them
		int floor = GroveRings.frame( wall, RW, RH, band, Terrain.EMPTY, 0 );
		assertTrue( floor >= 0 );
		assertEquals( floor, GroveRings.frame( wall, RW, RH, band, Terrain.STATUE, 0 ) );
		assertEquals( floor, GroveRings.frame( wall, RW, RH, band, Terrain.STATUE_SP, 0 ) );
		assertEquals( floor, GroveRings.frame( wall, RW, RH, band, Terrain.EMPTY_DECO, 0 ) );
		assertEquals( -1, GroveRings.frame( wall, RW, RH, band, Terrain.LOCKED_DOOR, 0 ) );
		assertEquals( -1, GroveRings.frame( wall, RW, RH, band, Terrain.ENTRANCE, 0 ) );
		assertEquals( -1, GroveRings.frame( wall, RW, RH, 0, Terrain.WALL, 0 ) );
		assertEquals( -1, GroveRings.frame( wall, RW, RH, 4 * RW + 4, Terrain.EMPTY, 0 ) );
	}

	@Test
	void theRoundBeastRoomMatchesTheMock() {
		int[] map = SanctuaryLayout.lairTiles( 0 );
		int w = SanctuaryLayout.lairWidth( 0 ), h = SanctuaryLayout.lairHeight( 0 );
		boolean[] wall = walls( map );

		assertEquals( "N", GroveRings.orientation( wall, w, h, 1 * w + 7, 1 ) );
		assertEquals( "W", GroveRings.orientation( wall, w, h, 7 * w + 1, 1 ) );
		assertEquals( "NW", GroveRings.orientation( wall, w, h, 3 * w + 2, 1 ) );
		assertEquals( 0, GroveRings.distance( wall, w, h, 7 * w + 7 ) );
	}

	@Test
	void theWholeFrameTableIsFilled() {
		int[] map = parse( ROOM );
		int[] frames = GroveRings.frames( map, RW, RH, new byte[map.length] );

		assertEquals( map.length, frames.length );
		assertEquals( -1, frames[0] );
		assertEquals( 1, frames[1 * RW + 4] ); //variance 0 < 50: the alt
		assertEquals( -1, frames[4 * RW + 4] );
	}
}
