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
import java.util.Locale;
import java.util.Set;

//UI inspector: the Tree tab's model. The records as an outline: closed nodes hide their children, a search keeps the
//matches and their ancestors, and the selection is always visible (its ancestors are forced open). A node whose
//parent was left out hangs from its nearest kept ancestor. Pure: records and index sets in, rows out.
final class UiTree {

	static final class Row {
		final int index, depth, childCount;
		final boolean hasChildren, open;
		//a folded node that hides the selection: the selection is shown on this row
		final boolean selInside;

		Row( int index, int depth, boolean hasChildren, boolean open, int childCount ) {
			this( index, depth, hasChildren, open, childCount, false );
		}

		Row( int index, int depth, boolean hasChildren, boolean open, int childCount, boolean selInside ) {
			this.index = index;
			this.depth = depth;
			this.hasChildren = hasChildren;
			this.open = open;
			this.childCount = childCount;
			this.selInside = selInside;
		}
	}

	private static final float INDENT_STEP = 6f;
	private static final int MAX_INDENT_LEVELS = 6;

	private final List<UiRecord> records;
	private final boolean[] kept;
	//nearest kept ancestor of each node, or -1
	private final int[] parent;
	private final List<List<Integer>> children = new ArrayList<>();
	private final List<Integer> matches;

	//base = the records to include (null = all)
	UiTree( List<UiRecord> records, Set<Integer> base ) {
		this( records, keptFrom( records, base ), new ArrayList<Integer>() );
	}

	private UiTree( List<UiRecord> records, boolean[] kept, List<Integer> matches ) {
		this.records = records;
		this.kept = kept;
		this.matches = matches;
		parent = new int[records.size()];
		for (int i = 0; i < parent.length; i++) children.add( new ArrayList<Integer>() );
		for (int i = 0; i < parent.length; i++) {
			int p = records.get( i ).parentIndex;
			while (p >= 0 && !kept[p]) p = records.get( p ).parentIndex;
			parent[i] = p;
			if (kept[i] && p >= 0) children.get( p ).add( i );
		}
	}

	private static boolean[] keptFrom( List<UiRecord> records, Set<Integer> base ) {
		boolean[] kept = new boolean[records.size()];
		for (int i = 0; i < kept.length; i++) kept[i] = base == null || base.contains( i );
		return kept;
	}

	//Matches of the query among the base, and the ancestors (also in the base) that lead to them. An empty query keeps the
	//whole base and lists no matches.
	static UiTree filtered( List<UiRecord> records, Set<Integer> base, String query ) {
		boolean[] inBase = keptFrom( records, base );
		if (query == null || query.isEmpty()) return new UiTree( records, inBase, new ArrayList<Integer>() );
		boolean[] kept = new boolean[records.size()];
		List<Integer> found = new ArrayList<>();
		for (int i = 0; i < kept.length; i++) {
			if (!inBase[i] || !matches( records.get( i ), query )) continue;
			found.add( i );
			kept[i] = true;
			for (int p = records.get( i ).parentIndex; p >= 0; p = records.get( p ).parentIndex) {
				if (inBase[p]) kept[p] = true;
			}
		}
		return new UiTree( records, kept, found );
	}

	//Name, path, dictionary key or class contains the query, ignoring case. An empty query matches everything.
	static boolean matches( UiRecord r, String query ) {
		if (query.isEmpty()) return true;
		String q = query.toLowerCase( Locale.ENGLISH );
		return r.name.toLowerCase( Locale.ENGLISH ).contains( q ) || r.path.toLowerCase( Locale.ENGLISH ).contains( q )
				|| r.key.toLowerCase( Locale.ENGLISH ).contains( q ) || r.cls.toLowerCase( Locale.ENGLISH ).contains( q );
	}

	List<Integer> matches() {
		return new ArrayList<>( matches );
	}

	//The visible rows, depth first. A node is open when it is in `open`, when openAll is set (a search), or when it leads to
	//the selection; a node the user folded (`folded`) stays closed whatever else says, and then shows the selection
	//on its own row ("sel inside").
	List<Row> flatten( Set<Integer> open, Set<Integer> folded, int selection, boolean openAll ) {
		boolean[] reveal = new boolean[records.size()];
		boolean selKept = selection >= 0 && selection < reveal.length && kept[selection];
		if (selKept) {
			for (int p = parent[selection]; p >= 0; p = parent[p]) reveal[p] = true;
		}
		List<Row> rows = new ArrayList<>();
		for (int i = 0; i < kept.length; i++) {
			if (kept[i] && parent[i] < 0) add( i, 0, open, folded, selKept ? selection : -1, openAll, reveal, rows );
		}
		return rows;
	}

	List<Row> flatten( Set<Integer> open, int selection, boolean openAll ) {
		return flatten( open, new java.util.HashSet<Integer>(), selection, openAll );
	}

	private void add( int i, int depth, Set<Integer> open, Set<Integer> folded, int selection, boolean openAll, boolean[] reveal,
			List<Row> rows ) {
		List<Integer> kids = children.get( i );
		boolean isOpen = !kids.isEmpty() && !folded.contains( i ) && ( openAll || open.contains( i ) || reveal[i] );
		boolean hidesSelection = !isOpen && !kids.isEmpty() && selection >= 0 && selection != i && isDescendant( selection, i );
		rows.add( new Row( i, depth, !kids.isEmpty(), isOpen, kids.size(), hidesSelection ) );
		if (!isOpen) return;
		for (int k : kids) add( k, depth + 1, open, folded, selection, openAll, reveal, rows );
	}

	private boolean isDescendant( int node, int ancestor ) {
		for (int p = parent[node]; p >= 0; p = parent[p]) {
			if (p == ancestor) return true;
		}
		return false;
	}

	// ---- matches, pages, text ----

	//The next (dir 1) or previous (dir -1) match after the current selection, wrapping; the first or last when the
	//selection is not a match; -1 when there are no matches.
	static int stepMatch( List<Integer> matches, int current, int dir ) {
		if (matches.isEmpty()) return -1;
		int at = matches.indexOf( current );
		if (at < 0) return dir > 0 ? matches.get( 0 ) : matches.get( matches.size() - 1 );
		return matches.get( ( at + dir + matches.size() ) % matches.size() );
	}

	//1-based position of the selection among the matches, 0 when it is not one.
	static int matchPosition( List<Integer> matches, int selection ) {
		return matches.indexOf( selection ) + 1;
	}

	static int pageCount( int rows, int perPage ) {
		return Math.max( 1, ( rows + perPage - 1 ) / perPage );
	}

	static int pageOf( int row, int perPage ) {
		return Math.max( 0, row ) / perPage;
	}

	static int clampPage( int page, int rows, int perPage ) {
		return Math.max( 0, Math.min( page, pageCount( rows, perPage ) - 1 ) );
	}

	//the row showing the record, or -1
	static int rowOf( List<Row> rows, int index ) {
		for (int i = 0; i < rows.size(); i++) {
			if (rows.get( i ).index == index) return i;
		}
		return -1;
	}

	//6 px per level, at most 6 levels; deeper rows say so with ".." in front of the name
	static float indentOf( int depth ) {
		return Math.min( depth, MAX_INDENT_LEVELS ) * INDENT_STEP;
	}

	static String label( Row row, UiRecord r ) {
		return ( row.depth > MAX_INDENT_LEVELS ? ".." : "" ) + r.name + ( row.hasChildren ? " (" + row.childCount + ")" : "" )
				+ ( row.selInside ? " [sel inside]" : "" );
	}

	//The page that shows the record's row, or the current page when it has no row.
	static int pageFor( List<Row> rows, int index, int perPage, int currentPage ) {
		int row = rowOf( rows, index );
		return row < 0 ? currentPage : pageOf( row, perPage );
	}

	//After a new search: the first match to select, or -1 (same search as before, the selection already is a match, or
	//nothing matched).
	static int firstMatchJump( String lastQuery, String query, List<Integer> matches, int selection ) {
		if (query.equals( lastQuery ) || matches.isEmpty() || matches.contains( selection )) return -1;
		return matches.get( 0 );
	}
}
