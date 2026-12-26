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

//The deer's beam path with no facets: the straight line from his stand through the hero and on to the first wall or relay
//crystal. Revision 2's facets will bend this path; the BeamPlan asks here so that change touches nothing else. Pure, so it is
//unit-tested. It never uses Ballistica (whose loop skips the map's border ring): the line is CageRules.ray.
public class FacetPlan {

	//How the path ended: on a wall or the map's edge, or on a relay crystal (which is not part of the path's cells).
	public enum End { WALL, CRYSTAL }

	public static class Path {
		//The lit cells in order from the deer, never his own and never a crystal's
		public final int[] cells;
		//The crystal the path ended on, or -1
		public final int crystalCell;
		public final End end;

		Path( int[] cells, int crystalCell, End end ) {
			this.cells = cells;
			this.crystalCell = crystalCell;
			this.end = end;
		}
	}

	//The path from from, through through (the hero's cell) and on. solid and crystal are by cell.
	public static Path trace( int from, int through, int width, int height, boolean[] solid, boolean[] crystal ) {
		int[] line = CageRules.ray( from, through, width, height, solid );
		for (int i = 0; i < line.length; i++) {
			if (line[i] < crystal.length && crystal[line[i]]) {
				return new Path( java.util.Arrays.copyOf( line, i ), line[i], End.CRYSTAL );
			}
		}
		return new Path( line, -1, End.WALL );
	}
}
