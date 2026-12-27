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
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class UiTogglesTest {

	@Test
	void theDefaultsAreTheOnesRayAskedFor() {
		assertEquals( UiInspectRules.Edge.BOTTOM, UiToggles.edge );
		assertTrue( UiToggles.collapsed, "starts as the small UI tab" );
		assertTrue( UiToggles.pick );
		assertEquals( UiToggles.ViewMode.CONCEPTS, UiToggles.viewMode );
		assertEquals( UiToggles.Tab.INFO, UiToggles.tab );
		assertEquals( "", UiToggles.query );
		assertTrue( UiToggles.treeFolded.isEmpty() );
		assertEquals( 0, UiToggles.treePage );
		assertEquals( "", UiToggles.jumpedQuery );
		assertEquals( UiInspectRules.Mode.UI, UiToggles.mode );
		assertEquals( -1, UiToggles.layer );
		assertEquals( "", UiToggles.selSig );
		assertEquals( "", UiToggles.anchorSig );
	}

	@Test
	void theExtrasAreOffByDefaultAndFlashIsOff() {
		assertFalse( UiToggles.more );
		assertFalse( UiToggles.showHidden );
		assertFalse( UiToggles.particles );
		assertFalse( UiToggles.freeze );
		assertFalse( UiToggles.hit );
		assertFalse( UiToggles.measure );
		assertFalse( UiToggles.flash, "change flash is off until asked for" );
	}

	@Test
	void aToggleButtonFlipsItsSettingAndReportsHandled() {
		boolean before = UiToggles.flash;
		assertTrue( UiToggles.toggle( UiInspectRules.FLASH ) );
		assertNotEquals( before, UiToggles.flash );
		assertTrue( UiToggles.toggle( UiInspectRules.FLASH ) );
		assertEquals( before, UiToggles.flash );
	}

	@Test
	void buttonsThatActOnTheRecordsAreNotHandledHere() {
		assertFalse( UiToggles.toggle( UiInspectRules.UP ) );
		assertFalse( UiToggles.toggle( UiInspectRules.COPY ) );
		assertFalse( UiToggles.toggle( UiInspectRules.CLOSE ) );
		assertFalse( UiToggles.toggle( "nonsense" ) );
	}

	@Test
	void theKeyChangesWhenASettingChanges() {
		String before = UiToggles.key();
		UiToggles.toggle( UiInspectRules.HIT );
		assertNotEquals( before, UiToggles.key() );
		UiToggles.toggle( UiInspectRules.HIT );
		assertEquals( before, UiToggles.key() );
	}

	@Test
	void thePanelTabsCycleInfoTreeProblemsLegendOff() {
		UiToggles.Tab t = UiToggles.Tab.INFO;
		t = t.next( false );
		assertEquals( UiToggles.Tab.TREE, t );
		t = t.next( false );
		assertEquals( UiToggles.Tab.PROBLEMS, t );
		t = t.next( false );
		assertEquals( UiToggles.Tab.LEGEND, t );
		t = t.next( false );
		assertEquals( UiToggles.Tab.OFF, t );
		assertEquals( UiToggles.Tab.INFO, t.next( false ) );
	}

	@Test
	void theFreeTabIsOnlyInTheCycleWhileFreeSpaceIsOn() {
		assertEquals( UiToggles.Tab.FREE, UiToggles.Tab.PROBLEMS.next( true ) );
		assertEquals( UiToggles.Tab.LEGEND, UiToggles.Tab.PROBLEMS.next( false ) );
	}

	@Test
	void freeSpaceStartsOffWithTheFirstPreset() {
		assertFalse( UiToggles.free );
		assertFalse( UiToggles.allRem );
		assertEquals( 0, UiToggles.preset );
	}

	@Test
	void theFreeButtonShowsAndHidesTheFreeTab() {
		boolean before = UiToggles.free;
		UiToggles.Tab tabBefore = UiToggles.tab;
		assertTrue( UiToggles.toggle( UiInspectRules.FREE ) );
		assertTrue( UiToggles.free );
		assertEquals( UiToggles.Tab.FREE, UiToggles.tab );
		assertTrue( UiToggles.toggle( UiInspectRules.FREE ) );
		assertEquals( before, UiToggles.free );
		assertEquals( UiToggles.Tab.INFO, UiToggles.tab );
		UiToggles.tab = tabBefore;
	}

	@Test
	void thePresetButtonCyclesThroughTheFourSizes() {
		int start = UiToggles.preset;
		for (int i = 0; i < 4; i++) UiToggles.toggle( UiInspectRules.PRESET );
		assertEquals( start, UiToggles.preset );
	}

	@Test
	void theProblemsBadgeOpensTheProblemsTab() {
		boolean collapsed = UiToggles.collapsed;
		UiToggles.Tab tab = UiToggles.tab;
		assertTrue( UiToggles.toggle( UiInspectRules.PROBLEMS ) );
		assertEquals( UiToggles.Tab.PROBLEMS, UiToggles.tab );
		assertFalse( UiToggles.collapsed );
		UiToggles.collapsed = collapsed;
		UiToggles.tab = tab;
	}
}
