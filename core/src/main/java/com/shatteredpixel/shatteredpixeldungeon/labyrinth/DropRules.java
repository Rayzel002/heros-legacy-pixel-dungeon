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

//Where a dying beast's drops may land: on a cell the hero can walk to, never on a seal or brazier stand. Pure; cells are
//indices into a row-major map.
public class DropRules {

	//The cells the hero can walk to from where they stand (eight-way steps over walkable cells; the start always counts).
	public static boolean[] reachable( boolean[] walkable, int width, int from ) {
		boolean[] seen = new boolean[walkable.length];
		if (from < 0 || from >= seen.length || width <= 0) return seen;
		int height = walkable.length / width;
		java.util.ArrayDeque<Integer> queue = new java.util.ArrayDeque<>();
		queue.add( from );
		seen[from] = true;
		while (!queue.isEmpty()) {
			int c = queue.poll();
			for (int dy = -1; dy <= 1; dy++) {
				for (int dx = -1; dx <= 1; dx++) {
					int x = c % width + dx, y = c / width + dy;
					if (x < 0 || x >= width || y < 0 || y >= height) continue;
					int n = y * width + x;
					if (seen[n] || !walkable[n]) continue;
					seen[n] = true;
					queue.add( n );
				}
			}
		}
		return seen;
	}

	//Up to count drop cells: the free cells nearest the death cell that the hero can reach and that are no stand; when too few
	//qualify, the free cells beside the hero make up the rest.
	public static int[] cells( int origin, int hero, int width, boolean[] free, boolean[] reachable, int[] stands, int count ) {
		boolean[] usable = new boolean[free.length];
		for (int c = 0; c < usable.length; c++) usable[c] = free[c] && reachable[c];
		for (int stand : stands) {
			if (stand >= 0 && stand < usable.length) usable[stand] = false;
		}
		int[] found = SanctuaryRules.dropCells( origin, width, usable, count );
		if (found.length >= count || hero < 0) return found;
		int[] all = java.util.Arrays.copyOf( found, count );
		int n = found.length;
		int height = free.length / width;
		for (int dy = -1; dy <= 1 && n < count; dy++) {
			for (int dx = -1; dx <= 1 && n < count; dx++) {
				int x = hero % width + dx, y = hero / width + dy;
				if (x < 0 || x >= width || y < 0 || y >= height) continue;
				int cell = y * width + x;
				boolean isStand = false, taken = false;
				for (int stand : stands) isStand |= stand == cell;
				for (int i = 0; i < n; i++) taken |= all[i] == cell;
				if (free[cell] && !isStand && !taken) all[n++] = cell;
			}
		}
		return java.util.Arrays.copyOf( all, n );
	}
}
