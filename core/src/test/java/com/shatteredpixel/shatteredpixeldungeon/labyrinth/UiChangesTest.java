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

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.Test;

class UiChangesTest {

	private List<UiRecord> status( float w, boolean hpVisible, String hpText ) {
		List<UiRecord> r = new ArrayList<>();
		r.add( UiRecordTestSupport.node( 0, -1, 0, "Status", true, 0, 0, w, 40 ) );
		r.add( hpVisible
				? UiRecordTestSupport.withText( 1, 0, 1, "hpText", false, hpText, 30, 5, 20, 6 )
				: UiRecordTestSupport.invisible( 1, 0, 1, "hpText", false, 30, 5, 20, 6 ) );
		r.add( UiRecordTestSupport.node( 2, -1, 0, "Toolbar", true, 0, 329, 160, 26 ) );
		return r;
	}

	private boolean flashing( UiChanges c, List<UiRecord> r, int i, long now ) {
		return c.flashing( new UiConceptView( r ).sig( i ), now );
	}

	private UiChanges tracker( List<UiRecord> first ) {
		UiChanges c = new UiChanges();
		c.update( first, new UiConceptView( first ), 0 );
		return c;
	}

	@Test
	void theFirstLookFlashesNothing() {
		List<UiRecord> r = status( 80, true, "10/10" );
		UiChanges c = tracker( r );
		for (int i = 0; i < r.size(); i++) assertFalse( flashing( c, r, i, 0 ) );
	}

	@Test
	void anUnchangedRefreshFlashesNothing() {
		UiChanges c = tracker( status( 80, true, "10/10" ) );
		List<UiRecord> same = status( 80, true, "10/10" );
		c.update( same, new UiConceptView( same ), 100 );
		for (int i = 0; i < same.size(); i++) assertFalse( flashing( c, same, i, 100 ) );
	}

	@Test
	void aMovedOrResizedConceptFlashesForHalfASecond() {
		UiChanges c = tracker( status( 80, true, "10/10" ) );
		List<UiRecord> wider = status( 90, true, "10/10" );
		c.update( wider, new UiConceptView( wider ), 1000 );
		assertTrue( flashing( c, wider, 0, 1000 ) );
		assertTrue( flashing( c, wider, 0, 1499 ) );
		assertFalse( flashing( c, wider, 0, 1501 ) );
		assertFalse( flashing( c, wider, 2, 1000 ) );
	}

	@Test
	void aChangedTextFlashesThePartAndItsConcept() {
		UiChanges c = tracker( status( 80, true, "10/10" ) );
		List<UiRecord> hurt = status( 80, true, "7/10" );
		c.update( hurt, new UiConceptView( hurt ), 1000 );
		assertTrue( flashing( c, hurt, 1, 1000 ) );
		assertTrue( flashing( c, hurt, 0, 1000 ) );
	}

	@Test
	void aVisibilityChangeFlashes() {
		UiChanges c = tracker( status( 80, true, "10/10" ) );
		List<UiRecord> hidden = status( 80, false, "" );
		c.update( hidden, new UiConceptView( hidden ), 1000 );
		assertTrue( flashing( c, hidden, 0, 1000 ) );
	}

	@Test
	void somethingThatAppearsAfterTheFirstLookFlashes() {
		List<UiRecord> before = new ArrayList<>();
		before.add( UiRecordTestSupport.node( 0, -1, 0, "Status", true, 0, 0, 80, 40 ) );
		UiChanges c = tracker( before );
		List<UiRecord> after = new ArrayList<>( before );
		after.add( UiRecordTestSupport.node( 1, -1, 0, "Boss bar", true, 48, 32, 64, 16 ) );
		c.update( after, new UiConceptView( after ), 1000 );
		assertTrue( flashing( c, after, 1, 1000 ) );
		assertFalse( flashing( c, after, 0, 1000 ) );
	}

	@Test
	void clearingForgetsEverything() {
		UiChanges c = tracker( status( 80, true, "10/10" ) );
		c.clear();
		List<UiRecord> r = status( 90, true, "10/10" );
		c.update( r, new UiConceptView( r ), 1000 );
		assertFalse( flashing( c, r, 0, 1000 ) );
	}

	@Test
	void aFlashIsActiveUntilItsTimeIsUp() {
		UiChanges c = tracker( status( 80, true, "10/10" ) );
		List<UiRecord> wider = status( 90, true, "10/10" );
		c.update( wider, new UiConceptView( wider ), 1000 );
		assertTrue( c.anyActive( 1000 ) );
		assertTrue( c.anyActive( 1500 ) );
		assertFalse( c.anyActive( 1501 ) );
	}

	@Test
	void nothingIsActiveBeforeAnyChange() {
		assertFalse( tracker( status( 80, true, "10/10" ) ).anyActive( 0 ) );
	}
}
