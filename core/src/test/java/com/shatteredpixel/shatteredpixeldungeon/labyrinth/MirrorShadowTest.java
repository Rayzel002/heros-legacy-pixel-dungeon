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

import com.shatteredpixel.shatteredpixeldungeon.levels.Terrain;

import org.junit.jupiter.api.Test;

//A mirror's shadow is every cell whose straight ray from the deer passes through the mirror's cell: the cell straight behind it is always
//dark, the dark runs on to the wall, the cells beside it are lit, and all eight directions give the same shape.
class MirrorShadowTest {

	private static final int LAIR = DeerRules.LAIR;
	private static final int W = SanctuaryLayout.lairWidth( LAIR );
	private static final int H = SanctuaryLayout.lairHeight( LAIR );
	private static final int DEER = SanctuaryLayout.beastCell( LAIR );
	private static final int[][] DIRS = { { 0, -1 }, { 1, -1 }, { 1, 0 }, { 1, 1 }, { 0, 1 }, { -1, 1 }, { -1, 0 }, { -1, -1 } };

	private static GazeArena real() {
		int[] tiles = SanctuaryLayout.lairTiles( LAIR );
		boolean[] solid = new boolean[tiles.length];
		for (int c = 0; c < tiles.length; c++) solid[c] = tiles[c] == Terrain.WALL || tiles[c] == Terrain.LOCKED_DOOR;
		return new GazeArena( DEER, W, H, solid, SanctuaryLayout.gazeRoom( LAIR ), SanctuaryLayout.doorLane( LAIR ) );
	}

	//An open square room, 21 wide, the deer in the middle: no walls to hide behind, so only the mirror shapes the dark.
	private static final int S = 21;
	private static final int MID = S / 2 * S + S / 2;

	private static GazeArena open() {
		boolean[] solid = new boolean[S * S];
		boolean[] room = new boolean[S * S];
		for (int y = 0; y < S; y++) {
			for (int x = 0; x < S; x++) {
				boolean border = x == 0 || y == 0 || x == S - 1 || y == S - 1;
				solid[y * S + x] = border;
				room[y * S + x] = !border;
			}
		}
		return new GazeArena( MID, S, S, solid, room, new int[0] );
	}

	private static boolean[] shadowOf( GazeArena arena, int mirror ) {
		MirrorField field = new MirrorField();
		assertTrue( field.born( mirror ) );
		boolean[] dark = new boolean[arena.width * arena.height];
		for (int c : GazeRules.shadowCells( arena, field )) dark[c] = true;
		return dark;
	}

	private static int openCell( int dx, int dy ) {
		return ( MID / S + dy ) * S + MID % S + dx;
	}

	//Mirrors two and three cells out in all eight directions, and off the lines.
	private static int[][] spots() {
		int[][] fixed = { { 2, -1 }, { 3, -2 }, { 3, -3 }, { 3, -1 }, { -1, -3 }, { 4, -1 }, { 2, 1 }, { -3, 1 }, { 1, 3 }, { -2, -3 } };
		int[][] all = new int[fixed.length + 16][];
		int n = 0;
		for (int k = 2; k <= 3; k++) for (int[] dir : DIRS) all[n++] = new int[]{ dir[0] * k, dir[1] * k };
		for (int[] spot : fixed) all[n++] = spot;
		return java.util.Arrays.copyOf( all, n );
	}

	//(a) every cell on the centre line behind the mirror is dark, right up to the wall.
	@Test
	void theCentreLineBehindTheMirrorIsDarkUpToTheWall() {
		GazeArena arena = open();
		for (int[] spot : spots()) {
			boolean[] dark = shadowOf( arena, openCell( spot[0], spot[1] ) );
			double length = Math.hypot( spot[0], spot[1] );
			int runs = 0;
			for (double t = length + 1.0; t <= 9.4 * length / Math.max( Math.abs( spot[0] ), Math.abs( spot[1] ) ); t += 0.25) {
				int x = (int) Math.round( spot[0] * t / length ), y = (int) Math.round( spot[1] * t / length );
				if (Math.max( Math.abs( x ), Math.abs( y ) ) > 9) break;
				if (Math.hypot( x, y ) <= length + 1e-6) continue;
				assertTrue( dark[openCell( x, y )], "mirror " + spot[0] + "," + spot[1] + ": " + x + "," + y + " on its centre line is lit" );
				runs++;
			}
			assertTrue( runs > 0 );
		}
	}

	private static int ring( GazeArena arena, boolean[] dark, int r ) {
		int n = 0;
		for (int c = 0; c < S * S; c++) {
			int x = c % S - MID % S, y = c / S - MID / S;
			if (!arena.solid[c] && Math.max( Math.abs( x ), Math.abs( y ) ) == r && dark[c]) n++;
		}
		return n;
	}

	//(b) the dark never gets narrower with distance (give of one cell), and (c) every ring two or more past the mirror holds at least two dark cells.
	@Test
	void theConeNeverNarrowsAndHoldsTwoCellsPerRing() {
		GazeArena arena = open();
		for (int[] spot : spots()) {
			boolean[] dark = shadowOf( arena, openCell( spot[0], spot[1] ) );
			int k = Math.max( Math.abs( spot[0] ), Math.abs( spot[1] ) );
			int before = 0;
			for (int r = k + 1; r <= 9; r++) {
				int n = ring( arena, dark, r );
				//a square ring crosses an off-angle cone unevenly, so one cell of give is allowed against the widest ring so far
				assertTrue( n >= before - 1, "mirror " + spot[0] + "," + spot[1] + ": ring " + r + " has " + n + " after " + before );
				if (r >= k + 2) assertTrue( n >= 2, "mirror " + spot[0] + "," + spot[1] + ": ring " + r + " has only " + n );
				before = Math.max( before, n );
			}
		}
	}

	//(d) cells nearer than the mirror, and the cells beside it at its own distance, are lit.
	@Test
	void cellsBesideTheMirrorAtItsOwnDistanceAreLit() {
		GazeArena arena = open();
		for (int[] dir : DIRS) {
			for (int k = 2; k <= 6; k++) {
				int mirror = openCell( dir[0] * k, dir[1] * k );
				boolean[] dark = shadowOf( arena, mirror );
				for (int c = 0; c < S * S; c++) {
					if (arena.solid[c] || c == MID || c == mirror) continue;
					int cx = c % S - MID % S, cy = c / S - MID / S;
					boolean nearer = Math.hypot( cx, cy ) <= Math.hypot( dir[0] * k, dir[1] * k ) + 1e-6;
					boolean level = Math.max( Math.abs( cx ), Math.abs( cy ) ) <= k;
					if (nearer || level) assertFalse( dark[c], "(" + cx + "," + cy + ") is level with or nearer than the mirror at " + dir[0] * k + "," + dir[1] * k );
				}
			}
		}
	}

	@Test
	void everyDirectionGivesTheSameShapeTurnedAndMirrored() {
		GazeArena arena = open();
		int c0 = MID % S, r0 = MID / S;
		for (int dx = -7; dx <= 7; dx++) {
			for (int dy = -7; dy <= 7; dy++) {
				if (Math.max( Math.abs( dx ), Math.abs( dy ) ) < 2) continue;
				boolean[] base = shadowOf( arena, ( r0 + dy ) * S + c0 + dx );
				boolean[] turned = shadowOf( arena, ( r0 + dx ) * S + c0 - dy );
				boolean[] flipped = shadowOf( arena, ( r0 + dy ) * S + c0 - dx );
				for (int y = 1; y < S - 1; y++) {
					for (int x = 1; x < S - 1; x++) {
						int ox = x - c0, oy = y - r0;
						assertEquals( base[y * S + x], turned[( r0 + ox ) * S + c0 - oy], "turned " + dx + "," + dy + " cell " + ox + "," + oy );
						assertEquals( base[y * S + x], flipped[y * S + c0 - ox], "flipped " + dx + "," + dy + " cell " + ox + "," + oy );
					}
				}
			}
		}
	}

	@Test
	void theLightLandingAndTheSparkleUseTheSameDark() {
		GazeArena arena = real();
		int front = DEER - 2 * W, back = DEER - 4 * W;
		MirrorField mirrors = new MirrorField();
		mirrors.born( front );
		mirrors.born( back );

		assertTrue( GazeRules.facingLit( arena, mirrors, front ) );
		assertFalse( GazeRules.facingLit( arena, mirrors, back ), "straight behind the front one" );
		assertEquals( 1, GazeRules.reflecting( arena, mirrors, 0 ).length );
		boolean dark = false;
		for (int c : GazeRules.shadowCells( arena, mirrors )) dark |= c == back;
		assertTrue( dark, "the drawn shadow takes in the hidden mirror" );
		for (int c : GazeRules.reach( arena, mirrors, 0 )) {
			if (c == DEER || c == front || c / W > front / W) continue;
			assertFalse( c == DEER - 3 * W || c == back, "no cell behind the front mirror is lit by the gaze" );
		}
	}
}
