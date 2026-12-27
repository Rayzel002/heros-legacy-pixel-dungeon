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

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;

//UI inspector: free space. Where on the screen could a new element of a wanted size go? The screen is cut into a 1 px
//grid, the obstacles are marked, and every maximal empty rectangle is found with the histogram method (per row, a stack of
//bar heights; a rectangle counts when it can not grow sideways, upwards or down). Near-duplicates (all four edges within
//2 px of a bigger one) are merged and the rest ranked by area. Pure.
final class UiFreeSpace {

	private UiFreeSpace() {}

	//the sizes worth asking for: a small button, a square tag, a small icon, a wide bar
	static final int[][] PRESETS = { { 30, 14 }, { 24, 24 }, { 16, 16 }, { 40, 20 } };
	private static final float MERGE_DISTANCE = 2f;
	private static final int MAX_RESULTS = 12;
	private static final float SCREEN_SIZED = 0.7f;
	//an element this transparent is not really there (a faded-out icon)
	private static final float MIN_ALPHA = 0.05f;

	//obstacles = {x, y, w, h} in ui px. Returns {x, y, w, h} of each free rect at least minW x minH, biggest first.
	static List<float[]> find( float uiW, float uiH, List<float[]> obstacles, int minW, int minH ) {
		int w = (int)Math.ceil( uiW ), h = (int)Math.ceil( uiH );
		boolean[][] blocked = new boolean[h][w];
		for (float[] o : obstacles) {
			int x0 = Math.max( 0, (int)Math.floor( o[0] ) ), x1 = Math.min( w, (int)Math.ceil( o[0] + o[2] ) );
			int y0 = Math.max( 0, (int)Math.floor( o[1] ) ), y1 = Math.min( h, (int)Math.ceil( o[1] + o[3] ) );
			for (int y = y0; y < y1; y++) {
				for (int x = x0; x < x1; x++) blocked[y][x] = true;
			}
		}
		List<float[]> found = new ArrayList<>();
		int[] heights = new int[w + 1];
		int[] stack = new int[w + 2];
		for (int y = 0; y < h; y++) {
			for (int x = 0; x < w; x++) heights[x] = blocked[y][x] ? 0 : heights[x] + 1;
			heights[w] = 0;
			int top = 0;
			for (int x = 0; x <= w; x++) {
				//an equal bar is dropped without a rectangle: the bar at x carries on its span
				while (top > 0 && heights[x] <= heights[stack[top - 1]]) {
					int height = heights[stack[--top]];
					int left = top == 0 ? 0 : stack[top - 1] + 1;
					if (height > heights[x] && height >= minH && x - left >= minW && !canGrowDown( blocked, y, left, x, h )) {
						found.add( new float[]{ left, y - height + 1, x - left, height } );
					}
				}
				stack[top++] = x;
			}
		}
		return rank( found );
	}

	private static boolean canGrowDown( boolean[][] blocked, int y, int from, int to, int h ) {
		if (y + 1 >= h) return false;
		for (int x = from; x < to; x++) {
			if (blocked[y + 1][x]) return false;
		}
		return true;
	}

	private static List<float[]> rank( List<float[]> found ) {
		Collections.sort( found, new Comparator<float[]>() {
			@Override
			public int compare( float[] a, float[] b ) {
				return Float.compare( b[2] * b[3], a[2] * a[3] );
			}
		} );
		List<float[]> kept = new ArrayList<>();
		for (float[] f : found) {
			boolean dup = false;
			for (float[] k : kept) dup |= near( f, k );
			if (!dup) kept.add( f );
			if (kept.size() >= MAX_RESULTS) break;
		}
		return kept;
	}

	private static boolean near( float[] a, float[] b ) {
		return Math.abs( a[0] - b[0] ) <= MERGE_DISTANCE && Math.abs( a[1] - b[1] ) <= MERGE_DISTANCE
				&& Math.abs( a[0] + a[2] - b[0] - b[2] ) <= MERGE_DISTANCE && Math.abs( a[1] + a[3] - b[1] - b[3] ) <= MERGE_DISTANCE;
	}

	//What takes up room on the ui camera: visible leaves (things with no child records) and pointer areas that eat taps, but
	//not world sprites, groups, the debug button, or an area as big as the screen.
	static List<float[]> obstacles( List<UiRecord> records, float uiW, float uiH ) {
		boolean[] hasChild = new boolean[records.size()];
		for (UiRecord r : records) {
			if (r.parentIndex >= 0) hasChild[r.parentIndex] = true;
		}
		List<float[]> out = new ArrayList<>();
		for (int i = 0; i < records.size(); i++) {
			UiRecord r = records.get( i );
			if (r.world || !r.onScreen() || "tag:debug.button".equals( r.key )) continue;
			boolean takesRoom;
			if (r.kind == UiRecord.Kind.HIT) takesRoom = UiHits.eats( r ) && r.ui[2] * r.ui[3] < SCREEN_SIZED * uiW * uiH;
			else takesRoom = r.exists && r.effVisible && r.alpha > MIN_ALPHA && r.kind != UiRecord.Kind.GROUP && !hasChild[i];
			if (takesRoom) out.add( r.ui.clone() );
		}
		return out;
	}

	private static final String[] SOMETIMES = { "GameScene." };

	//Concepts that exist only sometimes (a boss bar, a prompt, the tags) and are not on screen now: free space measured now
	//may be taken when they appear. "Boss bar, Target prompt".
	static String notSeen( List<UiRecord> records ) {
		java.util.Set<String> present = new java.util.HashSet<>();
		for (UiRecord r : records) {
			if (r.effVisible && r.onScreen()) present.add( r.key );
		}
		StringBuilder out = new StringBuilder();
		for (UiConcepts.Entry e : UiConcepts.entries() ) {
			if (( e.moves & ( UiConcepts.BOSS | UiConcepts.TRANSIENT ) ) == 0 || !e.key.startsWith( SOMETIMES[0] ) || present.contains( e.key )) continue;
			if (out.length() > 0) out.append( ", " );
			out.append( e.name );
		}
		return out.toString();
	}

	//"2 32x193 x = W - w  y = 40": the number, the size and where it sits.
	static String line( int number, float[] r, float uiW, float uiH, float[] insets ) {
		return number + " " + Math.round( r[2] ) + "x" + Math.round( r[3] ) + " "
				+ UiAnchors.brief( UiAnchors.xAnchor( r[0], r[2], uiW, insets[0], insets[2] ) ) + "  "
				+ UiAnchors.brief( UiAnchors.yAnchor( r[1], r[3], uiH, insets[1], insets[3] ) );
	}
}
