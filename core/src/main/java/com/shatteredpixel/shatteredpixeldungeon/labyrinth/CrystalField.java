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

import java.util.ArrayList;
import java.util.List;

//The relay crystals' charge: which are lit and for how many more deer turns, and which charged pairs an arc runs between.
//A crystal is lit when the deer's light reaches it; it stays lit for CRYSTAL_CHARGE_TURNS (or until struck dark), and arcs never
//drain it. A discharge (a lit crystal struck while its twin across the deer is lit too) leaves both SPENT for SPENT_TURNS: a spent
//crystal cannot be lit or struck, casts no shadow and never links. Nothing else owns this state (RelayCrystal and its sprite only
//show it). Saved as the turns left of each crystal's light and spent time. Pure, so it is unit-tested.
public class CrystalField {

	//An arc line: two charged crystals (cells) and the cells strictly between them, which it strikes
	public static class Link {
		public final int a;
		public final int b;
		public final int[] between;

		Link( int a, int b, int[] between ) {
			this.a = a;
			this.b = b;
			this.between = between;
		}
	}

	//What a blow on a crystal does: nothing (dark or spent), puts it dark (the twin was dark) or discharges through the deer.
	public enum Strike { NONE, GROUND, DISCHARGE }

	private static final String TURNS = "deer_crystal_turns";
	private static final String SPENT = "deer_crystal_spent";

	private final int[] cells;
	private final int[] turnsLeft;
	private final int[] spentLeft;

	public CrystalField( int[] crystalCells ) {
		cells = crystalCells.clone();
		turnsLeft = new int[cells.length];
		spentLeft = new int[cells.length];
	}

	public boolean spent( int index ) {
		return spentLeft[index] > 0;
	}

	//The crystal across his cell from this one (the mirror of its cell through his), or -1 when there is none.
	public int partnerOf( int index, int deerCell, int width ) {
		if (index < 0 || index >= cells.length || deerCell < 0) return -1;
		int x = 2 * ( deerCell % width ) - cells[index] % width;
		int y = 2 * ( deerCell / width ) - cells[index] / width;
		if (x < 0 || x >= width || y < 0) return -1;
		return indexAt( y * width + x );
	}

	//A blow on crystal index. A lit crystal whose twin across him is lit too discharges: both go dark and are SPENT. A lit crystal
	//with a dark twin is only put dark. A dark or spent crystal, or none, ignores it.
	public Strike strike( int index, int deerCell, int width ) {
		if (index < 0 || index >= cells.length || turnsLeft[index] <= 0 || spentLeft[index] > 0) return Strike.NONE;
		int twin = partnerOf( index, deerCell, width );
		if (twin < 0 || turnsLeft[twin] <= 0 || spentLeft[twin] > 0) {
			turnsLeft[index] = 0;
			return Strike.GROUND;
		}
		turnsLeft[index] = turnsLeft[twin] = 0;
		spentLeft[index] = spentLeft[twin] = DeerRules.SPENT_TURNS;
		return Strike.DISCHARGE;
	}

	public int count() {
		return cells.length;
	}

	public int cellOf( int index ) {
		return cells[index];
	}

	//The crystal on this cell, or -1.
	public int indexAt( int cell ) {
		for (int i = 0; i < cells.length; i++) if (cells[i] == cell) return i;
		return -1;
	}

	public boolean charged( int index ) {
		return turnsLeft[index] > 0;
	}

	public int[] chargedIndices() {
		int[] found = new int[cells.length];
		int n = 0;
		for (int i = 0; i < cells.length; i++) if (turnsLeft[i] > 0) found[n++] = i;
		return java.util.Arrays.copyOf( found, n );
	}

	//The deer's light reaches this cell: a crystal there is charged in full. False when no crystal stands on it, or it is spent.
	public boolean charge( int cell ) {
		int index = indexAt( cell );
		if (index < 0 || spentLeft[index] > 0) return false;
		turnsLeft[index] = DeerRules.CRYSTAL_CHARGE_TURNS;
		return true;
	}

	//One deer turn passes; the indices of the crystals that changed in it: went dark, or stopped being spent.
	public int[] tick() {
		int[] changed = new int[cells.length];
		int n = 0;
		for (int i = 0; i < cells.length; i++) {
			boolean change = turnsLeft[i] > 0 && --turnsLeft[i] == 0;
			change |= spentLeft[i] > 0 && --spentLeft[i] == 0;
			if (change) changed[n++] = i;
		}
		return java.util.Arrays.copyOf( changed, n );
	}

	//A crystal is struck dark. False when it is not lit (or there is no such crystal).
	public boolean ground( int index ) {
		if (index < 0 || index >= cells.length || turnsLeft[index] <= 0) return false;
		turnsLeft[index] = 0;
		return true;
	}

	public void storeInBundle( Bundle bundle ) {
		bundle.put( TURNS, turnsLeft );
		bundle.put( SPENT, spentLeft );
	}

	//Copies the saved crystal keys (turns and spent) from one bundle to another, so a behaviour that has not yet built its field can
	//hand them on untouched.
	public static void copySaved( Bundle from, Bundle to ) {
		if (from.contains( TURNS )) to.put( TURNS, from.getIntArray( TURNS ) );
		if (from.contains( SPENT )) to.put( SPENT, from.getIntArray( SPENT ) );
	}

	//Missing keys, or a save of another map (a different number of crystals), leave every crystal dark.
	public void restoreFromBundle( Bundle bundle ) {
		java.util.Arrays.fill( turnsLeft, 0 );
		java.util.Arrays.fill( spentLeft, 0 );
		if (bundle.contains( TURNS )) {
			int[] saved = bundle.getIntArray( TURNS );
			if (saved.length == turnsLeft.length) {
				for (int i = 0; i < saved.length; i++) turnsLeft[i] = Math.max( 0, Math.min( DeerRules.CRYSTAL_CHARGE_TURNS, saved[i] ) );
			}
		}
		if (bundle.contains( SPENT )) {
			int[] saved = bundle.getIntArray( SPENT );
			if (saved.length == spentLeft.length) {
				for (int i = 0; i < saved.length; i++) spentLeft[i] = Math.max( 0, Math.min( DeerRules.SPENT_TURNS, saved[i] ) );
			}
		}
	}

	//Every crystal goes dark and recovers (the deer died); the indices of those that were lit or spent.
	public int[] dischargeAll() {
		int[] changed = new int[cells.length];
		int n = 0;
		for (int i = 0; i < cells.length; i++) if (turnsLeft[i] > 0 || spentLeft[i] > 0) changed[n++] = i;
		java.util.Arrays.fill( turnsLeft, 0 );
		java.util.Arrays.fill( spentLeft, 0 );
		return java.util.Arrays.copyOf( changed, n );
	}

	//Every pair of charged crystals no more than range apart (Chebyshev) with a clear line between them. Walls, the deer's cell
	//(deerCell, or -1 for none) and any other crystal (lit or dark) on the line break it. Pairs run in index order.
	public List<Link> links( int width, int height, boolean[] solid, int range, int deerCell ) {
		List<Link> links = new ArrayList<>();
		for (int i = 0; i < cells.length; i++) {
			for (int j = i + 1; j < cells.length; j++) {
				if (turnsLeft[i] <= 0 || turnsLeft[j] <= 0) continue;
				int a = cells[i], b = cells[j];
				if (Math.max( Math.abs( a % width - b % width ), Math.abs( a / width - b / width ) ) > range) continue;
				boolean[] stops = solid.clone();
				for (int k = 0; k < cells.length; k++) if (k != j) stops[cells[k]] = true;
				if (DeerRules.DEER_BLOCKS_LINKS && deerCell >= 0) stops[deerCell] = true;
				int[] line = CageRules.ray( a, b, width, height, stops );
				for (int n = 0; n < line.length; n++) {
					if (line[n] == b) {
						links.add( new Link( a, b, java.util.Arrays.copyOf( line, n ) ) );
						break;
					}
				}
			}
		}
		return links;
	}
}
