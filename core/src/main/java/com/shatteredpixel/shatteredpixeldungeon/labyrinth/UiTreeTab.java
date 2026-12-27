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

import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndTextInput;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

//UI inspector: the Tree tab's controller. Builds the tree from the latest records and the search text, draws one page of
//it, and carries out taps (select, open or fold, page, next or previous match, find). Find asks for the search text with
//Shattered's own WndTextInput.
final class UiTreeTab implements UiTreeView.Listener {

	//what the tab needs from the inspector
	interface Host {
		//select a record (-1 for none)
		void select( int recordIndex );

		//something changed: redraw on the next update
		void changed();

		//a window is about to open over the inspector: stop eating taps until it closes
		void suspend();
	}

	private final UiTreeView view = new UiTreeView();
	private final Host host;
	private List<UiRecord> records;
	private UiConceptView concepts;
	private UiTree tree;
	private List<UiTree.Row> rows;
	private int selIdx = -1;
	private int perPage = 1;

	UiTreeTab( Host host ) {
		this.host = host;
	}

	UiTreeView view() {
		return view;
	}

	//Rebuilds the tree: `visible` are the records the filters allow (their ancestors are kept too).
	void update( List<UiRecord> records, UiConceptView concepts, List<UiRecord> visible, int selIdx, float uiH ) {
		this.records = records;
		this.concepts = concepts;
		this.selIdx = selIdx;
		perPage = UiTreeLayout.rowsPerPage( uiH );
		Set<Integer> base = new HashSet<>();
		for (UiRecord r : visible) {
			base.add( r.index );
			for (int p = r.parentIndex; p >= 0 && base.add( p ); p = records.get( p ).parentIndex) {
				//ancestors stay so the outline has no holes
			}
		}
		tree = UiTree.filtered( records, base, UiToggles.query );
		rows = flatten();
		//a new search selects its first match, and the page and header follow at once
		int jump = UiTree.firstMatchJump( UiToggles.jumpedQuery, UiToggles.query, tree.matches(), selIdx );
		UiToggles.jumpedQuery = UiToggles.query;
		if (jump >= 0) {
			host.select( jump );
			this.selIdx = jump;
			rows = flatten();
			UiToggles.treePage = UiTree.pageFor( rows, jump, perPage, UiToggles.treePage );
		}
		UiToggles.treePage = UiTree.clampPage( UiToggles.treePage, rows.size(), perPage );
	}

	private List<UiTree.Row> flatten() {
		return tree.flatten( UiShown.indices( concepts, UiToggles.treeOpen ), UiShown.indices( concepts, UiToggles.treeFolded ),
				selIdx, !UiToggles.query.isEmpty() );
	}

	float height() {
		return UiTreeLayout.height( perPage );
	}

	void hide() {
		view.hide();
	}

	void show( float[] where ) {
		int from = UiToggles.treePage * perPage;
		List<UiTree.Row> page = rows.subList( Math.min( from, rows.size() ), Math.min( from + perPage, rows.size() ) );
		view.show( where, perPage, page, records, null, selIdx, header(), null, this );
	}

	//"2/5" and, while searching, the query and which match the selection is
	private String header() {
		String pages = ( UiToggles.treePage + 1 ) + "/" + UiTree.pageCount( rows.size(), perPage );
		if (UiToggles.query.isEmpty()) return pages + "  " + Messages.get( UiTreeTab.class, "rows", rows.size() );
		List<Integer> matches = tree.matches();
		return pages + "  '" + UiToggles.query + "' " + UiTree.matchPosition( matches, selIdx ) + " "
				+ Messages.get( UiTreeTab.class, "of" ) + " " + matches.size();
	}

	@Override
	public void onRow( int recordIndex, boolean expander ) {
		if (expander) {
			//a fold always wins over a reveal or a search; opening a folded node lifts the fold
			String sig = concepts.sig( recordIndex );
			int row = UiTree.rowOf( rows, recordIndex );
			if (row >= 0 && rows.get( row ).open) {
				UiToggles.treeOpen.remove( sig );
				UiToggles.treeFolded.add( sig );
			} else {
				UiToggles.treeFolded.remove( sig );
				UiToggles.treeOpen.add( sig );
			}
		} else {
			host.select( recordIndex );
		}
		host.changed();
	}

	@Override
	public void onNav( String id ) {
		switch (id) {
			case "pgup": UiToggles.treePage--; break;
			case "pgdn": UiToggles.treePage++; break;
			case "sel":  showSelection(); break;
			case "prev": stepMatch( -1 ); break;
			case "next": stepMatch( 1 ); break;
			case "find": openFind(); return;
			default: return;
		}
		host.changed();
	}

	private void showSelection() {
		int row = UiTree.rowOf( rows, selIdx );
		if (row >= 0) UiToggles.treePage = UiTree.pageOf( row, perPage );
	}

	private void stepMatch( int dir ) {
		int to = UiTree.stepMatch( tree.matches(), selIdx, dir );
		if (to < 0) return;
		host.select( to );
		selIdx = to;
		UiToggles.treePage = UiTree.pageFor( flatten(), to, perPage, UiToggles.treePage );
	}

	private void openFind() {
		host.suspend();
		GameScene.show( new WndTextInput( Messages.get( UiTreeTab.class, "find_title" ), Messages.get( UiTreeTab.class, "find_body" ),
				UiToggles.query, 30, false, Messages.get( UiTreeTab.class, "find_go" ), Messages.get( UiTreeTab.class, "find_clear" ) ) {
			@Override
			public void onSelect( boolean positive, String text ) {
				UiToggles.query = positive ? text.trim() : "";
				UiToggles.treePage = 0;
				UiToggles.tab = UiToggles.Tab.TREE;
				host.changed();
			}
		} );
	}
}
