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

import com.shatteredpixel.shatteredpixeldungeon.levels.Terrain;

import org.junit.jupiter.api.Test;

//Where a fawn's mirror may be born, the cells between it and the deer, and the way its line is drawn.
class MirrorPlanTest {

	private static final int LAIR = DeerRules.LAIR;
	private static final int W = SanctuaryLayout.lairWidth( LAIR );
	private static final int H = SanctuaryLayout.lairHeight( LAIR );
	private static final int DEER = SanctuaryLayout.beastCell( LAIR );

	private static int cell( int x, int y ) {
		return y * W + x;
	}

	static GazeArena arena() {
		int[] tiles = SanctuaryLayout.lairTiles( LAIR );
		boolean[] solid = new boolean[tiles.length];
		for (int c = 0; c < tiles.length; c++) solid[c] = tiles[c] == Terrain.WALL || tiles[c] == Terrain.LOCKED_DOOR;
		return new GazeArena( DEER, W, H, solid, SanctuaryLayout.gazeRoom( LAIR ), SanctuaryLayout.keepClear( LAIR ) );
	}

	private static boolean[] none() {
		return new boolean[W * H];
	}

	@Test
	void birthOnOpenFloorIsValid() {
		assertTrue( MirrorPlan.validBirth( arena(), none(), cell( 10, 4 ) ) );
		assertTrue( MirrorPlan.validBirth( arena(), none(), cell( 5, 7 ) ) );
		assertTrue( MirrorPlan.validBirth( arena(), none(), cell( 9, 9 ) ) );
	}

	@Test
	void birthOnGrassOrEmbersIsValid() {
		//grass and embers are plain floor to the plan: only solid cells matter (phase two grows grass over the whole cavern)
		GazeArena arena = arena();
		assertTrue( MirrorPlan.validBirth( arena, none(), cell( 10, 4 ) ) );
		assertFalse( arena.solid[cell( 10, 4 )] );
	}

	@Test
	void birthOnAltarIsInvalid() {
		int altar = SanctuaryLayout.flameCell( LAIR );
		assertTrue( altar >= 0 );
		assertFalse( MirrorPlan.validBirth( arena(), none(), altar ), "the altar is kept clear" );
	}

	@Test
	void birthAdjacentToDeerIsInvalid() {
		for (int dx = -1; dx <= 1; dx++) {
			for (int dy = -1; dy <= 1; dy++) {
				assertFalse( MirrorPlan.validBirth( arena(), none(), cell( 7 + dx, 7 + dy ) ), dx + "," + dy );
			}
		}
		assertTrue( MirrorPlan.validBirth( arena(), none(), cell( 7, 9 ) ), "two cells out is fine" );
	}

	@Test
	void birthOnDoorLaneIsInvalid() {
		int[] lane = SanctuaryLayout.doorLane( LAIR );

		assertEquals( 5, lane.length );
		for (int c : lane) assertFalse( MirrorPlan.validBirth( arena(), none(), c ), "lane cell " + c % W + "," + c / W );
		assertTrue( MirrorPlan.validBirth( arena(), none(), cell( 6, 11 ) ), "beside the lane is open" );
	}

	@Test
	void birthOnMirrorOrOtherCharOrHeapIsInvalid() {
		boolean[] occupied = none();
		occupied[cell( 10, 4 )] = true;

		assertFalse( MirrorPlan.validBirth( arena(), occupied, cell( 10, 4 ) ) );
		assertTrue( MirrorPlan.validBirth( arena(), occupied, cell( 10, 5 ) ) );
	}

	@Test
	void birthOnWallOrOutsideRoomIsInvalid() {
		assertFalse( MirrorPlan.validBirth( arena(), none(), cell( 0, 0 ) ), "wall" );
		assertFalse( MirrorPlan.validBirth( arena(), none(), cell( 7, 16 ) ), "the hall below the door is outside his room" );
		assertFalse( MirrorPlan.validBirth( arena(), none(), -1 ) );
		assertFalse( MirrorPlan.validBirth( arena(), none(), W * H ) );
	}

	@Test
	void betweenCellsRunMirrorToDeerExclusive() {
		//axis: a mirror south of him
		assertArrayEquals( new int[]{ cell( 7, 9 ), cell( 7, 8 ) }, MirrorPlan.between( DEER, cell( 7, 10 ), W ) );
		//axis: a mirror west of him
		assertArrayEquals( new int[]{ cell( 4, 7 ), cell( 5, 7 ), cell( 6, 7 ) }, MirrorPlan.between( DEER, cell( 3, 7 ), W ) );
		//diagonal
		assertArrayEquals( new int[]{ cell( 9, 5 ), cell( 8, 6 ) }, MirrorPlan.between( DEER, cell( 10, 4 ), W ), "(10,4) is dx 3 dy -3" );
		//off the lines: (10,5) is dx 3, dy -2
		int[] off = MirrorPlan.between( DEER, cell( 10, 5 ), W );
		assertEquals( 2, off.length );
		assertEquals( 9, off[0] % W );
		assertEquals( 8, off[1] % W );
		for (int c : off) assertTrue( c != DEER && c != cell( 10, 5 ) );
	}

	@Test
	void betweenNeverEmptyForValidBirth() {
		GazeArena arena = arena();
		int tested = 0;
		for (int c = 0; c < W * H; c++) {
			if (!MirrorPlan.validBirth( arena, none(), c )) continue;
			tested++;
			int[] between = MirrorPlan.between( DEER, c, W );
			assertTrue( between.length >= 1, "cell " + c % W + "," + c / W );
			for (int b : between) {
				assertTrue( b != DEER && b != c );
				assertTrue( Math.abs( b % W - DEER % W ) <= Math.max( Math.abs( c % W - DEER % W ), Math.abs( c / W - DEER / W ) ) );
			}
		}
		assertTrue( tested > 100 );
	}

	@Test
	void lineAngleFacesTheDeer() {
		//the line lies across the way to him: flat for north or south, upright for east or west
		assertEquals( 0f, MirrorPlan.lineAngle( DEER, cell( 7, 4 ), W ), 0.01f );
		assertEquals( 0f, MirrorPlan.lineAngle( DEER, cell( 7, 10 ), W ), 0.01f );
		assertEquals( 90f, MirrorPlan.lineAngle( DEER, cell( 10, 7 ), W ), 0.01f );
		assertEquals( 90f, MirrorPlan.lineAngle( DEER, cell( 3, 7 ), W ), 0.01f );
		//a mirror north-east of him lies across the diagonal, falling to the right
		assertEquals( 45f, MirrorPlan.lineAngle( DEER, cell( 10, 4 ), W ), 0.01f );
		assertEquals( -45f, MirrorPlan.lineAngle( DEER, cell( 10, 10 ), W ), 0.01f );
	}
}
