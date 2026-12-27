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
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class UiIgnoredTest {

	@BeforeEach
	@AfterEach
	void clear() {
		UiIgnored.clearForTest();
	}

	private List<UiRecord> records() {
		List<UiRecord> r = new ArrayList<>();
		r.add( UiRecordTestSupport.keyed( 0, -1, 0, "Boss bar", "GameScene.boss", 48, 32, 64, 16 ) );
		r.add( UiRecordTestSupport.keyed( 1, -1, 0, "Status pane", "GameScene.status", 0, 0, 86, 44 ) );
		r.add( UiRecordTestSupport.clippedNode( 2, -1, 0, "Tag: loot", 150, 233, 24, 24 ) );
		return r;
	}

	@Test
	void theFileFormatIsOneKeyPerLineAndSurvivesARoundTrip() {
		Set<String> keys = new HashSet<>();
		keys.add( "OVERLAP:A|B" );
		keys.add( "CLIPPED:GameScene.loot" );
		Set<String> back = UiIgnored.parse( UiIgnored.serialize( keys ) );
		assertEquals( keys, back );
	}

	@Test
	void parsingSkipsBlankLinesAndWindowsLineEndings() {
		Set<String> keys = UiIgnored.parse( "OVERLAP:A|B\r\n\r\n  \nCLIPPED:x\n" );
		assertEquals( 2, keys.size() );
		assertTrue( keys.contains( "OVERLAP:A|B" ) );
	}

	@Test
	void ignoredProblemsLeaveTheRealList() {
		List<UiRecord> r = records();
		List<UiProblems.Problem> all = UiProblems.find( r, new UiConceptView( r ), 160, 355 );
		assertEquals( 2, all.size() );
		UiIgnored.add( all.get( 0 ).key( r ) );
		assertEquals( 1, UiIgnored.real( all, r ).size() );
		assertEquals( 1, UiIgnored.ignoredCount( all, r ) );
		assertTrue( UiIgnored.contains( all.get( 0 ).key( r ) ) );
	}

	@Test
	void unignoreAllBringsThemBack() {
		List<UiRecord> r = records();
		List<UiProblems.Problem> all = UiProblems.find( r, new UiConceptView( r ), 160, 355 );
		for (UiProblems.Problem p : all) UiIgnored.add( p.key( r ) );
		assertTrue( UiIgnored.real( all, r ).isEmpty() );
		UiIgnored.unignoreAll();
		assertEquals( 2, UiIgnored.real( all, r ).size() );
		assertFalse( UiIgnored.contains( all.get( 0 ).key( r ) ) );
	}
}
