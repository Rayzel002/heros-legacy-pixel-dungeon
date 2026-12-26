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

import com.shatteredpixel.shatteredpixeldungeon.levels.Terrain;

import java.util.List;
import org.junit.jupiter.api.Test;

//The relay crystals' charge and the arc lines between charged pairs, on the real map (NW (4,4), NE (10,4), SW (4,10), SE (10,10)).
class CrystalFieldTest {

	private static final int LAIR = DeerRules.LAIR;
	private static final int W = SanctuaryLayout.lairWidth( LAIR );
	private static final int H = SanctuaryLayout.lairHeight( LAIR );
	private static final int DEER = SanctuaryLayout.beastCell( LAIR );
	//Unwired since revision 6 (the map has no crystals); the field stays loadable and tested for old saves
	private static final int[] CRYSTALS = { 4 * W + 4, 4 * W + 10, 10 * W + 4, 10 * W + 10 };

	private static CrystalField field() {
		return new CrystalField( CRYSTALS );
	}

	private static boolean[] solid() {
		int[] tiles = SanctuaryLayout.lairTiles( LAIR );
		boolean[] solid = new boolean[tiles.length];
		for (int c = 0; c < tiles.length; c++) solid[c] = tiles[c] == Terrain.WALL || tiles[c] == Terrain.LOCKED_DOOR;
		return solid;
	}

	private static int cell( int x, int y ) {
		return y * W + x;
	}

	private static CrystalField allCharged() {
		CrystalField field = field();
		for (int c : CRYSTALS) field.charge( c );
		return field;
	}

	@Test
	void chargeCountsDownAndGoesDarkAfterTheLastTurn() {
		CrystalField field = field();
		assertTrue( field.charge( cell( 10, 4 ) ) );
		assertTrue( field.charged( 1 ) );

		for (int turn = 1; turn < DeerRules.CRYSTAL_CHARGE_TURNS; turn++) {
			assertEquals( 0, field.tick().length, "still lit on turn " + turn );
		}
		assertTrue( field.charged( 1 ) );
		assertArrayEquals( new int[]{ 1 }, field.tick() );
		assertFalse( field.charged( 1 ) );
	}

	@Test
	void chargeRefreshesToFull() {
		CrystalField field = field();
		field.charge( cell( 10, 4 ) );
		for (int i = 0; i < 5; i++) field.tick();

		field.charge( cell( 10, 4 ) );

		for (int turn = 1; turn < DeerRules.CRYSTAL_CHARGE_TURNS; turn++) field.tick();
		assertTrue( field.charged( 1 ), "a fresh hit gave it a whole charge again" );
	}

	@Test
	void chargingAnEmptyCellDoesNothing() {
		CrystalField field = field();

		assertFalse( field.charge( cell( 7, 3 ) ) );
		assertEquals( -1, field.indexAt( cell( 7, 3 ) ) );
		assertEquals( 1, field.indexAt( cell( 10, 4 ) ) );
		assertEquals( 0, field.chargedIndices().length );
	}

	@Test
	void groundDarkens() {
		CrystalField field = allCharged();

		assertTrue( field.ground( 2 ) );

		assertFalse( field.charged( 2 ) );
		assertArrayEquals( new int[]{ 0, 1, 3 }, field.chargedIndices() );
		assertFalse( field.ground( 2 ), "already dark" );
		assertFalse( field.ground( 9 ), "no such crystal" );
	}

	@Test
	void saveRestoreTurns() {
		CrystalField field = field();
		field.charge( cell( 4, 4 ) );
		for (int i = 0; i < 6; i++) field.tick();
		com.watabou.utils.Bundle bundle = new com.watabou.utils.Bundle();
		field.storeInBundle( bundle );

		CrystalField loaded = field();
		loaded.restoreFromBundle( bundle );

		assertTrue( loaded.charged( 0 ) );
		for (int turn = 1; turn < DeerRules.CRYSTAL_CHARGE_TURNS - 6; turn++) assertEquals( 0, loaded.tick().length );
		assertArrayEquals( new int[]{ 0 }, loaded.tick(), "it had exactly the turns it was saved with" );
	}

	@Test
	void missingOrMismatchedSavedTurnsLeaveEveryCrystalDark() {
		CrystalField loaded = field();
		loaded.restoreFromBundle( new com.watabou.utils.Bundle() );
		assertEquals( 0, loaded.chargedIndices().length );

		com.watabou.utils.Bundle other = new com.watabou.utils.Bundle();
		new CrystalField( new int[]{ 5, 6 } ).storeInBundle( other );
		loaded.restoreFromBundle( other );
		assertEquals( 0, loaded.chargedIndices().length, "another map's save" );
	}

	// ---- partners, strikes and SPENT ----

	@Test
	void partnersMirrorThroughHisCell() {
		CrystalField field = field();

		assertEquals( 3, field.partnerOf( 0, DEER, W ) );
		assertEquals( 2, field.partnerOf( 1, DEER, W ) );
		assertEquals( 1, field.partnerOf( 2, DEER, W ) );
		assertEquals( 0, field.partnerOf( 3, DEER, W ) );
		assertEquals( -1, field.partnerOf( 9, DEER, W ) );
	}

	@Test
	void litCrystalWithALitTwinDischargesBoth() {
		CrystalField field = field();
		field.charge( cell( 4, 4 ) );
		field.charge( cell( 10, 10 ) );

		assertEquals( CrystalField.Strike.DISCHARGE, field.strike( 0, DEER, W ) );

		for (int i : new int[]{ 0, 3 }) {
			assertFalse( field.charged( i ) );
			assertTrue( field.spent( i ) );
		}
		assertFalse( field.spent( 1 ) );
	}

	@Test
	void litCrystalWithADarkTwinOnlyGrounds() {
		CrystalField field = field();
		field.charge( cell( 4, 4 ) );

		assertEquals( CrystalField.Strike.GROUND, field.strike( 0, DEER, W ) );

		assertFalse( field.charged( 0 ) );
		assertFalse( field.spent( 0 ), "grounding spends nothing" );
		assertFalse( field.spent( 3 ) );
	}

	@Test
	void darkAndSpentCrystalsIgnoreAStrike() {
		CrystalField field = field();
		assertEquals( CrystalField.Strike.NONE, field.strike( 1, DEER, W ), "dark" );
		field.charge( cell( 4, 4 ) );
		field.charge( cell( 10, 10 ) );
		field.strike( 0, DEER, W );
		assertEquals( CrystalField.Strike.NONE, field.strike( 0, DEER, W ), "spent" );
		assertEquals( CrystalField.Strike.NONE, field.strike( 3, DEER, W ), "its twin is spent too" );
		assertEquals( CrystalField.Strike.NONE, field.strike( 9, DEER, W ), "no such crystal" );
	}

	@Test
	void spentCannotBeChargedAndNeverLinks() {
		CrystalField field = field();
		field.charge( cell( 4, 4 ) );
		field.charge( cell( 10, 10 ) );
		field.strike( 0, DEER, W );

		assertFalse( field.charge( cell( 4, 4 ) ) );
		field.charge( cell( 10, 4 ) );
		field.charge( cell( 4, 10 ) );
		assertEquals( 2, field.chargedIndices().length, "only the two that are not spent" );
		for (CrystalField.Link link : field.links( W, H, solid(), DeerRules.ARC_MAX_RANGE, DEER )) {
			assertTrue( link.a != cell( 4, 4 ) && link.b != cell( 4, 4 ) && link.a != cell( 10, 10 ) && link.b != cell( 10, 10 ) );
		}
	}

	@Test
	void spentLastsSpentTurns() {
		CrystalField field = field();
		field.charge( cell( 4, 4 ) );
		field.charge( cell( 10, 10 ) );
		field.strike( 0, DEER, W );

		for (int turn = 1; turn < DeerRules.SPENT_TURNS; turn++) assertEquals( 0, field.tick().length, "turn " + turn );
		assertTrue( field.spent( 0 ) );
		assertArrayEquals( new int[]{ 0, 3 }, field.tick(), "both recover together" );
		assertFalse( field.spent( 0 ) );
		assertTrue( field.charge( cell( 4, 4 ) ), "and can be lit again" );
	}

	@Test
	void spentSaveRestoreAndMissingKeyIsZero() {
		CrystalField field = field();
		field.charge( cell( 4, 4 ) );
		field.charge( cell( 10, 10 ) );
		field.strike( 0, DEER, W );
		for (int i = 0; i < 4; i++) field.tick();
		com.watabou.utils.Bundle bundle = new com.watabou.utils.Bundle();
		field.storeInBundle( bundle );

		CrystalField loaded = field();
		loaded.restoreFromBundle( bundle );
		assertTrue( loaded.spent( 0 ) && loaded.spent( 3 ) );
		for (int turn = 1; turn < DeerRules.SPENT_TURNS - 4; turn++) assertEquals( 0, loaded.tick().length );
		assertEquals( 2, loaded.tick().length, "it had the turns it was saved with" );

		com.watabou.utils.Bundle older = new com.watabou.utils.Bundle();
		older.put( "deer_crystal_turns", new int[]{ 3, 0, 0, 0 } );
		CrystalField fromOlder = field();
		fromOlder.restoreFromBundle( older );
		assertTrue( fromOlder.charged( 0 ) );
		assertFalse( fromOlder.spent( 0 ), "no spent key: nothing is spent" );
	}

	@Test
	void dischargeAllAlsoClearsSpent() {
		CrystalField field = field();
		field.charge( cell( 4, 4 ) );
		field.charge( cell( 10, 10 ) );
		field.strike( 0, DEER, W );

		assertArrayEquals( new int[]{ 0, 3 }, field.dischargeAll() );
		assertFalse( field.spent( 0 ) );
	}

	@Test
	void oneChargedCrystalMakesNoArc() {
		CrystalField field = field();
		field.charge( cell( 4, 4 ) );

		assertTrue( field.links( W, H, solid(), DeerRules.ARC_MAX_RANGE, DEER ).isEmpty() );
	}

	@Test
	void twoNeighbouringChargedCrystalsMakeOneArcThroughTheCellsBetween() {
		CrystalField field = field();
		field.charge( cell( 4, 4 ) );
		field.charge( cell( 10, 4 ) );

		List<CrystalField.Link> links = field.links( W, H, solid(), DeerRules.ARC_MAX_RANGE, DEER );

		assertEquals( 1, links.size() );
		assertEquals( cell( 4, 4 ), links.get( 0 ).a );
		assertEquals( cell( 10, 4 ), links.get( 0 ).b );
		assertArrayEquals( new int[]{ cell( 5, 4 ), cell( 6, 4 ), cell( 7, 4 ), cell( 8, 4 ), cell( 9, 4 ) }, links.get( 0 ).between );
	}

	@Test
	void deerCellBreaksLinks() {
		CrystalField field = field();
		field.charge( cell( 4, 4 ) );
		field.charge( cell( 10, 10 ) );

		assertTrue( field.links( W, H, solid(), DeerRules.ARC_MAX_RANGE, DEER ).isEmpty(), "the diagonal runs through him" );
		assertEquals( 1, field.links( W, H, solid(), DeerRules.ARC_MAX_RANGE, -1 ).size(), "without the stop it would link" );
	}

	@Test
	void onlyTheFourSidesLink() {
		List<CrystalField.Link> links = allCharged().links( W, H, solid(), DeerRules.ARC_MAX_RANGE, DEER );

		assertEquals( 4, links.size() );
		int cells = 0;
		for (CrystalField.Link link : links) {
			cells += link.between.length;
			for (int c : link.between) {
				int x = c % W, y = c / W;
				assertTrue( x == 4 || x == 10 || y == 4 || y == 10, "a side of the box at radius 3" );
			}
		}
		assertEquals( 20, cells, "four sides of five cells" );
	}

	@Test
	void pairsOnlyWithinRange() {
		CrystalField field = new CrystalField( new int[]{ cell( 2, 5 ), cell( 12, 5 ) } );
		field.charge( cell( 2, 5 ) );
		field.charge( cell( 12, 5 ) );

		assertTrue( field.links( W, H, solid(), 6, -1 ).isEmpty(), "ten apart" );
		assertEquals( 1, field.links( W, H, solid(), 10, -1 ).size() );
	}

	@Test
	void crystalCellsAreNeverInArcCells() {
		CrystalField field = allCharged();

		for (CrystalField.Link link : field.links( W, H, solid(), DeerRules.ARC_MAX_RANGE, DEER )) {
			for (int c : link.between) assertEquals( -1, field.indexAt( c ) );
		}
	}

	@Test
	void aWallBetweenBlocksTheLink() {
		boolean[] solid = solid();
		solid[cell( 7, 4 )] = true;
		CrystalField field = field();
		field.charge( cell( 4, 4 ) );
		field.charge( cell( 10, 4 ) );

		assertTrue( field.links( W, H, solid, DeerRules.ARC_MAX_RANGE, DEER ).isEmpty() );
	}

	@Test
	void dischargeAllReportsWhichWereLit() {
		CrystalField field = field();
		field.charge( cell( 4, 4 ) );
		field.charge( cell( 4, 10 ) );

		assertArrayEquals( new int[]{ 0, 2 }, field.dischargeAll() );
		assertEquals( 0, field.chargedIndices().length );
		assertEquals( 0, field.dischargeAll().length );
	}
}
