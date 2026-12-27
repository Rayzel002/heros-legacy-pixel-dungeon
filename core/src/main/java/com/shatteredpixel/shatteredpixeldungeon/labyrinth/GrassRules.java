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

import com.shatteredpixel.shatteredpixeldungeon.levels.Terrain;

//The deer's antler grove (phase two): which cells grass may grow on, which rings of it live, and when it mends him. Pure, so it is
//unit-tested. A ring is the set of cells at one king's-move distance from his cell (ring 0 is his cell, where the antler took root).
//The grove is never saved: the map holds the grass and the rings are worked out from it.
public class GrassRules {

	//King's-move distance of a cell from the antler.
	public static int ring( int stand, int cell, int width ) {
		return Math.max( Math.abs( cell % width - stand % width ), Math.abs( cell / width - stand / width ) );
	}

	//Living grass: the terrain is GRASS and no Fire burns on it (Shattered's Fire keeps the terrain GRASS until the cell has burned for
	//four turns, then it is EMBERS).
	public static boolean living( int terrain, boolean burning ) {
		return terrain == Terrain.GRASS && !burning;
	}

	//Where grass may grow: bare floor, embers and grass itself. Never the altar, a wall or a door, and never HIGH_GRASS (it blocks sight).
	public static boolean growable( int terrain ) {
		return terrain == Terrain.EMPTY || terrain == Terrain.EMPTY_DECO || terrain == Terrain.EMBERS || terrain == Terrain.GRASS;
	}

	//The cells of one ring that grass may grow on, in cell order: on the map, in his room and growable.
	public static int[] ringCells( int stand, int r, int width, int height, boolean[] inRoom, boolean[] growable ) {
		int sx = stand % width, sy = stand / width;
		int[] found = new int[8 * Math.max( r, 1 )];
		int n = 0;
		for (int y = sy - r; y <= sy + r; y++) {
			if (y < 0 || y >= height) continue;
			for (int x = sx - r; x <= sx + r; x++) {
				if (x < 0 || x >= width || Math.max( Math.abs( x - sx ), Math.abs( y - sy ) ) != r) continue;
				int c = y * width + x;
				if (inRoom[c] && growable[c]) found[n++] = c;
			}
		}
		return java.util.Arrays.copyOf( found, n );
	}

	//The largest ring r (up to radius) such that rings 0..r are all fully living, or -1 when ring 0 (his own cell) is not. A ring with no
	//growable cell counts as grown.
	public static int grown( boolean[] living, boolean[] growable, int stand, int width, int radius ) {
		int height = living.length / width;
		boolean[] everywhere = new boolean[living.length];
		java.util.Arrays.fill( everywhere, true );
		int grown = -1;
		for (int r = 0; r <= radius; r++) {
			int[] cells = ringCells( stand, r, width, height, everywhere, growable );
			if (r == 0 && cells.length == 0) return -1;
			for (int c : cells) if (!living[c]) return grown;
			grown = r;
		}
		return grown;
	}

	//True when his own cell or any of the eight round him holds living grass: the grove touches him.
	public static boolean touchesStand( boolean[] living, int stand, int width ) {
		int sx = stand % width, sy = stand / width;
		int height = living.length / width;
		for (int y = Math.max( 0, sy - 1 ); y <= Math.min( height - 1, sy + 1 ); y++) {
			for (int x = Math.max( 0, sx - 1 ); x <= Math.min( width - 1, sx + 1 ); x++) {
				if (living[y * width + x]) return true;
			}
		}
		return false;
	}

	//As above, but nothing while Fire burns anywhere in the grove: he cannot mend while it burns.
	public static int heal( boolean touching, boolean fireInGrove, int hp, int cap ) {
		return fireInGrove ? 0 : heal( touching, hp, cap );
	}

	//What the grove heals this turn: GROVE_HEAL while it touches him, never above the cap, nothing for a dead deer or one at the cap.
	public static int heal( boolean touching, int hp, int cap ) {
		if (!touching || hp <= 0 || hp >= cap) return 0;
		return Math.min( DeerRules.GROVE_HEAL, cap - hp );
	}
}
