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

//What the Sacred Deer's lair shows on screen, published by the actor thread for the render thread (the MotherView pattern). The
//render thread may not search the level's mobs, so the shadow veil reads only this: a volatile, copy-on-write list of the cells in
//shadow, tagged with the lair it belongs to. Pure data, so it is unit-tested.
final class DeerView {

	private DeerView() {}

	private static final int[] NONE = new int[0];

	private static volatile int[] shadows = NONE;
	private static volatile int lairKey = -1;

	//The shadow cells of the lair with this key; copied, and replaced whole, never changed in place.
	static void publishShadows( int key, int[] cells ) {
		int[] copy = cells.clone();
		lairKey = key;
		shadows = copy;
	}

	//No shadows (the deer died, or a level was left).
	static void clear() {
		shadows = NONE;
		lairKey = -1;
	}

	//The cells now in shadow for the lair with this key; none when the published ones belong to another lair. The array is shared
	//by every reader and never changed: readers compare references to see that a new set was published.
	static int[] shadows( int key ) {
		int[] cells = shadows;
		return lairKey == key ? cells : NONE;
	}
}
