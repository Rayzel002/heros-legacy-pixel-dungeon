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
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.watabou.utils.Bundle;
import org.junit.jupiter.api.Test;

//The deer's mirrors: where each stands, the cap of three, and a save that still loads from every older build.
class MirrorFieldTest {

	private static final int A = 100, B = 120, C = 140, D = 160;

	@Test
	void newMirrorIsBornAndBlocks() {
		MirrorField field = new MirrorField();

		assertTrue( field.born( A ) );

		assertTrue( field.has( A ) );
		assertTrue( field.blocks( A ), "it blocks the light until it reflects" );
		assertEquals( 1, field.count() );
		assertFalse( field.blocks( B ) );
	}

	@Test
	void capRefusesOneMoreThanMax() {
		MirrorField field = new MirrorField();
		assertTrue( field.born( A ) );
		assertTrue( field.born( B ) );
		assertEquals( DeerRules.MAX_MIRRORS, field.count() );

		assertFalse( field.born( D ) );

		assertEquals( DeerRules.MAX_MIRRORS, field.count() );
		assertFalse( field.has( D ) );
		assertFalse( field.born( A ), "and never twice on one cell" );
	}

	@Test
	void shatterRemovesAndFreesCap() {
		MirrorField field = new MirrorField();
		field.born( A );
		field.born( B );

		assertTrue( field.shatter( B ) );

		assertFalse( field.has( B ) );
		assertEquals( 1, field.count() );
		assertTrue( field.born( D ) );
		assertFalse( field.shatter( 999 ) );
	}

	@Test
	void reconcileRemovesStrayMobsAndAddsMissing() {
		MirrorField field = new MirrorField();
		field.born( A );
		field.born( B );

		MirrorField.Reconcile result = field.reconcile( new int[]{ B, 55, 77 } );

		assertArrayEquals( new int[]{ 55, 77 }, result.strays, "mobs the field does not know are removed" );
		assertArrayEquals( new int[]{ A }, result.missing, "a field entry with no mob gets one" );
		assertEquals( 2, field.count() );
	}

	@Test
	void reconcileWithDuplicateMobsKeepsOnePerCell() {
		MirrorField field = new MirrorField();
		field.born( A );

		MirrorField.Reconcile result = field.reconcile( new int[]{ A, A } );

		assertArrayEquals( new int[]{ A }, result.strays, "the second mob on a cell is a stray" );
		assertEquals( 0, result.missing.length );
	}

	@Test
	void saveRestoreRoundTrip() {
		MirrorField field = new MirrorField();
		field.born( A );
		field.born( B );
		Bundle bundle = new Bundle();

		field.storeInBundle( bundle );
		MirrorField loaded = new MirrorField();
		loaded.restoreFromBundle( bundle );

		assertEquals( 2, loaded.count() );
		assertTrue( loaded.has( A ) && loaded.has( B ) );
	}

	@Test
	void restoreIgnoresRev6KeysGivesEmptyField() {
		Bundle old = new Bundle();
		old.put( "deer_mirror_face", new int[]{ 1, 2, 3, 0, 1, 2, 3, 0 } );
		old.put( "deer_mirror_crack", new int[]{ 5, 0, 0, 0, 0, 0, 0, 0 } );
		old.put( "deer_mirror_stall", new int[]{ 2, 3 } );

		MirrorField loaded = new MirrorField();
		loaded.born( A );
		loaded.restoreFromBundle( old );

		assertEquals( 0, loaded.count() );
	}

	@Test
	void restoreFromRev7AndRev71SavesKeepsTheCellsAndIgnoresTheRest() {
		Bundle old = new Bundle();
		old.put( "deer_mirror7_cells", new int[]{ A, B } );
		old.put( "deer_mirror7_facing", new boolean[]{ false, true } );
		old.put( "deer_mirror7_stall", new int[]{ A, 4 } );
		old.put( "deer_mirror71_taught", true );

		MirrorField loaded = new MirrorField();
		loaded.restoreFromBundle( old );

		assertEquals( 2, loaded.count() );
		assertTrue( loaded.blocks( A ) && loaded.blocks( B ), "every mirror is facing now, whatever it was" );
	}

	@Test
	void restoreDropsBadCellsDuplicatesAndExtras() {
		Bundle bundle = new Bundle();
		bundle.put( "deer_mirror7_cells", new int[]{ A, -4, A, 99999, B, C, D } );

		MirrorField loaded = new MirrorField();
		loaded.restoreFromBundle( bundle );

		assertEquals( DeerRules.MAX_MIRRORS, loaded.count(), "bad cells and the duplicate are dropped, then the cap" );
		assertTrue( loaded.has( A ) && loaded.has( B ) );
		assertFalse( loaded.has( C ) || loaded.has( D ) );
	}
}
