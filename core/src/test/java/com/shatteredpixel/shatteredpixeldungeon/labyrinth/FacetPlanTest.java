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

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

//FacetPlan is kept for phase 2 (the facets): with none, it is the straight line to the first wall or crystal. Not used by the deer yet.
class FacetPlanTest {

	private static final int W = 15, H = 20;

	private static boolean[] walls() {
		boolean[] solid = new boolean[W * H];
		for (int x = 0; x < W; x++) solid[x] = solid[( H - 1 ) * W + x] = true;
		for (int y = 0; y < H; y++) solid[y * W] = solid[y * W + W - 1] = true;
		return solid;
	}

	@Test
	void traceWithoutFacetsEqualsTheStraightLine() {
		int from = 3 * W + 4, through = 8 * W + 9;

		FacetPlan.Path path = FacetPlan.trace( from, through, W, H, walls(), new boolean[W * H] );

		assertArrayEquals( CageRules.ray( from, through, W, H, walls() ), path.cells );
		assertEquals( -1, path.crystalCell );
		assertEquals( FacetPlan.End.WALL, path.end );
	}

	@Test
	void traceStopsBeforeACrystalAndReportsIt() {
		boolean[] crystal = new boolean[W * H];
		crystal[5 * W + 7] = true;

		FacetPlan.Path path = FacetPlan.trace( 3 * W + 7, 7 * W + 7, W, H, walls(), crystal );

		assertEquals( FacetPlan.End.CRYSTAL, path.end );
		assertEquals( 5 * W + 7, path.crystalCell );
		assertArrayEquals( new int[]{ 4 * W + 7 }, path.cells );
	}
}
