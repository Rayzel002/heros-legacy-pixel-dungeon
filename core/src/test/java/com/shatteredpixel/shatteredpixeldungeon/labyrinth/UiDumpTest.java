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

import com.badlogic.gdx.utils.JsonReader;
import com.badlogic.gdx.utils.JsonValue;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.TimeZone;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

class UiDumpTest {

	@AfterEach
	void clean() {
		UiRemembered.clear();
	}

	//the portrait HUD hand map, with the dictionary keys the live records carry
	static List<UiRecord> handMap() {
		List<UiRecord> r = new ArrayList<>();
		r.add( UiRecordTestSupport.keyed( 0, -1, 0, "Status pane", "GameScene.status", 0, 0, 86, 44 ) );
		r.add( UiRecordTestSupport.withText( 1, 0, 1, "HP numbers", false, "10/10", 32, 5, 20, 6 ) );
		r.add( UiRecordTestSupport.keyed( 2, -1, 0, "Menu pane", "GameScene.menu", 114, 0, 46, 21 ) );
		r.add( UiRecordTestSupport.keyed( 3, -1, 0, "Boss bar", "GameScene.boss", 48, 32, 64, 16 ) );
		r.add( UiRecordTestSupport.keyed( 4, -1, 0, "Game log", "GameScene.log", 0, 302, 160, 25 ) );
		r.add( UiRecordTestSupport.keyed( 5, -1, 0, "Toolbar", "GameScene.toolbar", 0, 329, 160, 26 ) );
		r.add( UiRecordTestSupport.keyed( 6, 5, 1, "Toolbar: quickslot 1", "Toolbar.btnQuick[]", 2, 331, 20, 22 ) );
		r.add( UiRecordTestSupport.hitAreaIn( 7, 6, "area", 2, 331, 12, 10 ) );
		r.add( UiRecordTestSupport.leaf( 8, -1, 0, "mob \"quoted\"", 10, 100, 16, 16, true ) );
		return r;
	}

	static UiDump.Model model() {
		UiDump.Model m = new UiDump.Model();
		m.timeMs = 1766800000000L;
		m.scene = "GameScene";
		m.depth = 3;
		m.gameW = 1440;
		m.gameH = 3200;
		m.density = 3.5f;
		m.defaultZoom = 9;
		m.mainZoom = 9;
		m.uiZoom = 9;
		m.fineZoom = 4;
		m.uiW = 160;
		m.uiH = 356;
		m.insets = new float[]{ 0, 0, 0, 0 };
		m.largeInsetTop = 0;
		m.interfaceSize = 0;
		m.flipTags = false;
		m.flipToolbar = true;
		m.toolbarMode = "SPLIT";
		m.landscapeSetting = false;
		m.portrait = true;
		m.viewMode = "CONCEPTS";
		m.records = handMap();
		m.view = new UiConceptView( m.records );
		m.layers = new ArrayList<>();
		m.layers.add( new UiTreeWalker.Layer( 0, 0, "Status pane", "StatusPane", "ui" ) );
		m.problems = UiProblems.find( m.records, m.view, 160, 356 );
		m.freeRects = new ArrayList<>();
		m.freeRects.add( new float[]{ 112, 38, 48, 195 } );
		m.freeW = 30;
		m.freeH = 14;
		return m;
	}

	private static JsonValue parse( UiDump.Model m ) {
		return new JsonReader().parse( UiDump.toJson( m ) );
	}

	@Test
	void theTopLevelHasTheScreenZoomInsetsSettingsAndOrientation() {
		JsonValue v = parse( model() );
		assertEquals( 2, v.getInt( "version" ) );
		assertEquals( 1440, v.get( "game" ).getInt( "width" ) );
		assertEquals( 3.5f, v.get( "game" ).getFloat( "density" ), 0.001f );
		assertEquals( 9f, v.get( "zoom" ).getFloat( "ui" ), 0.001f );
		assertEquals( 4f, v.get( "zoom" ).getFloat( "fine" ), 0.001f );
		assertEquals( 160, v.get( "ui" ).getInt( "w" ) );
		assertEquals( 4, v.get( "insets" ).size );
		assertEquals( "portrait", v.getString( "orientation" ) );
		assertEquals( "SPLIT", v.getString( "toolbarMode" ) );
		assertTrue( v.getBoolean( "flipToolbar" ) );
		assertFalse( v.getBoolean( "flipTags" ) );
		assertEquals( 0, v.getInt( "interfaceSize" ) );
		assertEquals( 3, v.getInt( "depth" ) );
	}

	@Test
	void everyRecordIsAnElementWithTheV2Fields() {
		JsonValue v = parse( model() );
		JsonValue els = v.get( "elements" );
		assertEquals( handMap().size(), els.size );
		JsonValue toolbar = els.get( 5 );
		for (String f : new String[]{ "i", "layer", "slot", "depth", "parent", "chain", "cls", "name", "kind", "camera", "rect", "ui",
				"screen", "exists", "alive", "active", "visible", "effVisible", "clipped", "concept", "isConcept", "conceptParent",
				"key", "path", "purpose", "src", "anchor", "moves", "auto", "text", "blockLevel", "effActive", "alpha" }) {
			assertTrue( toolbar.has( f ), "missing " + f );
		}
		assertEquals( "Toolbar", toolbar.getString( "name" ) );
		assertEquals( "GameScene.toolbar", toolbar.getString( "key" ) );
		assertTrue( toolbar.getBoolean( "isConcept" ) );
	}

	@Test
	void aDictionaryConceptCarriesItsPurposeSourceAnchorAndMoves() {
		JsonValue toolbar = parse( model() ).get( "elements" ).get( 5 );
		assertTrue( toolbar.getString( "purpose" ).length() > 0 );
		assertEquals( "scenes/GameScene.java", toolbar.get( "src" ).getString( "file" ) );
		assertTrue( toolbar.get( "src" ).getString( "find" ).contains( "toolbar" ) );
		assertEquals( "x = 0, full width", toolbar.get( "anchor" ).getString( "x" ) );
		assertTrue( toolbar.get( "anchor" ).getString( "y" ).startsWith( "y = H" ) );
		boolean size = false;
		for (JsonValue m = toolbar.get( "moves" ).child; m != null; m = m.next) size |= "size".equals( m.asString() );
		assertTrue( size );
	}

	@Test
	void anAnchorKnowsItsNeighbours() {
		JsonValue log = parse( model() ).get( "elements" ).get( 4 );
		assertTrue( log.get( "anchor" ).getString( "neighbours" ).contains( "above Toolbar (gap 2)" ), log.get( "anchor" ).getString( "neighbours" ) );
	}

	@Test
	void anElementWithNoDictionaryEntryHasEmptySourceAndPurpose() {
		JsonValue hp = parse( model() ).get( "elements" ).get( 1 );
		assertEquals( "", hp.get( "src" ).getString( "file" ) );
		assertEquals( "", hp.getString( "purpose" ) );
		assertEquals( "10/10", hp.getString( "text" ) );
		assertFalse( hp.getBoolean( "isConcept" ) );
		assertEquals( 0, hp.getInt( "conceptParent" ) );
	}

	@Test
	void namesWithQuotesAndProblemsAreStillValidJson() {
		JsonValue v = parse( model() );
		assertEquals( "mob \"quoted\"", v.get( "elements" ).get( 8 ).getString( "name" ) );
		assertTrue( v.get( "problems" ).size >= 1 );
		JsonValue p = v.get( "problems" ).get( 0 );
		assertTrue( p.has( "type" ) && p.has( "name" ) && p.has( "reason" ) && p.has( "key" ) );
	}

	@Test
	void freeRectsAndRememberedLayoutsAreSummarised() {
		UiRemembered.add( 160, 356, "boss", true, new ArrayList<float[]>() );
		UiDump.Model m = model();
		m.remembered = UiRemembered.sameSize( 160, 356 );
		JsonValue v = parse( m );
		assertEquals( 30, v.get( "free" ).getInt( "w" ) );
		assertEquals( 1, v.get( "free" ).get( "rects" ).size );
		assertEquals( 112f, v.get( "free" ).get( "rects" ).get( 0 ).getFloat( 0 ), 0.001f );
		assertEquals( 1, v.get( "remembered" ).size );
		assertTrue( v.get( "remembered" ).get( 0 ).getBoolean( "boss" ) );
		assertEquals( 160, v.get( "remembered" ).get( 0 ).getInt( "w" ) );
	}

	@Test
	void layersAreListedWithTheirCounts() {
		JsonValue layer = parse( model() ).get( "layers" ).get( 0 );
		assertEquals( "Status pane", layer.getString( "name" ) );
		assertEquals( "ui", layer.getString( "camera" ) );
	}

	@Test
	void theFileNameCarriesTimeSizeScreenAndFlips() {
		TimeZone utc = TimeZone.getTimeZone( "UTC" );
		assertEquals( "uidump_20251227-000000_s0_160x356_port.json", UiDump.fileName( 1766793600000L, utc, 0, 160, 356, true, false, false ) );
		assertEquals( "uidump_20251227-000000_s2_400x180_land_flipT_flipB.json", UiDump.fileName( 1766793600000L, utc, 2, 400, 180, false, true, true ) );
	}

	@Test
	void onlyTheNewestTwentyDumpsAreKept() {
		List<String> names = new ArrayList<>();
		for (int i = 0; i < 25; i++) names.add( String.format( "uidump_20251227-%06d_s0_160x356_port.json", i ) );
		names.add( "ignored.txt" );
		names.add( "notes.json" );
		List<String> doomed = UiDump.toDelete( names, 20 );
		assertEquals( 5, doomed.size() );
		assertEquals( "uidump_20251227-000000_s0_160x356_port.json", doomed.get( 0 ) );
		assertEquals( "uidump_20251227-000004_s0_160x356_port.json", doomed.get( 4 ) );
		assertTrue( UiDump.toDelete( names.subList( 0, 10 ), 20 ).isEmpty() );
	}

	//the sample the viewer script is tried on: core/build/ui-fixture.json
	@Test
	void writeTheFixtureForTheScripts() throws IOException {
		Path dir = Files.isDirectory( Paths.get( "build" ) ) ? Paths.get( "build" ) : Paths.get( "core/build" );
		Files.createDirectories( dir );
		UiRemembered.add( 160, 356, "sample", false, new ArrayList<float[]>() );
		UiDump.Model m = model();
		m.remembered = UiRemembered.sameSize( 160, 356 );
		Files.write( dir.resolve( "ui-fixture.json" ), UiDump.toJson( m ).getBytes( StandardCharsets.UTF_8 ) );
		assertTrue( Files.size( dir.resolve( "ui-fixture.json" ) ) > 500 );
		assertEquals( Arrays.asList( 9 ), Arrays.asList( handMap().size() ) );
	}

	//3000 records: a dump must not be quadratic in the number of elements
	@Test
	void aBigDumpIsWrittenQuickly() {
		UiDump.Model m = model();
		List<UiRecord> big = new ArrayList<>();
		for (int root = 0; root < 30; root++) {
			int at = big.size();
			big.add( UiRecordTestSupport.keyed( at, -1, 0, "Root " + root, "Test.root" + root, root * 5, root * 11, 40, 30 ) );
			for (int k = 0; k < 99; k++) {
				big.add( UiRecordTestSupport.node( big.size(), at, 1, "part " + k, false, root * 5 + k % 30, root * 11 + k / 4, 6, 6 ) );
			}
		}
		assertEquals( 3000, big.size() );
		m.records = big;
		m.view = new UiConceptView( big );
		m.problems = new ArrayList<>();
		UiDump.toJson( m ); //warm-up: the first run pays for class loading and the JIT
		long start = System.nanoTime();
		String json = UiDump.toJson( m );
		long ms = ( System.nanoTime() - start ) / 1_000_000;
		assertTrue( json.length() > 100000 );
		assertTrue( ms < 1000, "3000 elements took " + ms + " ms" );
	}
}
