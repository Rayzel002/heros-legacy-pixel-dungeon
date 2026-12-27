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

class UiFreeSpaceTest {

	private static List<float[]> obstacles( float[]... rects ) {
		List<float[]> out = new ArrayList<>();
		for (float[] r : rects) out.add( r );
		return out;
	}

	private static boolean contains( float[] free, float x, float y, float w, float h ) {
		return free[0] <= x && free[1] <= y && free[0] + free[2] >= x + w && free[1] + free[3] >= y + h;
	}

	@Test
	void anEmptyScreenIsOneBigFreeRect() {
		List<float[]> free = UiFreeSpace.find( 100, 60, new ArrayList<float[]>(), 10, 10 );
		assertEquals( 1, free.size() );
		assertEquals( 100f, free.get( 0 )[2], 0.001f );
		assertEquals( 60f, free.get( 0 )[3], 0.001f );
	}

	@Test
	void anObstacleInTheMiddleLeavesFourMaximalRects() {
		List<float[]> free = UiFreeSpace.find( 100, 100, obstacles( new float[]{ 40, 40, 20, 20 } ), 10, 10 );
		assertEquals( 4, free.size() );
		//a full-width strip above and below, a full-height strip left and right
		boolean top = false, bottom = false, left = false, right = false;
		for (float[] f : free) {
			top |= f[0] == 0 && f[1] == 0 && f[2] == 100 && f[3] == 40;
			bottom |= f[0] == 0 && f[1] == 60 && f[2] == 100 && f[3] == 40;
			left |= f[0] == 0 && f[1] == 0 && f[2] == 40 && f[3] == 100;
			right |= f[0] == 60 && f[1] == 0 && f[2] == 40 && f[3] == 100;
		}
		assertTrue( top && bottom && left && right );
	}

	@Test
	void rectsSmallerThanTheWantedSizeAreLeftOut() {
		List<float[]> free = UiFreeSpace.find( 100, 100, obstacles( new float[]{ 40, 40, 20, 20 } ), 50, 10 );
		//the left and right strips are only 40 wide
		assertEquals( 2, free.size() );
		for (float[] f : free) assertTrue( f[2] >= 50 && f[3] >= 10 );
	}

	@Test
	void theBiggestFreeRectComesFirst() {
		List<float[]> free = UiFreeSpace.find( 100, 100, obstacles( new float[]{ 0, 0, 30, 100 } ), 10, 10 );
		assertEquals( 70f, free.get( 0 )[2], 0.001f );
		for (int i = 1; i < free.size(); i++) assertTrue( free.get( i - 1 )[2] * free.get( i - 1 )[3] >= free.get( i )[2] * free.get( i )[3] );
	}

	@Test
	void aSpotFreeInOneLayoutButBlockedInAnotherIsNotFreeInBoth() {
		List<float[]> one = obstacles( new float[]{ 0, 0, 50, 100 } );
		List<float[]> two = obstacles( new float[]{ 50, 0, 50, 100 } );
		List<float[]> both = new ArrayList<>( one );
		both.addAll( two );
		assertEquals( 1, UiFreeSpace.find( 100, 100, one, 20, 20 ).size() );
		assertTrue( UiFreeSpace.find( 100, 100, both, 20, 20 ).isEmpty() );
	}

	@Test
	void rectsWhoseEdgesAreWithinTwoPixelsOfABiggerOneAreMerged() {
		//a one pixel notch in a corner splits the area into two near-identical maximal rects
		List<float[]> free = UiFreeSpace.find( 100, 100, obstacles( new float[]{ 99, 0, 1, 1 } ), 10, 10 );
		assertEquals( 1, free.size() );
	}

	@Test
	void onThePortraitHandMapThereIsRoomForTheDebugButtonWhereItIsNow() {
		List<float[]> obstacles = obstacles(
				new float[]{ 0, 0, 86, 44 }, new float[]{ 114, 0, 46, 21 }, new float[]{ 136, 22, 24, 16 },
				new float[]{ 48, 32, 64, 16 }, new float[]{ 2, 58, 40, 246 }, new float[]{ 136, 233, 24, 96 },
				new float[]{ 0, 302, 160, 25 }, new float[]{ 0, 329, 160, 26 } );
		List<float[]> free = UiFreeSpace.find( 160, 355, obstacles, 30, 14 );
		boolean found = false;
		for (float[] f : free) found |= contains( f, 128, 40, 30, 14 ) || contains( f, 128, 54, 30, 14 );
		assertTrue( found, "P1 (x 128, just under the danger indicator) is free" );
	}

	@Test
	void presetsAreTheFourSizesFromThePlan() {
		assertEquals( 4, UiFreeSpace.PRESETS.length );
		assertEquals( 30, UiFreeSpace.PRESETS[0][0] );
		assertEquals( 14, UiFreeSpace.PRESETS[0][1] );
		assertEquals( 40, UiFreeSpace.PRESETS[3][0] );
		assertEquals( 20, UiFreeSpace.PRESETS[3][1] );
	}

	@Test
	void obstaclesAreVisibleUiLeavesAndHitAreasThatEatTaps() {
		List<UiRecord> r = new ArrayList<>();
		r.add( UiRecordTestSupport.node( 0, -1, 0, "Status", true, 0, 0, 80, 40 ) );
		r.add( UiRecordTestSupport.leaf( 1, 0, 1, "hp", 30, 5, 40, 6, false ) );
		r.add( UiRecordTestSupport.leaf( 2, -1, 0, "map thing", 0, 100, 160, 100, true ) );
		r.add( UiRecordTestSupport.hitArea( 3, "blocker", 0, 300, 20, 10, 0, true, false ) );
		r.add( UiRecordTestSupport.hitArea( 4, "passes", 0, 320, 20, 10, 2, true, false ) );
		r.add( UiRecordTestSupport.hitArea( 5, "whole screen", 0, 0, 160, 355, 0, true, false ) );
		r.add( UiRecordTestSupport.keyed( 6, -1, 0, "DEBUG button", "tag:debug.button", 128, 40, 30, 14 ) );
		List<float[]> o = UiFreeSpace.obstacles( r, 160, 355 );
		//the leaf hp, the blocker; not the container, the world leaf, the pass-through, the screen-sized area or the DEBUG button
		assertEquals( 2, o.size() );
	}

	@Test
	void conceptsThatAreOnlySometimesThereAreListedAsNotSeen() {
		List<UiRecord> r = new ArrayList<>();
		r.add( UiRecordTestSupport.keyed( 0, -1, 0, "Status pane", "GameScene.status", 0, 0, 80, 40 ) );
		String without = UiFreeSpace.notSeen( r );
		assertTrue( without.contains( "Boss bar" ), without );
		assertTrue( without.contains( "Target prompt" ), without );
		r.add( UiRecordTestSupport.keyed( 1, -1, 0, "Boss bar", "GameScene.boss", 48, 32, 64, 16 ) );
		assertTrue( !UiFreeSpace.notSeen( r ).contains( "Boss bar" ) );
	}

	@Test
	void aListLineHasTheNumberTheSizeAndTheAnchors() {
		String line = UiFreeSpace.line( 2, new float[]{ 128, 40, 32, 193 }, 160, 355, new float[]{ 0, 0, 0, 0 } );
		assertTrue( line.startsWith( "2 32x193" ), line );
		assertTrue( line.contains( "x = W - w" ), line );
		assertTrue( line.contains( "y = 40" ), line );
	}

	@Test
	void fadedOutElementsAreNotObstacles() {
		List<UiRecord> r = new ArrayList<>();
		r.add( UiRecordTestSupport.faded( 0, -1, 0, "ghost", 10, 10, 30, 30, 0.05f ) );
		r.add( UiRecordTestSupport.faded( 1, -1, 0, "solid", 60, 10, 30, 30, 1f ) );
		r.add( UiRecordTestSupport.faded( 2, -1, 0, "dim", 100, 10, 30, 30, 0.3f ) );
		assertEquals( 2, UiFreeSpace.obstacles( r, 160, 355 ).size() );
	}

	@Test
	void theInspectorsOwnStripAndPanelTakeUpRoomToo() {
		boolean was = UiToggles.free;
		UiToggles.free = true;
		try {
			UiPanels.Data d = new UiPanels.Data();
			d.uiW = 100;
			d.uiH = 100;
			d.view = new UiConceptView( d.records );
			d.chrome = new float[][]{ { 0, 0, 100, 50 } };
			UiPanels.analyse( d, true );
			assertTrue( d.freeRects.size() > 0 );
			for (float[] f : d.freeRects) assertTrue( f[1] >= 50, "free rect starts below the chrome: y " + f[1] );
			assertTrue( d.obstacles.isEmpty(), "Rem keeps the game's obstacles, not the inspector's" );
		} finally {
			UiToggles.free = was;
		}
	}
}
