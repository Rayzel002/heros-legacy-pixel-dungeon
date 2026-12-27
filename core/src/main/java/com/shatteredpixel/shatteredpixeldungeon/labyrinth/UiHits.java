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
import java.util.List;
import java.util.Set;

//UI inspector: "who eats this tap". Looks only at PointerAreas (invisible blockers included), as the input system does.
//PointerArea.onSignal: an active area that is hit eats a press unless it never blocks; an inactive one eats only if it
//always blocks. The order is the real dispatch order when UiPointers could read the engine's listener list (newest
//listener first), otherwise the draw order (later = on top), and the panel says which. Pure.
final class UiHits {

	private UiHits() {}

	static final int ALWAYS_BLOCK = 0, BLOCK_WHEN_ACTIVE = 1, NEVER_BLOCK = 2;

	static boolean eats( UiRecord r ) {
		if (r.kind != UiRecord.Kind.HIT || r.blockLevel == NEVER_BLOCK) return false;
		return r.effActive || r.blockLevel == ALWAYS_BLOCK;
	}

	//Every PointerArea record under a point (ui pixels), topmost first. listeners = the engine's pointer listeners, newest
	//first (the real dispatch order), or null to fall back to draw order. Areas that are not listening go last.
	static List<Integer> stack( List<UiRecord> records, float x, float y, List<Object> listeners ) {
		List<Integer> out = new ArrayList<>();
		for (int i = 0; i < records.size(); i++) {
			UiRecord r = records.get( i );
			if (r.kind == UiRecord.Kind.HIT && r.onScreen()
					&& x >= r.ui[0] && x < r.ui[0] + r.ui[2] && y >= r.ui[1] && y < r.ui[1] + r.ui[3]) out.add( i );
		}
		final List<UiRecord> all = records;
		final List<Object> order = listeners;
		Collections.sort( out, new java.util.Comparator<Integer>() {
			@Override
			public int compare( Integer a, Integer b ) {
				int pa = position( all.get( a ), order ), pb = position( all.get( b ), order );
				if (pa != pb) return pa - pb;
				return b - a;
			}
		} );
		return out;
	}

	static List<Integer> stack( List<UiRecord> records, float x, float y ) {
		return stack( records, x, y, null );
	}

	//Rank in the dispatch order: 0 is first. Not listening, or no list at all: everything ties and draw order decides.
	private static int position( UiRecord r, List<Object> listeners ) {
		if (listeners == null) return 0;
		int at = indexOf( listeners, r.area );
		return at < 0 ? listeners.size() + 1 : at;
	}

	private static int indexOf( List<Object> listeners, Object area ) {
		if (area == null) return -1;
		for (int i = 0; i < listeners.size(); i++) {
			if (listeners.get( i ) == area) return i;
		}
		return -1;
	}

	static boolean listening( UiRecord r, List<Object> listeners ) {
		return indexOf( listeners, r.area ) >= 0;
	}

	static String orderText( UiRecord r, List<Object> listeners ) {
		if (listeners == null) return "order: estimated";
		int at = indexOf( listeners, r.area );
		return at < 0 ? "order: not listening" : "order: real, listener " + ( at + 1 ) + " of " + listeners.size();
	}

	static final class Orphan {
		final String cls;
		final float x, y, w, h;

		Orphan( String cls, float x, float y, float w, float h ) {
			this.cls = cls;
			this.x = x;
			this.y = y;
			this.w = w;
			this.h = h;
		}
	}

	//Turns an engine listener into an Orphan description if it is a PointerArea, else null.
	interface Describer {
		Orphan describe( Object listener );
	}

	//Pointer listeners that are PointerAreas but are not in the scene tree: detached, yet still in the dispatch list, so
	//they can still eat taps (a leak). One "orphan: Class x y w h" line each.
	static List<String> orphanLines( List<Object> listeners, Set<Object> inTree, Describer describer ) {
		List<String> out = new ArrayList<>();
		if (listeners == null) return out;
		for (Object l : listeners) {
			if (inTree.contains( l )) continue;
			Orphan o = describer.describe( l );
			if (o != null) out.add( "orphan: " + o.cls + " x " + Math.round( o.x ) + " y " + Math.round( o.y ) + " w "
					+ Math.round( o.w ) + " h " + Math.round( o.h ) );
		}
		return out;
	}

	//The topmost area in a stack that eats the tap, or -1.
	static int firstEater( List<UiRecord> records, List<Integer> stack ) {
		for (int i : stack) {
			if (eats( records.get( i ) )) return i;
		}
		return -1;
	}

	static String describe( UiRecord r ) {
		String level = r.blockLevel == ALWAYS_BLOCK ? "always" : r.blockLevel == NEVER_BLOCK ? "never" : "when active";
		return "hit: " + ( r.blockLevel == NEVER_BLOCK ? "never blocks" : "blocks " + level ) + ", "
				+ ( r.effActive ? "active" : "inactive" ) + " - " + ( eats( r ) ? "eats taps" : "passes taps" );
	}
}
