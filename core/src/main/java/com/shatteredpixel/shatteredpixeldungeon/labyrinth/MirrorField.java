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

//The deer's mirrors: where each stands (its cell is its key). Every mirror faces him from the moment a fallen crystal leaves it: it blocks
//his light and casts a shadow behind it until his light lands on it, then it reflects and shatters (GazeRules). At most MAX_MIRRORS stand
//at once. Saved as cells only; the keys of the older builds (facing, stall, taught) are ignored, so every older save loads.
//Pure data plus a Bundle, so it is unit-tested.
public class MirrorField {

	private static final String CELLS = "deer_mirror7_cells";

	//What a check of the mobs on the level against the field found: mirror mobs the field does not know (to remove) and field
	//entries that have no mob (to add).
	static class Reconcile {
		final int[] strays;
		final int[] missing;

		Reconcile( int[] strays, int[] missing ) {
			this.strays = strays;
			this.missing = missing;
		}
	}

	private final int[] cells = new int[DeerRules.MAX_MIRRORS];
	private int count;

	public int count() {
		return count;
	}

	private int indexOf( int cell ) {
		for (int i = 0; i < count; i++) if (cells[i] == cell) return i;
		return -1;
	}

	public boolean has( int cell ) {
		return indexOf( cell ) >= 0;
	}

	//The mirror stops the light and casts a shadow: it is there.
	public boolean blocks( int cell ) {
		return has( cell );
	}

	public int[] cells() {
		return java.util.Arrays.copyOf( cells, count );
	}

	//A crystal fell here: a mirror is born facing him. False at the cap or when one already stands on the cell.
	public boolean born( int cell ) {
		if (cell < 0 || count >= DeerRules.MAX_MIRRORS || has( cell )) return false;
		cells[count++] = cell;
		return true;
	}

	//The mirror breaks (his light came back): it is gone and its place in the cap is free.
	public boolean shatter( int cell ) {
		int i = indexOf( cell );
		if (i < 0) return false;
		for (int j = i; j < count - 1; j++) cells[j] = cells[j + 1];
		count--;
		cells[count] = 0;
		return true;
	}

	//The mobs of this class standing on the level (their cells) against the field: see Reconcile. A second mob on one cell is a stray.
	public Reconcile reconcile( int[] mobCells ) {
		int[] strays = new int[mobCells.length];
		int nStrays = 0;
		boolean[] seen = new boolean[count];
		for (int mob : mobCells) {
			int i = indexOf( mob );
			if (i < 0 || seen[i]) {
				strays[nStrays++] = mob;
			} else {
				seen[i] = true;
			}
		}
		int[] missing = new int[count];
		int nMissing = 0;
		for (int i = 0; i < count; i++) if (!seen[i]) missing[nMissing++] = cells[i];
		return new Reconcile( java.util.Arrays.copyOf( strays, nStrays ), java.util.Arrays.copyOf( missing, nMissing ) );
	}

	public void storeInBundle( Bundle bundle ) {
		bundle.put( CELLS, cells() );
	}

	//Cells out of the map or repeated are dropped, then the cap; missing keys (a revision 6 save) give an empty field.
	public void restoreFromBundle( Bundle bundle ) {
		count = 0;
		java.util.Arrays.fill( cells, 0 );
		if (!bundle.contains( CELLS )) return;
		int length = SanctuaryLayout.lairWidth( DeerRules.LAIR ) * SanctuaryLayout.lairHeight( DeerRules.LAIR );
		for (int cell : bundle.getIntArray( CELLS )) {
			if (count >= DeerRules.MAX_MIRRORS) break;
			if (cell < 0 || cell >= length || has( cell )) continue;
			cells[count++] = cell;
		}
	}
}
