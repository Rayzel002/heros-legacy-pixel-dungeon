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

//The hidden causeway across the Mother's nave: the cells of its three stretches, rolled afresh whenever the hero arrives and
//kept with the level so a reload shows the same one. Pure apart from the bundle.
public class Causeway {

	private static final String CELLS = "dm_causeway";
	private static final int LAIR = 1;
	private static final int STRETCHES = 3;

	private final int[] cells;
	private final boolean[] flags;
	private final boolean[] lurk;

	public Causeway( int[] cells ) {
		this.cells = cells.clone();
		flags = new boolean[SanctuaryLayout.lairWidth( LAIR ) * SanctuaryLayout.lairHeight( LAIR )];
		for (int c : cells) flags[c] = true;
		lurk = SanctuaryRules.lurkBand( SanctuaryLayout.lairWidth( LAIR ), flags.length, cells, LampreyRules.LURK_RADIUS );
	}

	//Whether the brood may lurk on this cell: close to the path, never on it.
	public boolean inLurkBand( int cell ) {
		return cell >= 0 && cell < lurk.length && lurk[cell];
	}

	//Rolls the three stretches in order, each from the ground it starts on to the ground it ends on, keeping off the brood's
	//spawn cells and off extraBlocked (cells of the whole lair; any other length is ignored): a lamprey or the hero standing there.
	public static Causeway roll( java.util.Random random, boolean[] extraBlocked ) {
		int length = SanctuaryLayout.lairWidth( LAIR ) * SanctuaryLayout.lairHeight( LAIR );
		boolean[] plain = new boolean[length];
		for (int c : SanctuaryLayout.descendantCells( LAIR )) plain[c] = true;
		//the first stretch never starts on or beside the cell north of the priest, where his sprite hides it
		int priest = SanctuaryLayout.priestCell( LAIR );
		int firstRow = SanctuaryLayout.stretchBottomRow( 0 ) * SanctuaryLayout.lairWidth( LAIR );
		boolean[] nearPriest = new boolean[length];
		for (int dx = -1; dx <= 1; dx++) nearPriest[firstRow + priest % SanctuaryLayout.lairWidth( LAIR ) + dx] = true;
		boolean[] blocked = plain.clone();
		if (extraBlocked.length == length) {
			for (int c = 0; c < length; c++) blocked[c] |= extraBlocked[c];
		}
		java.util.ArrayList<Integer> all = new java.util.ArrayList<>();
		for (int k = 0; k < STRETCHES; k++) {
			int[] path = stretch( k, k == 0 ? merge( blocked, nearPriest ) : blocked, random );
			if (path.length == 0) path = stretch( k, k == 0 ? merge( plain, nearPriest ) : plain, random );
			for (int c : path) all.add( c );
		}
		int[] cells = new int[all.size()];
		for (int i = 0; i < cells.length; i++) cells[i] = all.get( i );
		return new Causeway( cells );
	}

	private static boolean[] merge( boolean[] a, boolean[] b ) {
		boolean[] both = a.clone();
		for (int c = 0; c < both.length; c++) both[c] |= b[c];
		return both;
	}

	private static int[] stretch( int k, boolean[] blocked, java.util.Random random ) {
		int top = SanctuaryLayout.stretchTopRow( k ), bottom = SanctuaryLayout.stretchBottomRow( k );
		return SanctuaryRules.causeway( SanctuaryLayout.lairWidth( LAIR ), top, bottom, SanctuaryLayout.groundCells( LAIR, bottom + 1 ),
				SanctuaryLayout.groundCells( LAIR, top - 1 ), blocked, random );
	}

	public int[] cells() {
		return cells.clone();
	}

	public boolean contains( int cell ) {
		return cell >= 0 && cell < flags.length && flags[cell];
	}

	//The cells of one stretch (0 nearest the arrival, 2 nearest the far shore), in path order.
	public int[] stretchCells( int stretch ) {
		if (stretch < 0 || stretch >= STRETCHES) return new int[0];
		int w = SanctuaryLayout.lairWidth( LAIR );
		int[] found = new int[cells.length];
		int n = 0;
		for (int c : cells) {
			if (c / w >= SanctuaryLayout.stretchTopRow( stretch ) && c / w <= SanctuaryLayout.stretchBottomRow( stretch )) found[n++] = c;
		}
		return java.util.Arrays.copyOf( found, n );
	}

	//True for water of the nave that grips whoever wades in: all of it but the causeway (and the stone islands, which are no water).
	public boolean isNaveCurse( int lair, int cell ) {
		return SanctuaryLayout.isNaveWater( lair, cell ) && !contains( cell );
	}

	public void writeTo( Bundle bundle ) {
		bundle.put( CELLS, cells );
	}

	//The path saved in the bundle, or null for a save made before it was rolled.
	public static Causeway readFrom( Bundle bundle ) {
		return bundle.contains( CELLS ) ? new Causeway( bundle.getIntArray( CELLS ) ) : null;
	}
}
