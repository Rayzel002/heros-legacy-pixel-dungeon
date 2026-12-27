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
import com.shatteredpixel.shatteredpixeldungeon.scenes.PixelScene;
import com.watabou.input.PointerEvent;
import com.watabou.noosa.BitmapText;
import com.watabou.noosa.ColorBlock;
import com.watabou.noosa.Gizmo;
import com.watabou.noosa.Group;
import com.watabou.noosa.GroupMembers;
import com.watabou.noosa.PointerArea;
import com.watabou.utils.PointF;

import java.util.List;

//UI inspector: draws the Tree panel (header, one page of rows, navigation buttons) on the ui camera, and turns taps on
//it into calls on a listener. It has its own tap blocker, which sits ahead of the inspector's catcher, so a tap on the tree
//never reaches the map or the catcher. Holds only what it draws.
final class UiTreeView extends Group {

	interface Listener {
		//a tap on a row: the record, and whether it hit the +/- box
		void onRow( int recordIndex, boolean expander );

		void onNav( String id );
	}

	private static final float TAP_SLOP = 3f;
	private static final int ROW_COLOUR = 0x0E141A;
	private static final int SELECTED_COLOUR = 0x3A6A8A;
	private static final int BUTTON_COLOUR = 0x1C2A36;

	private final Group content = new Group();
	private final PointerArea block = new Blocker();
	private float[] rect;
	private int[] rowRecords = new int[0];
	private int[] rowDepths = new int[0];
	private boolean[] rowKids = new boolean[0];
	private int rowsPerPage;
	private Listener listener;

	UiTreeView() {
		camera = PixelScene.uiCamera;
		block.camera = PixelScene.uiCamera;
		block.blockLevel = PointerArea.ALWAYS_BLOCK;
		add( content );
		add( block );
	}

	boolean contains( PointF p ) {
		return rect != null && p.x >= rect[0] && p.x < rect[0] + rect[2] && p.y >= rect[1] && p.y < rect[1] + rect[3];
	}

	void givePriority() {
		block.givePointerPriority();
	}

	PointerArea blocker() {
		return block;
	}

	void hide() {
		clearContent();
		rect = null;
		setBlock( null );
	}

	private void clearContent() {
		for (Gizmo g : GroupMembers.snapshot( content )) {
			if (g != null) g.destroy();
		}
		content.clear();
	}

	private void setBlock( float[] r ) {
		block.x = r == null ? 0 : r[0];
		block.y = r == null ? 0 : r[1];
		block.width = r == null ? 0 : r[2];
		block.height = r == null ? 0 : r[3];
	}

	//pageRows: the rows of this page only
	//labels (may be null): the text of each row by row.index, instead of the record's name; selIdx then means a row.index
	void show( float[] where, int perPage, List<UiTree.Row> pageRows, List<UiRecord> records, String[] labels, int selIdx,
			String header, String[] navTexts, Listener l ) {
		clearContent();
		rect = where.clone();
		setBlock( where );
		listener = l;
		rowsPerPage = perPage;
		rowRecords = new int[pageRows.size()];
		rowDepths = new int[pageRows.size()];
		rowKids = new boolean[pageRows.size()];
		cell( where[0], where[1], where[2], UiTreeLayout.ROW, BUTTON_COLOUR, header, 0xC8D0D8, 2 );
		for (int i = 0; i < pageRows.size(); i++) {
			UiTree.Row row = pageRows.get( i );
			rowRecords[i] = row.index;
			rowDepths[i] = row.depth;
			rowKids[i] = row.hasChildren;
			float y = where[1] + UiTreeLayout.ROW * ( 1 + i );
			boolean selected = row.index == selIdx;
			cell( where[0], y, where[2], UiTreeLayout.ROW, selected ? SELECTED_COLOUR : ROW_COLOUR, "", 0xFFFFFF, 0 );
			float x = where[0] + UiTree.indentOf( row.depth );
			if (row.hasChildren) {
				cell( x, y, UiTreeLayout.EXPANDER, UiTreeLayout.ROW, BUTTON_COLOUR, row.open ? "-" : "+", 0xFFFFFF, -1 );
				x += UiTreeLayout.EXPANDER;
			} else {
				x += 2;
			}
			cell( x, y, where[0] + where[2] - x, UiTreeLayout.ROW, -1,
					labels != null ? labels[row.index] : UiTree.label( row, records.get( row.index ) ), 0xFFFFFF, 2 );
		}
		float navY = where[1] + where[3] - UiTreeLayout.ROW;
		for (int i = 0; i < UiTreeLayout.NAV.length; i++) {
			float x = UiTreeLayout.navX( where, i );
			cell( x, navY, where[2] / UiTreeLayout.NAV.length - 1, UiTreeLayout.ROW, BUTTON_COLOUR,
					navTexts != null ? navTexts[i] : Messages.get( UiTreeView.class, UiTreeLayout.NAV[i] ), 0xFFFFFF, -1 );
		}
	}

	//A background (colour -1: none) and a text; align -1 centres the text, otherwise it starts that many px in.
	private void cell( float x, float y, float w, float h, int colour, String text, int textColour, float align ) {
		if (colour >= 0) {
			ColorBlock bg = new ColorBlock( 1, 1, 0xFFFFFFFF );
			bg.x = x;
			bg.y = y;
			bg.scale.set( w, h - 1 );
			bg.hardlight( colour );
			bg.alpha( 0.9f );
			content.add( bg );
		}
		if (text.isEmpty()) return;
		BitmapText t = new BitmapText( PixelScene.pixelFont );
		UiText.fit( t, text, w - 2 );
		t.hardlight( textColour );
		t.x = Math.round( align < 0 ? x + ( w - t.width() ) / 2f : x + align );
		t.y = Math.round( y + ( h - t.height() ) / 2f );
		content.add( t );
	}

	private final class Blocker extends PointerArea {

		Blocker() {
			super( 0, 0, 0, 0 );
		}

		@Override
		protected void onClick( PointerEvent event ) {
			if (rect == null || listener == null) return;
			float moved = Math.max( Math.abs( event.current.x - event.start.x ), Math.abs( event.current.y - event.start.y ) );
			if (moved / PixelScene.uiCamera.zoom > TAP_SLOP) return;
			PointF p = PixelScene.uiCamera.screenToCamera( (int)event.current.x, (int)event.current.y );
			UiTreeLayout.Hit hit = UiTreeLayout.hit( rect, rowsPerPage, rowDepths, rowKids, p.x, p.y );
			if (hit.kind == UiTreeLayout.Kind.NAV) listener.onNav( hit.nav );
			else if (hit.kind != UiTreeLayout.Kind.NONE) listener.onRow( rowRecords[hit.row], hit.kind == UiTreeLayout.Kind.EXPANDER );
		}
	}
}
