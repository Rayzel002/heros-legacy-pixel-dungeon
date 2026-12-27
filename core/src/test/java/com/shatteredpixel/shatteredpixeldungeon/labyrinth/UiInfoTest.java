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
import java.util.List;

import org.junit.jupiter.api.Test;

class UiInfoTest {

	private static final float[] NO_INSETS = { 0, 0, 0, 0 };

	//0 Toolbar (key GameScene.toolbar) 0,329 160x26; 1 slot 38,329 20x26; 2 slot 59,329 20x26 (both "quickslot")
	private List<UiRecord> records() {
		List<UiRecord> r = new ArrayList<>();
		r.add( UiRecordTestSupport.nodeWithKey( 0, -1, 0, "Toolbar", "GameScene.toolbar", 0, 329, 160, 26 ) );
		r.add( UiRecordTestSupport.nodeWithKey( 1, 0, 1, "Toolbar: quickslot 1", "Toolbar.btnQuick[]", 38, 329, 20, 26 ) );
		r.add( UiRecordTestSupport.nodeWithKey( 2, 0, 1, "Toolbar: quickslot 2", "Toolbar.btnQuick[]", 59, 329, 20, 26 ) );
		return r;
	}

	private String[] lines( int sel ) {
		List<UiRecord> r = records();
		return UiInfo.infoLines( r, sel, new UiConceptView( r ), 160, 355, NO_INSETS, 38 );
	}

	@Test
	void theInfoTabHasTheNineLinesOfThePlan() {
		String[] l = lines( 2 );
		assertEquals( 9, l.length );
		assertTrue( l[0].startsWith( "Toolbar: quickslot 2" ) );
		assertTrue( l[1].length() > 0 );
		assertTrue( l[3].contains( "ui" ), l[3] );
		assertEquals( "x 59 y 329 w 20 h 26  (W160 H355)", l[4] );
	}

	@Test
	void theAnchorLineIsLabelledInferred() {
		String line = lines( 2 )[5];
		assertTrue( line.startsWith( "inferred" ), line );
		assertTrue( line.contains( "x = " ), line );
	}

	@Test
	void theNeighbourLineNamesTheTouchingSibling() {
		assertTrue( lines( 2 )[6].contains( "right of Toolbar: quickslot 1" ), lines( 2 )[6] );
	}

	@Test
	void anAncestorAndItsDescendantsAreNotNeighbours() {
		assertEquals( "next to: nothing", lines( 0 )[6] );
	}

	@Test
	void theMovesLineListsWhatTheEntryDependsOn() {
		String line = lines( 2 )[7];
		assertTrue( line.startsWith( "moves:" ), line );
		assertTrue( line.contains( "size" ), line );
	}

	@Test
	void theSourceLineHasTheFileAndTheFindText() {
		String line = lines( 0 )[8];
		assertTrue( line.startsWith( "src ui/" ) || line.startsWith( "src scenes/" ), line );
	}

	@Test
	void anUnknownRecordFallsBackToAGrepHint() {
		List<UiRecord> r = new ArrayList<>();
		r.add( UiRecordTestSupport.node( 0, -1, 0, "mystery", false, 0, 0, 5, 5 ) );
		String[] l = UiInfo.infoLines( r, 0, new UiConceptView( r ), 160, 355, NO_INSETS, 38 );
		assertEquals( "grep: class Cls", l[8] );
		assertEquals( "moves: unknown", l[7] );
	}

	@Test
	void linesAreCutToTheWidth() {
		List<UiRecord> r = records();
		for (String line : UiInfo.infoLines( r, 1, new UiConceptView( r ), 160, 355, NO_INSETS, 20 )) assertTrue( line.length() <= 20, line );
	}

	@Test
	void theCopyTextIsTheHeaderPlusTheFullLinesUncut() {
		List<UiRecord> r = records();
		String text = UiInfo.copyText( "HDR", UiInfo.infoLines( r, 1, new UiConceptView( r ), 160, 355, NO_INSETS, 1000 ) );
		assertTrue( text.startsWith( "HDR\n" ) );
		assertEquals( 10, text.split( "\n" ).length );
		assertTrue( text.contains( "Toolbar: quickslot 1" ) );
	}

	@Test
	void theHeaderHasSizeZoomOrientationAndTheInterfaceSettings() {
		String h = UiInfo.header( 160, 355, 9f, true, 0, false, true, "GROUP" );
		assertEquals( "W160 H355 zoom 9 portrait interfaceSize 0 flipTags false flipToolbar true toolbarMode GROUP", h );
		assertTrue( UiInfo.header( 400, 180, 6f, false, 1, true, false, "SPLIT" ).contains( "landscape" ) );
	}

	@Test
	void theLegendListsTheTagsAndSaysWhenThereAreMore() {
		List<String> entries = new ArrayList<>();
		for (int i = 1; i <= 12; i++) entries.add( i + " Name" + i );
		String[] legend = UiInfo.legendLines( entries, 9, 38 );
		assertEquals( 9, legend.length );
		assertEquals( "1 Name1", legend[0] );
		assertTrue( legend[8].startsWith( "+" ), legend[8] );
		assertEquals( 9, UiInfo.legendLines( new ArrayList<String>(), 9, 38 ).length );
	}
}
