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

//When the town's dead bushes break and grow back. Pure rules on a "broken" flag per bush (same order as
//TownLayout.bushes()), so they are unit-tested without the engine. Every method returns a new array.
final class BushRules {

	private BushRules() {}

	//Which bush stands on this cell, or -1.
	static int indexAt( int[] bushCells, int cell ) {
		for (int i = 0; i < bushCells.length; i++) {
			if (bushCells[i] == cell) return i;
		}
		return -1;
	}

	//True when the hero stepping on this cell would break a bush that still stands.
	static boolean breaksOn( boolean[] broken, int[] bushCells, int cell ) {
		int i = indexAt( bushCells, cell );
		return i >= 0 && !broken[i];
	}

	static boolean[] stepOn( boolean[] broken, int[] bushCells, int cell ) {
		boolean[] next = broken.clone();
		int i = indexAt( bushCells, cell );
		if (i >= 0) next[i] = true;
		return next;
	}

	//Every bush stands again.
	static boolean[] regrow( boolean[] broken ) {
		return new boolean[broken.length];
	}

	//A saved town may have no bush data (an old save) or another count: then every bush stands.
	static boolean[] restore( boolean[] saved, int count ) {
		return saved != null && saved.length == count ? saved.clone() : new boolean[count];
	}

	//Bushes grow back when the hero comes home from a dive, not on a load or from the Sanctuary.
	static boolean regrowsOn( DiveRules.Arrival arrival ) {
		return arrival == DiveRules.Arrival.RETURNED_ALIVE;
	}
}
