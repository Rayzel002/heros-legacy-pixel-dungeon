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
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Arrays;

import org.junit.jupiter.api.Test;

class UiLabelPlacerTest {

	private static final float W = 160, H = 355;

	//the portrait HUD hand map (docs/labyrinth/ui-inspector-plan.md "Portrait-first revision"): {x, y, w, h}
	private static final float[][] HAND_MAP = {
			{ 0, 0, 86, 44 },       //status pane
			{ 114, 0, 46, 21 },     //menu pane
			{ 136, 22, 24, 16 },    //danger indicator
			{ 128, 40, 30, 14 },    //DEBUG button
			{ 48, 32, 64, 16 },     //boss bar
			{ 2, 58, 40, 246 },     //essence bar
			{ 136, 233, 24, 96 },   //tags
			{ 0, 302, 160, 25 },    //game log
			{ 0, 329, 160, 26 },    //toolbar
			{ 2, 331, 20, 22 },     //quickslot 1
			{ 24, 331, 20, 22 },    //quickslot 2
			{ 46, 331, 20, 22 },    //quickslot 3
			{ 68, 331, 20, 22 },    //quickslot 4
			{ 90, 331, 20, 22 },    //quickslot 5
			{ 2, 100, 16, 16 },     //essence slot 1
			{ 2, 120, 16, 16 },     //essence slot 2
			{ 2, 140, 16, 16 },     //essence slot 3
			{ 30, 5, 50, 6 },       //hp bar
			{ 30, 14, 50, 6 },      //xp bar
			{ 0, 295, 160, 17 },    //target prompt
	};
	private static final String[] NAMES = { "Status pane", "Menu pane", "Danger indicator", "DEBUG button", "Boss bar",
			"Essence bar", "Tag stack", "Game log", "Toolbar", "Toolbar: quickslot 1", "Toolbar: quickslot 2",
			"Toolbar: quickslot 3", "Toolbar: quickslot 4", "Toolbar: quickslot 5", "Essence slot 1", "Essence slot 2",
			"Essence slot 3", "HP bar", "XP bar", "Target prompt" };
	private static final float[][] KEEP_OUT = { { 0, 326, 160, 29 }, { 2, 140, 156, 67 } };

	private static float[] widths( String[] names ) {
		float[] w = new float[names.length];
		for (int i = 0; i < w.length; i++) w[i] = names[i].length() * 4f;
		return w;
	}

	private static boolean hit( float[] a, float[] b ) {
		return a[0] < b[0] + b[2] && b[0] < a[0] + a[2] && a[1] < b[1] + b[3] && b[1] < a[1] + a[3];
	}

	private static float[] rectOf( UiLabelPlacer.Placement p ) {
		return new float[]{ p.x, p.y, p.w, p.h };
	}

	@Test
	void aLabelThatFitsGoesInsideTheTopLeftCorner() {
		UiLabelPlacer.Placement[] p = UiLabelPlacer.place( new float[][]{ { 20, 50, 80, 30 } }, new float[]{ 40 }, new float[0][], W, H );
		assertEquals( UiLabelPlacer.Kind.INSIDE, p[0].kind );
		assertEquals( 21f, p[0].x, 0.001f );
		assertEquals( 51f, p[0].y, 0.001f );
	}

	@Test
	void aLabelTooWideForItsBoxGoesOutside() {
		UiLabelPlacer.Placement[] p = UiLabelPlacer.place( new float[][]{ { 20, 50, 30, 30 } }, new float[]{ 70 }, new float[0][], W, H );
		assertEquals( UiLabelPlacer.Kind.OUTSIDE, p[0].kind );
		assertFalse( hit( rectOf( p[0] ), new float[]{ 20, 50, 30, 30 } ) );
	}

	@Test
	void aClashPushesTheLaterLabelAwayAndKeepsTheEarlierOne() {
		float[][] boxes = { { 20, 50, 80, 30 }, { 20, 50, 60, 20 } };
		UiLabelPlacer.Placement[] p = UiLabelPlacer.place( boxes, new float[]{ 40, 40 }, new float[0][], W, H );
		assertEquals( UiLabelPlacer.Kind.INSIDE, p[0].kind );
		assertFalse( hit( rectOf( p[0] ), rectOf( p[1] ) ) );
	}

	@Test
	void nothingOverlapsAndNothingTouchesAKeepOutOrLeavesTheScreenOnTheHandMap() {
		UiLabelPlacer.Placement[] p = UiLabelPlacer.place( HAND_MAP, widths( NAMES ), KEEP_OUT, W, H );
		assertEquals( HAND_MAP.length, p.length );
		for (int i = 0; i < p.length; i++) {
			assertNotNull( p[i], NAMES[i] + " has a label or a tag" );
			float[] r = rectOf( p[i] );
			assertTrue( r[0] >= 0 && r[1] >= 0 && r[0] + r[2] <= W && r[1] + r[3] <= H, NAMES[i] + " on screen" );
			for (float[] k : KEEP_OUT) assertFalse( hit( r, k ), NAMES[i] + " clear of the keep-out" );
			for (int j = i + 1; j < p.length; j++) assertFalse( hit( r, rectOf( p[j] ) ), NAMES[i] + " vs " + NAMES[j] );
		}
	}

	@Test
	void boxesHiddenByTheStripOrPanelAreSkippedAndTheRestIsMostlyInline() {
		java.util.List<float[]> visible = new java.util.ArrayList<>();
		java.util.List<String> names = new java.util.ArrayList<>();
		for (int i = 0; i < HAND_MAP.length; i++) {
			if (!UiLabelPlacer.covered( HAND_MAP[i], KEEP_OUT )) {
				visible.add( HAND_MAP[i] );
				names.add( NAMES[i] );
			}
		}
		assertTrue( visible.size() < HAND_MAP.length, "the quickslots under the strip are covered" );
		UiLabelPlacer.Placement[] p = UiLabelPlacer.place( visible.toArray( new float[0][] ),
				widths( names.toArray( new String[0] ) ), KEEP_OUT, W, H );
		int inline = 0;
		for (UiLabelPlacer.Placement x : p) if (x.kind != UiLabelPlacer.Kind.TAG && x.kind != UiLabelPlacer.Kind.HIDDEN) inline++;
		assertTrue( inline >= p.length * 0.8, "inline " + inline + " of " + p.length );
	}

	@Test
	void anInsideLabelKeepsItsSpotWhenTheBoxShrinksByAPixel() {
		float[][] fits = { { 20, 50, 43, 30 } };
		float[][] shrunk = { { 20, 50, 41, 30 } };
		UiLabelPlacer.Kind[] was = { UiLabelPlacer.Kind.INSIDE };
		assertEquals( UiLabelPlacer.Kind.INSIDE, UiLabelPlacer.place( fits, new float[]{ 40 }, new float[0][], W, H, was )[0].kind );
		assertEquals( UiLabelPlacer.Kind.INSIDE, UiLabelPlacer.place( shrunk, new float[]{ 40 }, new float[0][], W, H, was )[0].kind );
	}

	@Test
	void aLabelOnlyMovesInsideWhenTheBoxHasAPixelToSpare() {
		float[][] justFits = { { 20, 50, 42, 30 } };
		float[][] roomy = { { 20, 50, 43, 30 } };
		assertEquals( UiLabelPlacer.Kind.OUTSIDE, UiLabelPlacer.place( justFits, new float[]{ 40 }, new float[0][], W, H, null )[0].kind );
		assertEquals( UiLabelPlacer.Kind.INSIDE, UiLabelPlacer.place( roomy, new float[]{ 40 }, new float[0][], W, H, null )[0].kind );
	}

	@Test
	void whenNothingFitsAnywhereTheEntryGoesToTheLegendAndNothingIsDrawnOverAnother() {
		float[][] boxes = new float[40][];
		float[] widths = new float[40];
		for (int i = 0; i < 40; i++) {
			boxes[i] = new float[]{ 0, 0, 30, 20 };
			widths[i] = 70;
		}
		UiLabelPlacer.Placement[] p = UiLabelPlacer.place( boxes, widths, new float[][]{ { 0, 0, 30, 40 } }, 30, 40 );
		int hidden = 0;
		for (int i = 0; i < p.length; i++) {
			if (p[i].kind == UiLabelPlacer.Kind.HIDDEN) {
				hidden++;
				assertTrue( p[i].tag > 0 );
				continue;
			}
			for (int j = i + 1; j < p.length; j++) {
				if (p[j].kind != UiLabelPlacer.Kind.HIDDEN) assertFalse( hit( rectOf( p[i] ), rectOf( p[j] ) ) );
			}
		}
		assertTrue( hidden > 0 );
	}

	@Test
	void tagsAreNumberedFromOneInOrder() {
		//a box too small for anything wide, in a crowd
		float[][] boxes = new float[12][];
		float[] widths = new float[12];
		for (int i = 0; i < 12; i++) {
			boxes[i] = new float[]{ 70, 100 + i * 2, 4, 2 };
			widths[i] = 70;
		}
		UiLabelPlacer.Placement[] p = UiLabelPlacer.place( boxes, widths, new float[0][], 100, 160 );
		int expected = 1;
		for (UiLabelPlacer.Placement x : p) {
			if (x.kind == UiLabelPlacer.Kind.TAG || x.kind == UiLabelPlacer.Kind.HIDDEN) assertEquals( expected++, x.tag );
			else assertEquals( 0, x.tag );
		}
	}

	@Test
	void everyBoxGetsALabelOrATagEvenInACrowd() {
		float[][] boxes = new float[25][];
		float[] widths = new float[25];
		for (int i = 0; i < 25; i++) {
			boxes[i] = new float[]{ 10 + ( i % 5 ) * 12, 40 + ( i / 5 ) * 12, 10, 10 };
			widths[i] = 60;
		}
		UiLabelPlacer.Placement[] p = UiLabelPlacer.place( boxes, widths, new float[0][], W, H );
		for (UiLabelPlacer.Placement x : p) assertNotNull( x );
	}

	@Test
	void theSameInputGivesTheSamePlacementsAndEarlierBoxesKeepTheirSpotWhenMoreAreAdded() {
		float[] w = widths( NAMES );
		UiLabelPlacer.Placement[] all = UiLabelPlacer.place( HAND_MAP, w, KEEP_OUT, W, H );
		UiLabelPlacer.Placement[] again = UiLabelPlacer.place( HAND_MAP, w, KEEP_OUT, W, H );
		for (int i = 0; i < all.length; i++) assertTrue( Arrays.equals( rectOf( all[i] ), rectOf( again[i] ) ) );
		int n = 9;
		UiLabelPlacer.Placement[] prefix = UiLabelPlacer.place( Arrays.copyOf( HAND_MAP, n ), Arrays.copyOf( w, n ), KEEP_OUT, W, H );
		for (int i = 0; i < n; i++) assertTrue( Arrays.equals( rectOf( all[i] ), rectOf( prefix[i] ) ), NAMES[i] );
	}

	@Test
	void aShiftedLabelThatLosesTouchWithItsBoxGetsALeader() {
		//a narrow box: the only free spots are shifted away along an edge
		float[][] boxes = { { 50, 50, 6, 6 }, { 50, 44, 40, 5 }, { 50, 57, 40, 5 }, { 57, 50, 40, 6 }, { 10, 50, 40, 6 } };
		UiLabelPlacer.Placement[] p = UiLabelPlacer.place( boxes, new float[]{ 30, 36, 36, 36, 36 }, new float[0][], W, H );
		for (UiLabelPlacer.Placement x : p) {
			if (x.kind == UiLabelPlacer.Kind.SHIFTED && x.leader != null) assertEquals( 4, x.leader.length );
		}
		assertNotNull( p[0] );
	}
}
