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

//The ending ritual's fixed numbers: which stands shoot, where the light gathers over the altar, the lit rune's breath, and when the
//hidden scroll may drop. The shot's timeline is RitualShot; the picture is RitualVisual. Pure numbers, so it is unit-tested.
final class RitualArt {

	private RitualArt() {}

	//How far above the altar's top edge the light ends its journey (pixels): close, so the scroll that drops is seen to come from it.
	static final float RISE = 12f;
	static final int TILE = 16;
	//The lit rune's soft pulse: its brightness swings between this and full, once every PULSE_PERIOD seconds.
	static final float PULSE_LOW = 0.7f;
	static final float PULSE_PERIOD = 3.2f;

	//Which stands shoot: every lit one (bit i of the mask), or all of them when none is lit (a debug kill, a fall before phase two).
	static int[] sources( int litMask, int stands ) {
		int[] found = new int[stands];
		int n = 0;
		for (int i = 0; i < stands; i++) {
			if (( litMask >> i & 1 ) == 1) found[n++] = i;
		}
		if (n == 0) {
			for (int i = 0; i < stands; i++) found[n++] = i;
		}
		return Arrays.copyOf( found, n );
	}

	//Where the light ends its journey, in world pixels: over the altar's centre, RISE above its top edge.
	static float[] gatherPoint( int altarCell, int width ) {
		return new float[] { ( altarCell % width + 0.5f ) * TILE, ( altarCell / width ) * TILE - RISE };
	}

	//The hidden scroll's sprite may drop only while it is alive and still the sprite of its heap (not picked up and recycled).
	static boolean canDrop( boolean spriteAlive, boolean stillItsHeapsSprite ) {
		return spriteAlive && stillItsHeapsSprite;
	}

	//Which of the lit rune's two frames shows: they swap every half period of the pulse.
	static int beat( float seconds ) {
		return (int) Math.floor( seconds / ( PULSE_PERIOD / 2 ) ) & 1;
	}

	//The lit rune's brightness factor, PULSE_LOW to 1, a slow breath.
	static float runePulse( float seconds ) {
		float wave = 0.5f + 0.5f * (float) Math.sin( seconds * 2 * Math.PI / PULSE_PERIOD );
		return PULSE_LOW + ( 1f - PULSE_LOW ) * wave;
	}
}
