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
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

class UiShownTest {

	@AfterEach
	void restore() {
		UiToggles.hit = false;
		UiToggles.viewMode = UiToggles.ViewMode.CONCEPTS;
		UiToggles.mode = UiInspectRules.Mode.UI;
		UiToggles.expandedSigs.clear();
	}

	//0 Status (concept) 1 hp (part of 0) 2 Buffs (concept in 0) 3 Toolbar (concept) 4 blocker (PointerArea)
	private List<UiRecord> records() {
		List<UiRecord> r = new ArrayList<>();
		r.add( UiRecordTestSupport.node( 0, -1, 0, "Status", true, 0, 0, 80, 40 ) );
		r.add( UiRecordTestSupport.node( 1, 0, 1, "hp", false, 30, 5, 40, 6 ) );
		r.add( UiRecordTestSupport.node( 2, 0, 1, "Buffs", true, 30, 15, 40, 10 ) );
		r.add( UiRecordTestSupport.node( 3, -1, 0, "Toolbar", true, 0, 329, 160, 26 ) );
		r.add( UiRecordTestSupport.hitArea( 4, "blocker", 0, 0, 160, 20, 0, true, false ) );
		return r;
	}

	private List<UiRecord> visible( List<UiRecord> r ) {
		return UiInspectRules.filter( r, -1, UiInspectRules.Mode.UI, false );
	}

	@Test
	void theConceptViewShowsTheTopLevelConceptsByDefault() {
		List<UiRecord> r = records();
		UiConceptView v = new UiConceptView( r );
		assertEquals( Arrays.asList( 0, 3, 4 ), UiShown.choose( r, visible( r ), v, -1, -1 ) );
	}

	@Test
	void anExpandedSignatureOpensItsConcept() {
		List<UiRecord> r = records();
		UiConceptView v = new UiConceptView( r );
		UiToggles.expandedSigs.add( v.sig( 0 ) );
		assertEquals( Arrays.asList( 0, 2, 3, 4 ), UiShown.choose( r, visible( r ), v, -1, -1 ) );
	}

	@Test
	void thePartsViewShowsEveryVisibleRecord() {
		List<UiRecord> r = records();
		UiToggles.viewMode = UiToggles.ViewMode.PARTS;
		assertEquals( Arrays.asList( 0, 1, 2, 3, 4 ), UiShown.choose( r, visible( r ), new UiConceptView( r ), -1, -1 ) );
	}

	@Test
	void hitModeShowsOnlyPointerAreasEvenInvisibleOnes() {
		List<UiRecord> r = records();
		UiToggles.hit = true;
		assertEquals( Arrays.asList( 4 ), UiShown.choose( r, visible( r ), new UiConceptView( r ), -1, -1 ) );
	}

	@Test
	void theSelectionAndTheAnchorAreShownEvenWhenTheViewWouldFoldThem() {
		List<UiRecord> r = records();
		UiConceptView v = new UiConceptView( r );
		List<Integer> shown = UiShown.choose( r, visible( r ), v, 1, 2 );
		assertTrue( shown.contains( 1 ) && shown.contains( 2 ), shown.toString() );
	}

	@Test
	void signaturesThatAreGoneAreIgnored() {
		List<UiRecord> r = records();
		UiConceptView v = new UiConceptView( r );
		java.util.Set<String> sigs = new java.util.HashSet<>();
		sigs.add( "no such node" );
		sigs.add( v.sig( 3 ) );
		assertEquals( new java.util.HashSet<>( Arrays.asList( 3 ) ), UiShown.indices( v, sigs ) );
	}
}
