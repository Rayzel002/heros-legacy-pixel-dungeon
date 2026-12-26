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

import com.shatteredpixel.shatteredpixeldungeon.mechanics.ShadowCaster;

import java.util.Arrays;

//The geometry of the deer's scanning light: eight octants round him, the cells each one lights, and the shadows behind dark crystals.
//Light is Shattered's own ShadowCaster (the field-of-view algorithm) cast from his cell, so a dark crystal is seen (and lit) and
//the cells behind it are not. Octants run clockwise from north: 0 N, 1 NE, 2 E, 3 SE, 4 S, 5 SW, 6 W, 7 NW. Pure, so it is unit-tested.
public class GazePlan {

	public static final int OCTANTS = 8;
	//How far the light reaches: ShadowCaster's longest distance
	private static final int RANGE = ShadowCaster.MAX_DISTANCE;

	//The octant of the offset (dx, dy) from him (y grows downward), or -1 for his own cell. The wedges are 45 degrees centred on the
	//compass points: an axis octant when the offset is within 22.5 degrees of an axis. The test is in integers, (a+b)^2 against
	//2b^2 and 2a^2, which are never equal (the square root of two is irrational), so no cell lies on a boundary.
	public static int octantOf( int dx, int dy ) {
		if (dx == 0 && dy == 0) return -1;
		int a = Math.abs( dx ), b = Math.abs( dy );
		int sum = ( a + b ) * ( a + b );
		if (sum < 2 * b * b) return dy < 0 ? 0 : 4;
		if (sum < 2 * a * a) return dx > 0 ? 2 : 6;
		if (dx > 0) return dy < 0 ? 1 : 3;
		return dy < 0 ? 7 : 5;
	}

	public static int next( int octant ) {
		return ( octant + 1 ) % OCTANTS;
	}

	//The octant the light starts in: the one opposite the hero, so the first warning is seen on the far side.
	public static int startOctant( int deer, int hero, int width ) {
		int octant = octantOf( hero % width - deer % width, hero / width - deer / width );
		return octant < 0 ? 0 : ( octant + 4 ) % OCTANTS;
	}

	//The cells of the octant that are in his room (inRoom), in cell order.
	public static int[] wedge( int deer, int octant, int width, int height, boolean[] inRoom ) {
		int[] found = new int[width * height];
		int n = 0;
		for (int c = 0; c < found.length; c++) {
			if (!inRoom[c] || c == deer) continue;
			if (octantOf( c % width - deer % width, c / width - deer / width ) == octant) found[n++] = c;
		}
		return Arrays.copyOf( found, n );
	}

	//What his light sees from his cell, given the cells that block it (walls, and dark crystals).
	private static boolean[] seen( int deer, int width, int height, boolean[] blocking ) {
		boolean[] fov = new boolean[width * height];
		ShadowCaster.castShadow( deer % width, deer / width, width, fov, blocking, RANGE );
		return fov;
	}

	//The cells of the octant his light reaches: seen from his cell. A dark crystal blocks, but it is seen (so it is lit) and the cells
	//behind it are not; a lit crystal is not blocking, so the light passes it.
	public static int[] lit( int deer, int octant, int width, int height, boolean[] blocking, boolean[] inRoom ) {
		boolean[] fov = seen( deer, width, height, blocking );
		int[] wedge = wedge( deer, octant, width, height, inRoom );
		int[] found = new int[wedge.length];
		int n = 0;
		for (int c : wedge) if (fov[c]) found[n++] = c;
		return Arrays.copyOf( found, n );
	}

	//Every cell of his room his light cannot see: the shadows behind the blocking crystals (never a blocking cell itself).
	public static int[] shadowCells( int deer, int width, int height, boolean[] blocking, boolean[] inRoom ) {
		boolean[] fov = seen( deer, width, height, blocking );
		int[] found = new int[width * height];
		int n = 0;
		for (int c = 0; c < found.length; c++) {
			if (inRoom[c] && c != deer && !fov[c] && !blocking[c]) found[n++] = c;
		}
		return Arrays.copyOf( found, n );
	}

	//The last cell of his room on the octant's centre line, where the light's rays end.
	public static int farCell( int deer, int octant, int width, int height, boolean[] inRoom ) {
		int[][] steps = { { 0, -1 }, { 1, -1 }, { 1, 0 }, { 1, 1 }, { 0, 1 }, { -1, 1 }, { -1, 0 }, { -1, -1 } };
		int x = deer % width, y = deer / width, last = deer;
		while (true) {
			x += steps[octant][0];
			y += steps[octant][1];
			if (x < 0 || x >= width || y < 0 || y >= height || !inRoom[y * width + x]) return last;
			last = y * width + x;
		}
	}
}
