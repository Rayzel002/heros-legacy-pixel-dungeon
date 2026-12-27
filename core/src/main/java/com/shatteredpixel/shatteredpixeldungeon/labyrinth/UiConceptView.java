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
import java.util.HashSet;
import java.util.List;
import java.util.Set;

//UI inspector: the records seen as a tree of concepts. A concept is a named thing (a record whose name came from the
//dictionary, a tag or a Component held by a field) or a layer root; everything else folds into its nearest concept
//ancestor. The default view shows the top-level concepts only; expanding a node shows its concept children, or, if it
//has none, the raw parts one level down. Pure: records in, indices out (an index is a position in the record list).
final class UiConceptView {

	enum Emphasis { NONE, SELECTED, CHILD, DIM }

	private static final float SAME_SPOT = 3f;

	private final List<UiRecord> records;
	private final boolean[] concept;
	private final int[] conceptParent;

	UiConceptView( List<UiRecord> records ) {
		this.records = records;
		concept = new boolean[records.size()];
		conceptParent = new int[records.size()];
		for (int i = 0; i < records.size(); i++) {
			UiRecord r = records.get( i );
			concept[i] = r.concept || r.parentIndex < 0;
			int p = r.parentIndex;
			while (p >= 0 && !concept[p]) p = records.get( p ).parentIndex;
			conceptParent[i] = p;
		}
	}

	boolean isConcept( int i ) {
		return concept[i];
	}

	int conceptParent( int i ) {
		return conceptParent[i];
	}

	//what expanding i reveals: its concept children, or its raw children when it has no concept child
	List<Integer> children( int i ) {
		List<Integer> concepts = new ArrayList<>();
		List<Integer> raw = new ArrayList<>();
		for (int k = i + 1; k < records.size(); k++) {
			if (concept[k] && conceptParent[k] == i) concepts.add( k );
			if (records.get( k ).parentIndex == i) raw.add( k );
		}
		return concepts.isEmpty() ? raw : concepts;
	}

	//The nodes on screen: the top-level concepts, plus the children of every expanded node (in record order).
	List<Integer> shown( Set<Integer> expanded ) {
		Set<Integer> out = new HashSet<>();
		for (int i = 0; i < records.size(); i++) {
			if (concept[i] && conceptParent[i] < 0) out.add( i );
		}
		for (int i = 0; i < records.size(); i++) {
			if (out.contains( i ) && expanded.contains( i )) out.addAll( children( i ) );
		}
		//a node expanded later in the list can reveal nodes that were expanded earlier in it: settle
		boolean grew = true;
		while (grew) {
			grew = false;
			for (int i : new ArrayList<>( out )) {
				if (expanded.contains( i )) {
					for (int c : children( i )) grew |= out.add( c );
				}
			}
		}
		List<Integer> list = new ArrayList<>( out );
		Collections.sort( list );
		return list;
	}

	//Exp with nothing selected: every node on screen that has children opens, one level deeper everywhere.
	Set<Integer> expandAll( Set<Integer> expanded ) {
		Set<Integer> next = new HashSet<>( expanded );
		for (int i : shown( expanded )) {
			if (!children( i ).isEmpty()) next.add( i );
		}
		return next;
	}

	//The node above i: its concept parent, or for a part its raw parent. -1 at the top.
	int up( int i ) {
		return concept[i] ? conceptParent[i] : records.get( i ).parentIndex;
	}

	//Shown nodes under a point (ui pixels), topmost first (later in the record list draws on top).
	List<Integer> hitStack( List<Integer> shown, float x, float y ) {
		List<Integer> stack = new ArrayList<>();
		for (int i : shown) {
			if (contains( records.get( i ), x, y )) stack.add( i );
		}
		Collections.sort( stack, Collections.reverseOrder() );
		return stack;
	}

	private static boolean contains( UiRecord r, float x, float y ) {
		return r.onScreen() && x >= r.ui[0] && x < r.ui[0] + r.ui[2] && y >= r.ui[1] && y < r.ui[1] + r.ui[3];
	}

	//The next pick: the top of the stack, or when tapping the same spot again, the entry after the current selection.
	static int pick( List<Integer> stack, int current, boolean sameSpot ) {
		if (stack.isEmpty()) return -1;
		int at = stack.indexOf( current );
		if (sameSpot && at >= 0) return stack.get( ( at + 1 ) % stack.size() );
		return stack.get( 0 );
	}

	static boolean sameSpot( float x0, float y0, float x1, float y1 ) {
		return Math.abs( x0 - x1 ) <= SAME_SPOT && Math.abs( y0 - y1 ) <= SAME_SPOT;
	}

	//Long-press: the smallest record under the finger among the candidates (the later one on a tie).
	int partAt( List<UiRecord> candidates, float x, float y ) {
		int best = -1;
		float bestArea = Float.MAX_VALUE;
		for (UiRecord r : candidates) {
			if (!contains( r, x, y )) continue;
			float area = r.ui[2] * r.ui[3];
			if (area <= bestArea) {
				bestArea = area;
				best = r.index;
			}
		}
		return best;
	}

	Emphasis emphasis( int i, int selection ) {
		if (selection < 0) return Emphasis.NONE;
		if (i == selection) return Emphasis.SELECTED;
		for (int p = records.get( i ).parentIndex; p >= 0; p = records.get( p ).parentIndex) {
			if (p == selection) return Emphasis.CHILD;
		}
		return Emphasis.DIM;
	}

	//A text that names a node across refreshes (indices shift): layer, path or name, and which of its lookalikes it is.
	String sig( int i ) {
		return sigs()[i];
	}

	private String[] sigs;

	private String[] sigs() {
		if (sigs == null) {
			sigs = new String[records.size()];
			java.util.Map<String, Integer> seen = new java.util.HashMap<>();
			for (int i = 0; i < sigs.length; i++) {
				UiRecord r = records.get( i );
				String base = r.cls + "|" + ( r.path.isEmpty() ? r.name : r.path ) + "|" + Math.round( r.own[0] ) + "," + Math.round( r.own[1] )
						+ "," + Math.round( r.own[2] ) + "," + Math.round( r.own[3] );
				Integer nth = seen.get( base );
				seen.put( base, nth == null ? 1 : nth + 1 );
				sigs[i] = base + "#" + ( nth == null ? 0 : nth );
			}
		}
		return sigs;
	}

	private java.util.Map<String, Integer> byName;

	//The index of the node with that signature (one lookup table per refresh), or -1.
	int find( String sig ) {
		if (byName == null) {
			byName = new java.util.HashMap<>();
			String[] all = sigs();
			for (int i = 0; i < all.length; i++) byName.put( all[i], i );
		}
		Integer at = byName.get( sig );
		return at == null ? -1 : at;
	}
}
