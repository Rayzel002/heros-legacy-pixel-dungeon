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

//Pure rules for the footprints the hero leaves in the town snow. No engine imports, so they are unit-tested.
public class FootprintRules {

	//the open snow of the town image, sampled from labyrinth_town.png
	public static final int SNOW = 0xA9B1B8;

	//a cool grey-blue; at START_ALPHA over SNOW it shows as about 0x8893A2, one shade under the
	//snow's own shading, so a print reads as a dent (Ray, 2026-12-23: 0x3E4860 was too dark)
	public static final int COLOR = 0x6E7A90;

	public static final float START_ALPHA = 0.55f;

	//seconds from a fresh print to nothing (Ray 2026-12-23: 4 s lingered too long)
	public static final float LIFETIME = 2.2f;
	//the print stays at full strength this long, then fades for the rest
	public static final float HOLD = 0.5f;

	//the stamp's size in pixels, before the camera zoom; the long side follows the heading
	public static final int STAMP_LENGTH = 5;
	public static final int STAMP_WIDTH = 3;

	//Opacity share of each stamp pixel, [across][along], heel at index 0. Corners are clear and the
	//rim is lighter than the two darker pads (heel and ball), so it reads as a dent pressed into snow.
	private static final float[][] STAMP = {
			{ 0f,   0.45f, 0.5f,  0.6f,  0f   },
			{ 0.6f, 1f,    0.7f,  1f,    0.6f },
			{ 0f,   0.45f, 0.5f,  0.6f,  0f   },
	};

	//a copy, so callers cannot change the stamp
	public static float[][] stampMask() {
		float[][] copy = new float[STAMP.length][];
		for (int i = 0; i < STAMP.length; i++) copy[i] = STAMP[i].clone();
		return copy;
	}

	//how far a foot sits to the side of the walking line, as a part of the cell size
	private static final float SIDE_SHARE = 0.16f;
	//how far the right foot is ahead of the cell centre and the left foot behind it
	private static final float ALONG_SHARE = 0.15f;

	//A real walk on snow leaves prints: from is -1 when the hero was moved some other way,
	//and a road cell has no snow to press into.
	public static boolean leavesPrint( int from, int to, boolean fromIsRoad ) {
		return from >= 0 && from != to && !fromIsRoad;
	}

	//Both feet of one step, {left, right}, as centres from the centre of the cell the hero left,
	//for a step of (dx, dy) cells. Screen coordinates (y down): a walker heading east has the
	//right hand to the south. The right foot is half a stride ahead of the left.
	public static float[][] pair( int dx, int dy, float cellSize ) {
		return new float[][]{ foot( dx, dy, false, cellSize ), foot( dx, dy, true, cellSize ) };
	}

	private static float[] foot( int dx, int dy, boolean right, float cellSize ) {
		float len = (float) Math.sqrt( dx * dx + dy * dy );
		if (len == 0f) return new float[]{ 0f, 0f };
		float ux = dx / len, uy = dy / len;
		float side = (right ? 1f : -1f) * SIDE_SHARE * cellSize;
		float along = (right ? 1f : -1f) * ALONG_SHARE * cellSize;
		return new float[]{ -uy * side + ux * along, ux * side + uy * along };
	}

	//Rotation in degrees of a print for a step of (dx, dy): its long side follows the heading.
	public static float angle( int dx, int dy ) {
		return (float) Math.toDegrees( Math.atan2( dy, dx ) );
	}

	//Opacity with the given seconds still to live.
	public static float alpha( float remaining ) {
		if (remaining <= 0f) return 0f;
		return START_ALPHA * Math.min( 1f, remaining / (LIFETIME - HOLD) );
	}
}
