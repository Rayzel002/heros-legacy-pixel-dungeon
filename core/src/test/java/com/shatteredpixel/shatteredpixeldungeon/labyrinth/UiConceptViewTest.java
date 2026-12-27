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

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import org.junit.jupiter.api.Test;

class UiConceptViewTest {

	//0 Status (concept)      0,0 80x40
	//  1 hp bar (part)       30,5 40x6
	//  2 buffs (concept)     30,15 40x10
	//    3 buff icon (part)  30,15 8x8
	//4 Toolbar (concept)     0,329 160x26
	//  5 slot (concept)      58,329 20x26
	private List<UiRecord> records() {
		List<UiRecord> r = new ArrayList<>();
		r.add( UiRecordTestSupport.node( 0, -1, 0, "Status", true, 0, 0, 80, 40 ) );
		r.add( UiRecordTestSupport.node( 1, 0, 1, "hp", false, 30, 5, 40, 6 ) );
		r.add( UiRecordTestSupport.node( 2, 0, 1, "Buffs", true, 30, 15, 40, 10 ) );
		r.add( UiRecordTestSupport.node( 3, 2, 2, "icon", false, 30, 15, 8, 8 ) );
		r.add( UiRecordTestSupport.node( 4, -1, 0, "Toolbar", true, 0, 329, 160, 26 ) );
		r.add( UiRecordTestSupport.node( 5, 4, 1, "Slot", true, 58, 329, 20, 26 ) );
		return r;
	}

	private static Set<Integer> set( Integer... values ) {
		return new HashSet<>( Arrays.asList( values ) );
	}

	@Test
	void conceptParentIsTheNearestConceptAncestor() {
		UiConceptView v = new UiConceptView( records() );
		assertEquals( -1, v.conceptParent( 0 ) );
		assertEquals( 0, v.conceptParent( 1 ) );
		assertEquals( 0, v.conceptParent( 2 ) );
		assertEquals( 2, v.conceptParent( 3 ) );
		assertEquals( 4, v.conceptParent( 5 ) );
	}

	@Test
	void partsFoldIntoTheirConceptAndRootsAreAlwaysConcepts() {
		UiConceptView v = new UiConceptView( records() );
		assertTrue( v.isConcept( 0 ) );
		assertFalse( v.isConcept( 1 ) );
		List<UiRecord> orphan = new ArrayList<>();
		orphan.add( UiRecordTestSupport.node( 0, -1, 2, "Lonely", false, 0, 0, 5, 5 ) );
		assertTrue( new UiConceptView( orphan ).isConcept( 0 ) );
	}

	@Test
	void defaultViewShowsTopLevelConceptsOnly() {
		assertEquals( Arrays.asList( 0, 4 ), new UiConceptView( records() ).shown( set() ) );
	}

	@Test
	void expandingShowsConceptChildrenAndNotParts() {
		UiConceptView v = new UiConceptView( records() );
		assertEquals( Arrays.asList( 2 ), v.children( 0 ) );
		assertEquals( Arrays.asList( 0, 2, 4 ), v.shown( set( 0 ) ) );
	}

	@Test
	void aConceptWithoutConceptChildrenExpandsToItsRawParts() {
		UiConceptView v = new UiConceptView( records() );
		assertEquals( Arrays.asList( 3 ), v.children( 2 ) );
		assertEquals( Arrays.asList( 0, 2, 3, 4 ), v.shown( set( 0, 2 ) ) );
		assertTrue( v.children( 1 ).isEmpty() );
	}

	@Test
	void expandAllOpensEveryShownNodeThatHasChildren() {
		UiConceptView v = new UiConceptView( records() );
		Set<Integer> open = v.expandAll( set() );
		assertEquals( set( 0, 4 ), open );
		assertEquals( Arrays.asList( 0, 2, 4, 5 ), v.shown( open ) );
	}

	@Test
	void upGoesToTheConceptParentOrTheRawParentOfAPart() {
		UiConceptView v = new UiConceptView( records() );
		assertEquals( 4, v.up( 5 ) );
		assertEquals( 2, v.up( 3 ) );
		assertEquals( -1, v.up( 0 ) );
	}

	@Test
	void hitStackListsTheTopmostFirst() {
		UiConceptView v = new UiConceptView( records() );
		List<Integer> shown = v.shown( set( 0 ) );
		assertEquals( Arrays.asList( 2, 0 ), v.hitStack( shown, 35, 20 ) );
		assertEquals( Arrays.asList( 0 ), v.hitStack( shown, 5, 5 ) );
		assertTrue( v.hitStack( shown, 120, 200 ).isEmpty() );
	}

	@Test
	void aSecondTapAtTheSameSpotCyclesTheStack() {
		List<Integer> stack = Arrays.asList( 2, 0, 7 );
		assertEquals( 2, UiConceptView.pick( stack, -1, false ) );
		assertEquals( 0, UiConceptView.pick( stack, 2, true ) );
		assertEquals( 7, UiConceptView.pick( stack, 0, true ) );
		assertEquals( 2, UiConceptView.pick( stack, 7, true ) );
		assertEquals( 2, UiConceptView.pick( stack, 0, false ) );
		assertEquals( -1, UiConceptView.pick( new ArrayList<Integer>(), 3, true ) );
	}

	@Test
	void sameSpotMeansWithinThreePixels() {
		assertTrue( UiConceptView.sameSpot( 10, 10, 12, 11 ) );
		assertFalse( UiConceptView.sameSpot( 10, 10, 14, 10 ) );
	}

	@Test
	void longPressPicksTheSmallestPartUnderTheFinger() {
		UiConceptView v = new UiConceptView( records() );
		assertEquals( 3, v.partAt( records(), 32, 17 ) );
		assertEquals( 1, v.partAt( records(), 60, 8 ) );
		assertEquals( -1, v.partAt( records(), 150, 100 ) );
	}

	@Test
	void selectionDimsEverythingExceptItsOwnChildren() {
		UiConceptView v = new UiConceptView( records() );
		assertEquals( UiConceptView.Emphasis.SELECTED, v.emphasis( 0, 0 ) );
		assertEquals( UiConceptView.Emphasis.CHILD, v.emphasis( 2, 0 ) );
		assertEquals( UiConceptView.Emphasis.CHILD, v.emphasis( 3, 0 ) );
		assertEquals( UiConceptView.Emphasis.DIM, v.emphasis( 4, 0 ) );
		assertEquals( UiConceptView.Emphasis.DIM, v.emphasis( 0, 5 ) );
		assertEquals( UiConceptView.Emphasis.NONE, v.emphasis( 4, -1 ) );
	}

	@Test
	void aSignatureFindsTheSameNodeAgainAndSeparatesLookalikes() {
		List<UiRecord> r = new ArrayList<>();
		r.add( UiRecordTestSupport.node( 0, -1, 0, "Slot", true, 0, 0, 5, 5 ) );
		r.add( UiRecordTestSupport.node( 1, -1, 0, "Slot", true, 10, 0, 5, 5 ) );
		UiConceptView v = new UiConceptView( r );
		assertEquals( 1, v.find( v.sig( 1 ) ) );
		assertEquals( 0, v.find( v.sig( 0 ) ) );
		assertEquals( -1, v.find( "nothing" ) );
	}

	@Test
	void aSignatureSurvivesAChangeOfLayerNumber() {
		List<UiRecord> a = new ArrayList<>();
		a.add( UiRecordTestSupport.node( 0, -1, 0, "Toolbar", true, 0, 329, 160, 26 ) );
		List<UiRecord> b = new ArrayList<>();
		b.add( UiRecordTestSupport.node( 0, -1, 0, "Other", true, 0, 0, 5, 5 ) );
		b.add( UiRecordTestSupport.node( 1, -1, 0, "Toolbar", true, 0, 329, 160, 26 ) );
		assertEquals( 1, new UiConceptView( b ).find( new UiConceptView( a ).sig( 0 ) ) );
	}
}
