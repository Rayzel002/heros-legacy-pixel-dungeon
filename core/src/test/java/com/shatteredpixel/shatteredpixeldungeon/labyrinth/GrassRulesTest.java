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

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.shatteredpixel.shatteredpixeldungeon.levels.Terrain;

import org.junit.jupiter.api.Test;

//The deer's grove (phase two): rings of sacred grass round his antler, which of them live, and when they mend him.
class GrassRulesTest {

	private static final int LAIR = DeerRules.LAIR;
	private static final int W = SanctuaryLayout.lairWidth( LAIR );
	private static final int H = SanctuaryLayout.lairHeight( LAIR );
	private static final int STAND = SanctuaryLayout.beastCell( LAIR );

	private static int cell( int x, int y ) {
		return y * W + x;
	}

	private static boolean[] growableMask() {
		int[] tiles = SanctuaryLayout.lairTiles( LAIR );
		boolean[] mask = new boolean[tiles.length];
		for (int c = 0; c < tiles.length; c++) mask[c] = GrassRules.growable( tiles[c] );
		return mask;
	}

	//The map with grass on every ring from 0 to last.
	private static boolean[] livingUpTo( int last ) {
		boolean[] living = new boolean[W * H];
		boolean[] room = SanctuaryLayout.gazeRoom( LAIR );
		for (int r = 0; r <= last; r++) {
			for (int c : GrassRules.ringCells( STAND, r, W, H, room, growableMask() )) living[c] = true;
		}
		return living;
	}

	@Test
	void ringIsChebyshevFromAntler() {
		assertEquals( 0, GrassRules.ring( STAND, STAND, W ) );
		assertEquals( 1, GrassRules.ring( STAND, STAND + 1, W ) );
		assertEquals( 1, GrassRules.ring( STAND, STAND - W - 1, W ) );
		assertEquals( 3, GrassRules.ring( STAND, cell( 10, 5 ), W ) );
		assertEquals( 3, GrassRules.ring( STAND, cell( 4, 10 ), W ) );
	}

	@Test
	void ringCellsSkipWallsPedestalAndOutsideRoom() {
		boolean[] room = SanctuaryLayout.gazeRoom( LAIR );
		boolean[] growable = growableMask();

		//the antler by the altar: pedestal, walls and the north wall are all in its ring 1
		int[] corner = GrassRules.ringCells( cell( 12, 3 ), 1, W, H, room, growable );
		java.util.Set<Integer> found = new java.util.HashSet<>();
		for (int c : corner) found.add( c );
		assertFalse( found.contains( cell( 12, 2 ) ), "the altar is never grass" );
		assertFalse( found.contains( cell( 13, 2 ) ), "no grass in a wall" );
		assertTrue( found.contains( cell( 11, 2 ) ) && found.contains( cell( 11, 3 ) ) && found.contains( cell( 12, 4 ) ) );

		//ring 2 of a stand by the door reaches the hall below the door row: outside his room
		for (int c : GrassRules.ringCells( cell( 7, 13 ), 2, W, H, room, growable )) {
			assertTrue( room[c], "inside his room" );
			assertTrue( c / W <= 14 );
		}
		//the map edge is skipped, never wrapped
		for (int c : GrassRules.ringCells( cell( 0, 0 ), 1, W, H, new boolean[W * H], growable )) fail( "nothing grows outside the room: " + c );
		assertEquals( 8, GrassRules.ringCells( STAND, 1, W, H, room, growable ).length );
		assertEquals( 1, GrassRules.ringCells( STAND, 0, W, H, room, growable ).length );
	}

	private static void fail( String text ) {
		org.junit.jupiter.api.Assertions.fail( text );
	}

	@Test
	void grownIsMinusOneWithoutRingZero() {
		assertEquals( -1, GrassRules.grown( new boolean[W * H], growableMask(), STAND, W, DeerRules.GROVE_RADIUS ) );
		boolean[] ringOneOnly = livingUpTo( 1 );
		ringOneOnly[STAND] = false;
		assertEquals( -1, GrassRules.grown( ringOneOnly, growableMask(), STAND, W, DeerRules.GROVE_RADIUS ) );
	}

	@Test
	void grownStopsAtFirstBrokenRing() {
		boolean[] living = livingUpTo( 3 );
		assertEquals( 3, GrassRules.grown( living, growableMask(), STAND, W, DeerRules.GROVE_RADIUS ) );

		living[STAND + 2 + 2 * W] = false;
		assertEquals( 1, GrassRules.grown( living, growableMask(), STAND, W, DeerRules.GROVE_RADIUS ), "ring 2 has a hole" );
		assertEquals( 2, GrassRules.grown( livingUpTo( 2 ), growableMask(), STAND, W, DeerRules.GROVE_RADIUS ) );
		assertEquals( 2, GrassRules.grown( livingUpTo( 3 ), growableMask(), STAND, W, 2 ), "never past the radius asked" );
	}

	@Test
	void burningGrassIsNotLiving() {
		assertTrue( GrassRules.living( Terrain.GRASS, false ) );
		assertFalse( GrassRules.living( Terrain.GRASS, true ), "Fire leaves the terrain GRASS while it burns" );
	}

	@Test
	void embersAreNotGrass() {
		assertFalse( GrassRules.living( Terrain.EMBERS, false ) );
		assertTrue( GrassRules.growable( Terrain.EMBERS ), "but grass may grow back on them" );
		assertTrue( GrassRules.growable( Terrain.EMPTY ) && GrassRules.growable( Terrain.EMPTY_DECO ) && GrassRules.growable( Terrain.GRASS ) );
		assertFalse( GrassRules.growable( Terrain.PEDESTAL ) || GrassRules.growable( Terrain.WALL ) || GrassRules.growable( Terrain.LOCKED_DOOR ) );
		assertFalse( GrassRules.growable( Terrain.HIGH_GRASS ), "high grass blocks sight, so it never grows" );
	}

	@Test
	void touchesStandCountsOwnCellAndEightNeighbours() {
		boolean[] own = new boolean[W * H];
		own[STAND] = true;
		assertTrue( GrassRules.touchesStand( own, STAND, W ) );
		for (int step : new int[]{ 1, -1, W, -W, W + 1, W - 1, -W + 1, -W - 1 }) {
			boolean[] one = new boolean[W * H];
			one[STAND + step] = true;
			assertTrue( GrassRules.touchesStand( one, STAND, W ), "neighbour " + step );
		}
		assertFalse( GrassRules.touchesStand( new boolean[W * H], STAND, W ) );
	}

	@Test
	void touchesStandFalseWhenOnlyRingTwoLives() {
		boolean[] living = new boolean[W * H];
		boolean[] room = SanctuaryLayout.gazeRoom( LAIR );
		for (int c : GrassRules.ringCells( STAND, 2, W, H, room, growableMask() )) living[c] = true;
		for (int c : GrassRules.ringCells( STAND, 3, W, H, room, growableMask() )) living[c] = true;

		assertFalse( GrassRules.touchesStand( living, STAND, W ) );
	}

	@Test
	void healOnlyWhileTouching() {
		assertEquals( DeerRules.GROVE_HEAL, GrassRules.heal( true, 10, DeerRules.GROVE_HEAL_CAP ) );
		assertEquals( 0, GrassRules.heal( false, 10, DeerRules.GROVE_HEAL_CAP ) );
	}

	@Test
	void noHealWhileFireBurnsInTheGrove() {
		assertEquals( 0, GrassRules.heal( true, true, 10, DeerRules.GROVE_HEAL_CAP ), "he cannot mend while it burns" );
		assertEquals( DeerRules.GROVE_HEAL, GrassRules.heal( true, false, 10, DeerRules.GROVE_HEAL_CAP ) );
	}

	@Test
	void healNeverAboveCap() {
		int cap = DeerRules.GROVE_HEAL_CAP;
		for (int hp = 1; hp <= DeerRules.HP; hp++) {
			int healed = hp + GrassRules.heal( true, hp, cap );
			assertTrue( healed <= Math.max( hp, cap ), "hp " + hp );
		}
		assertEquals( 1, GrassRules.heal( true, cap - 1, cap ) );
		assertEquals( 0, GrassRules.heal( true, cap, cap ) );
		assertEquals( 0, GrassRules.heal( true, cap + 5, cap ), "above the cap he is not pulled down, only not healed" );
	}

	@Test
	void healZeroWhenDead() {
		assertEquals( 0, GrassRules.heal( true, 0, DeerRules.GROVE_HEAL_CAP ) );
		assertEquals( 0, GrassRules.heal( true, -3, DeerRules.GROVE_HEAL_CAP ) );
	}
}
