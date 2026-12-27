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
import java.util.List;

//UI inspector: the Problems list. Layout trouble found from the records alone, on the ui camera only (world sprites move
//and overlap by design): top-level concepts that overlap (a window over the HUD is an intended stack, and invisible
//blockers and the inset bar are not drawn things), elements clipped by their camera or wholly outside it, visible elements with no
//width or height, tap targets under 16x14 ui px (about 24x24 dp: the usual comfortable minimum), and text sticking out of
//its concept. One short reason per problem. Pure.
final class UiProblems {

	private UiProblems() {}

	enum Type { OVERLAP, CLIPPED, OFFSCREEN, ZERO_SIZE, SMALL_TARGET, TEXT_OVERFLOW }

	static final float MIN_TARGET_W = 16f;
	static final float MIN_TARGET_H = 14f;
	private static final float MIN_OVERLAP = 2f;
	private static final float TEXT_SLACK = 1f;
	private static final int MAX_PROBLEMS = 300;

	static final class Problem {
		final Type type;
		//the record the problem is about, and for an overlap the other one (else -1)
		final int index, other;
		final String reason;

		Problem( Type type, int index, String reason ) {
			this( type, index, -1, reason );
		}

		Problem( Type type, int index, int other, String reason ) {
			this.type = type;
			this.index = index;
			this.other = other;
			this.reason = reason;
		}

		//What "this problem" means without coordinates, so it can be ignored for good: the rule and the concepts' dictionary
		//keys (or names when they have none). An overlap names both concepts, in a fixed order.
		String key( List<UiRecord> records ) {
			String a = idOf( records.get( index ) );
			if (other < 0) return type + ":" + a;
			String b = idOf( records.get( other ) );
			return type + ":" + ( a.compareTo( b ) <= 0 ? a + "|" + b : b + "|" + a );
		}

		//"Name: reason", one line
		String label( List<UiRecord> records ) {
			return records.get( index ).name + ": " + reason;
		}
	}

	static List<Problem> find( List<UiRecord> records, UiConceptView view, float uiW, float uiH ) {
		List<Problem> out = new ArrayList<>();
		for (int i = 0; i < records.size() && out.size() < MAX_PROBLEMS; i++) {
			UiRecord r = records.get( i );
			if (r.world) continue;
			boolean shown = r.exists && r.effVisible;
			if (r.kind == UiRecord.Kind.HIT) {
				if (r.effActive && r.blockLevel != UiHits.NEVER_BLOCK && r.onScreen()
						&& ( r.ui[2] < MIN_TARGET_W || r.ui[3] < MIN_TARGET_H ) && !smallOk( records, view, i )) {
					out.add( new Problem( Type.SMALL_TARGET, i, "tap target " + n( r.ui[2] ) + "x" + n( r.ui[3] ) + ", wants "
							+ n( MIN_TARGET_W ) + "x" + n( MIN_TARGET_H ) + " (24 dp)" ) );
				}
				continue;
			}
			if (!shown) continue;
			if (view.isConcept( i )) shapeProblems( r, i, out );
			else if (!r.text.isEmpty()) textProblem( records, view, r, i, out );
		}
		overlaps( records, view, out );
		return out;
	}

	private static void shapeProblems( UiRecord r, int i, List<Problem> out ) {
		if (r.own[2] <= 0 || r.own[3] <= 0) {
			out.add( new Problem( Type.ZERO_SIZE, i, "visible but " + n( r.own[2] ) + "x" + n( r.own[3] ) + " in size" ) );
		} else if (!"ui".equals( r.cameraName )) {
			//windows and scroll panes clip their own contents on purpose
			return;
		} else if (!r.onScreen()) {
			out.add( new Problem( Type.OFFSCREEN, i, "wholly outside its camera" ) );
		} else if (r.clipped) {
			out.add( new Problem( Type.CLIPPED, i, "cut off by the edge of its camera" ) );
		}
	}

	//text (a part, not a concept) reaching past its concept's box
	private static void textProblem( List<UiRecord> records, UiConceptView view, UiRecord r, int i, List<Problem> out ) {
		int c = view.conceptParent( i );
		if (c < 0 || !r.onScreen()) return;
		UiRecord box = records.get( c );
		float over = Math.max( Math.max( box.ui[0] - r.ui[0], ( r.ui[0] + r.ui[2] ) - ( box.ui[0] + box.ui[2] ) ),
				Math.max( box.ui[1] - r.ui[1], ( r.ui[1] + r.ui[3] ) - ( box.ui[1] + box.ui[3] ) ) );
		if (over > TEXT_SLACK) {
			out.add( new Problem( Type.TEXT_OVERFLOW, i, "text '" + UiConcepts.cut( r.text, 12 ) + "' sticks out of " + box.name
					+ " by " + n( over ) ) );
		}
	}

	//Concepts with the same parent that share more than a sliver of area.
	private static void overlaps( List<UiRecord> records, UiConceptView view, List<Problem> out ) {
		for (int a = 0; a < records.size() && out.size() < MAX_PROBLEMS; a++) {
			if (!drawn( records.get( a ), view, a )) continue;
			for (int b = a + 1; b < records.size(); b++) {
				if (!drawn( records.get( b ), view, b )) continue;
				UiRecord ra = records.get( a ), rb = records.get( b );
				if (isWindow( ra ) != isWindow( rb ) || flagged( ra, UiConcepts.LAYERED ) || flagged( rb, UiConcepts.LAYERED )) continue;
				float w = Math.min( ra.ui[0] + ra.ui[2], rb.ui[0] + rb.ui[2] ) - Math.max( ra.ui[0], rb.ui[0] );
				float h = Math.min( ra.ui[1] + ra.ui[3], rb.ui[1] + rb.ui[3] ) - Math.max( ra.ui[1], rb.ui[1] );
				if (w >= MIN_OVERLAP && h >= MIN_OVERLAP) {
					out.add( new Problem( Type.OVERLAP, a, b, "overlaps " + rb.name + " by " + n( w ) + "x" + n( h ) ) );
				}
			}
		}
	}

	private static boolean drawn( UiRecord r, UiConceptView view, int i ) {
		return !r.world && r.exists && r.effVisible && r.onScreen() && view.isConcept( i ) && view.conceptParent( i ) < 0
				&& r.kind != UiRecord.Kind.HIT
				&& !"rule:inset_bar".equals( r.key );
	}

	private static boolean isWindow( UiRecord r ) {
		return r.cameraName.startsWith( "wnd:" );
	}

	private static String idOf( UiRecord r ) {
		return r.key.isEmpty() ? r.name : r.key;
	}

	private static boolean flagged( UiRecord r, int flag ) {
		UiConcepts.Entry e = r.key.isEmpty() ? null : UiConcepts.find( r.key );
		return e != null && ( e.moves & flag ) != 0;
	}

	//small taps are fine when the area or a concept above it says so (a thin HP bar, the buff icons)
	private static boolean smallOk( List<UiRecord> records, UiConceptView view, int i ) {
		for (int c = view.conceptParent( i ); c >= 0; c = view.conceptParent( c )) {
			if (flagged( records.get( c ), UiConcepts.SMALL_OK )) return true;
		}
		return flagged( records.get( i ), UiConcepts.SMALL_OK );
	}

	private static int n( float v ) {
		return Math.round( v );
	}
}
