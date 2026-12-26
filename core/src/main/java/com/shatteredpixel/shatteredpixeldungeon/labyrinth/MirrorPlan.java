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

import java.util.Arrays;

//The geometry of a fawn's mirror: where one may be born, the cells between it and the deer (where his light returns), and the angle its
//line is drawn at. Pure, so it is unit-tested.
public class MirrorPlan {

	//A mirror may be born here: open floor of his room, two or more cells from him, off the door lane, and nothing (mirror, other
	//character, heap) already there. occupied is true on every cell that holds one of those.
	public static boolean validBirth( GazeArena arena, boolean[] occupied, int cell ) {
		if (!arena.inBounds( cell ) || !arena.inRoom[cell] || arena.solid[cell]) return false;
		if (arena.doorLane[cell] || occupied[cell]) return false;
		return arena.deerDistance( cell ) >= DeerRules.MIRROR_MIN_DEER_DIST;
	}

	//The cells on the line from the mirror to the deer, in that order, neither end included (a line stepped one cell at a time along the
	//longer axis, rounded to the nearest cell). Never empty for a mirror two or more cells from him.
	public static int[] between( int deer, int mirror, int width ) {
		int mx = mirror % width, my = mirror / width, dx = deer % width, dy = deer / width;
		int steps = Math.max( Math.abs( dx - mx ), Math.abs( dy - my ) );
		int[] found = new int[Math.max( 0, steps - 1 )];
		for (int i = 1; i < steps; i++) {
			int x = mx + Math.round( (float) ( dx - mx ) * i / steps );
			int y = my + Math.round( (float) ( dy - my ) * i / steps );
			found[i - 1] = y * width + x;
		}
		return Arrays.copyOf( found, found.length );
	}

	//How much wider than its own interval a mirror's shadow is read, in radians, so a cell exactly on an edge is dark
	private static final double EDGE = 1e-6;

	//A mirror's shadow as a cone from the deer's cell centre: {distance to the mirror's centre, the angle of its centre, the lowest and the
	//highest angle of its four corners, both relative to the centre angle (so the wrap at pi never matters)}.
	public static double[] cone( int deer, int mirror, int width ) {
		double mx = mirror % width - deer % width, my = mirror / width - deer / width;
		double centre = Math.atan2( my, mx );
		double lo = 0, hi = 0;
		for (int sx = -1; sx <= 1; sx += 2) {
			for (int sy = -1; sy <= 1; sy += 2) {
				double delta = turn( Math.atan2( my + 0.5 * sy, mx + 0.5 * sx ) - centre );
				lo = Math.min( lo, delta );
				hi = Math.max( hi, delta );
			}
		}
		return new double[]{ Math.hypot( mx, my ), centre, lo, hi };
	}

	//Whether the cell is in the cone's shadow: farther from the deer than the mirror (centre to centre) and its centre inside the angles.
	public static boolean inCone( double[] cone, int deer, int cell, int width ) {
		double cx = cell % width - deer % width, cy = cell / width - deer / width;
		if (Math.hypot( cx, cy ) <= cone[0] + EDGE) return false;
		double delta = turn( Math.atan2( cy, cx ) - cone[1] );
		return delta >= cone[2] - EDGE && delta <= cone[3] + EDGE;
	}

	private static double turn( double angle ) {
		while (angle > Math.PI) angle -= 2 * Math.PI;
		while (angle <= -Math.PI) angle += 2 * Math.PI;
		return angle;
	}

	//The angle a facing mirror's line is drawn at, in degrees on screen (y down, clockwise): across the way to him, so flat when he is
	//north or south, upright when he is east or west. In (-90, 90].
	public static float lineAngle( int deer, int mirror, int width ) {
		int dx = mirror % width - deer % width, dy = mirror / width - deer / width;
		double toward = Math.toDegrees( Math.atan2( dy, dx ) ) + 90.0;
		while (toward > 90.0) toward -= 180.0;
		while (toward <= -90.0) toward += 180.0;
		return (float) toward;
	}
}
