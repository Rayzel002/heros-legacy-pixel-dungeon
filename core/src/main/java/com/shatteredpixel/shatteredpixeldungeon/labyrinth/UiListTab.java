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

import java.util.ArrayList;
import java.util.List;

//UI inspector: a plain paged list of one-line rows on the Tree panel's layout (used by the Problems and Free tabs). A tap on
//a row picks it; Up and Dn turn pages, Sel jumps to the picked row, and the arrows pick the previous or next row.
final class UiListTab implements UiTreeView.Listener {

	interface Pick {
		void pick( int row );
	}

	//special "rows" a Problems list sends: mark the picked problem Ok, and bring every ignored problem back
	static final int ROW_OK = -3, ROW_UNIGNORE = -4;

	private final UiTreeView view = new UiTreeView();
	private final Pick pick;
	private final String pageKey;
	//button texts that replace the Tree's (Problems: Up Dn Un Ok < >); null keeps them
	private final String[] navTexts;
	private String[] labels = new String[0];
	private int selected = -1;
	private int perPage = 1;
	private int page;
	private String header = "";

	//pageKey names the header word in the strings ("problems", "free")
	UiListTab( Pick pick, String pageKey, String[] navTexts ) {
		this.pick = pick;
		this.pageKey = pageKey;
		this.navTexts = navTexts;
	}

	int selectedRow() {
		return selected;
	}

	UiTreeView view() {
		return view;
	}

	void set( String[] labels, int selectedRow, float uiH, String headerExtra ) {
		this.labels = labels;
		selected = selectedRow;
		perPage = UiTreeLayout.rowsPerPage( uiH );
		page = UiTree.clampPage( page, labels.length, perPage );
		header = ( page + 1 ) + "/" + UiTree.pageCount( labels.length, perPage ) + "  "
				+ Messages.get( UiListTab.class, pageKey, labels.length ) + headerExtra;
	}

	float height() {
		return UiTreeLayout.height( perPage );
	}

	void hide() {
		view.hide();
	}

	void show( float[] where ) {
		List<UiTree.Row> rows = new ArrayList<>();
		int from = Math.min( page * perPage, labels.length );
		int to = Math.min( from + perPage, labels.length );
		for (int i = from; i < to; i++) rows.add( new UiTree.Row( i, 0, false, false, 0 ) );
		view.show( where, perPage, rows, null, labels, selected, header, navTexts, this );
	}

	@Override
	public void onRow( int row, boolean expander ) {
		pick.pick( row );
	}

	@Override
	public void onNav( String id ) {
		switch (id) {
			case "pgup": page = UiTree.clampPage( page - 1, labels.length, perPage ); break;
			case "pgdn": page = UiTree.clampPage( page + 1, labels.length, perPage ); break;
			case "sel":
				if (navTexts != null) {
					pick.pick( ROW_UNIGNORE );
					return;
				}
				if (selected >= 0) page = UiTree.pageOf( selected, perPage );
				break;
			case "find":
				if (navTexts != null) pick.pick( ROW_OK );
				return;
			case "prev": step( -1 ); break;
			case "next": step( 1 ); break;
			default: return;
		}
		pick.pick( -2 );
	}

	private void step( int dir ) {
		if (labels.length == 0) return;
		int to = selected < 0 ? ( dir > 0 ? 0 : labels.length - 1 ) : ( selected + dir + labels.length ) % labels.length;
		page = UiTree.pageOf( to, perPage );
		pick.pick( to );
	}
}
