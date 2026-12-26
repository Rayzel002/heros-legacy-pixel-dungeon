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

import com.watabou.utils.Bundle;

//The deer's lightning between charged crystals: the cells warned (and later struck), the crystal pairs they run between (for the
//picture) and when they land. Cells are fixed at the warning. Pure data plus a Bundle, so it is unit-tested.
public class ArcClock {

	private static final String CELLS = "deer_arc_cells";
	private static final String ENDS = "deer_arc_ends";
	private static final String AT = "deer_arc_at";

	//The cells that will be struck, the crystals at the ends of each arc (a0, b0, a1, b1, ...) and when
	int[] cells = new int[0];
	int[] ends = new int[0];
	float arcAt = -1f;

	boolean pending() {
		return arcAt >= 0f;
	}

	//Warns these cells until arcAt. Refused while an arc is pending, or when there is nothing to strike.
	boolean warn( int[] cellsToStrike, int[] arcEnds, float at ) {
		if (pending() || cellsToStrike.length == 0) return false;
		cells = cellsToStrike.clone();
		ends = arcEnds.clone();
		arcAt = at;
		return true;
	}

	boolean due( float now ) {
		return pending() && now >= arcAt;
	}

	//The arc lands (or is dropped): nothing is pending any more.
	void land() {
		clear();
	}

	void cancel() {
		clear();
	}

	void shiftTime( float decrement ) {
		if (pending()) arcAt -= decrement;
	}

	//The level was reloaded: a pending arc is dropped, never struck unseen.
	void restored() {
		clear();
	}

	private void clear() {
		cells = new int[0];
		ends = new int[0];
		arcAt = -1f;
	}

	void storeInBundle( Bundle bundle ) {
		bundle.put( CELLS, cells );
		bundle.put( ENDS, ends );
		bundle.put( AT, arcAt );
	}

	void restoreFromBundle( Bundle bundle ) {
		float at = bundle.contains( AT ) ? bundle.getFloat( AT ) : -1f;
		boolean pending = at >= 0f && bundle.contains( CELLS ) && bundle.contains( ENDS );
		cells = pending ? bundle.getIntArray( CELLS ) : new int[0];
		ends = pending ? bundle.getIntArray( ENDS ) : new int[0];
		arcAt = pending ? at : -1f;
	}
}
