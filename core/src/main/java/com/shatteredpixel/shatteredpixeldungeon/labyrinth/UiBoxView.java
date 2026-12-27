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

import com.shatteredpixel.shatteredpixeldungeon.scenes.PixelScene;
import com.watabou.noosa.BitmapText;
import com.watabou.noosa.Camera;
import com.watabou.noosa.ColorBlock;
import com.watabou.noosa.Group;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

//UI inspector: draws the outlines, names, selection highlight and scrim. Thin borders live on the fine camera (one
//device-density pixel), names and the scrim on the ui camera. Blocks are pooled; unused ones are hidden. No state of its
//own beyond the pools: UiInspector hands it the records to show on every refresh.
final class UiBoxView extends Group {

	static final int MAX_BOXES = 800;
	private static final int MAX_LABELS = 150;
	private static final int LABEL_CHARS = 18;
	private static final int RULER_COLOUR = 0xFFE040;
	private static final float FLASH_BORDER = 2f;
	private static final float BORDER_ALPHA = 0.9f;
	private static final float DIM_ALPHA = 0.25f;
	private static final float SCRIM_ALPHA = 0.35f;
	private static final float FILL_ALPHA = 0.15f;
	private static final float SELECTION_BORDER = 2f;

	private final Camera fineCam;
	private final float fineZoom;
	private final Group scrimGroup = new Group();
	private final Group boxGroup = new Group();
	private final Group selGroup = new Group();
	private final Group labelGroup = new Group();
	private final List<ColorBlock[]> boxes = new ArrayList<>();
	private final List<BitmapText> labels = new ArrayList<>();
	private final List<ColorBlock> tagBlocks = new ArrayList<>();
	private final List<BitmapText> tagTexts = new ArrayList<>();
	private final List<ColorBlock> leaderBlocks = new ArrayList<>();
	private final List<String> legend = new ArrayList<>();
	private final List<ColorBlock> rulerBlocks = new ArrayList<>();
	private final List<BitmapText> rulerTexts = new ArrayList<>();
	//where each name was last time (by node signature), for the placer's hysteresis
	private final Map<String, UiLabelPlacer.Kind> lastKinds = new HashMap<>();
	//never added to the scene: only used to measure text with the real font
	private BitmapText measurer;
	private final ColorBlock[] scrim = new ColorBlock[4];
	private final ColorBlock[] selEdges = new ColorBlock[4];
	private final ColorBlock selFill;

	UiBoxView( Camera fineCam, float fineZoom ) {
		this.fineCam = fineCam;
		this.fineZoom = fineZoom;
		scrimGroup.camera = PixelScene.uiCamera;
		boxGroup.camera = fineCam;
		selGroup.camera = fineCam;
		labelGroup.camera = PixelScene.uiCamera;
		add( scrimGroup );
		add( boxGroup );
		add( selGroup );
		add( labelGroup );
		for (int i = 0; i < scrim.length; i++) {
			scrim[i] = solid( scrimGroup, 0x000000, SCRIM_ALPHA );
			selEdges[i] = solid( selGroup, 0xFFFFFF, 1f );
		}
		selFill = solid( selGroup, 0xFFFFFF, FILL_ALPHA );
	}

	private static ColorBlock solid( Group into, int rgb, float alpha ) {
		ColorBlock b = new ColorBlock( 1, 1, 0xFFFFFFFF );
		b.hardlight( rgb );
		b.alpha( alpha );
		b.visible = false;
		into.add( b );
		return b;
	}

	//Everything one refresh draws.
	static final class Frame {
		List<UiRecord> records;
		List<Integer> shown;
		UiConceptView view;
		int sel = -1;
		float[][] keepOuts = new float[0][];
		UiChanges changes;
		long now;
		boolean flash;
		//MEASURE rulers {x0, y0, x1, y1, length} in ui pixels
		List<float[]> rulers = new ArrayList<>();
	}

	void show( Frame f ) {
		drawBoxes( f );
		drawLabels( f.records, f.shown, f.view, f.sel, f.keepOuts );
		drawSelection( f.records, f.sel );
		drawRulers( f.rulers );
	}

	private void drawBoxes( Frame f ) {
		int used = Math.min( f.shown.size(), MAX_BOXES );
		for (int i = 0; i < used; i++) {
			int idx = f.shown.get( i );
			UiRecord r = f.records.get( idx );
			if (i >= boxes.size()) boxes.add( newBox() );
			ColorBlock[] edges = boxes.get( i );
			float[] b = fineRect( r );
			boolean flashing = f.flash && f.changes != null && f.changes.flashing( f.view.sig( idx ), f.now );
			int colour = flashing ? 0xFFFFFF : UiInspectRules.layerColour( r.layer, r.kind );
			float alpha = flashing ? 1f : f.view.emphasis( idx, f.sel ) == UiConceptView.Emphasis.DIM ? DIM_ALPHA : BORDER_ALPHA;
			float t = flashing ? FLASH_BORDER : 1;
			place( edges[0], b[0], b[1], b[2], t, colour, alpha );
			place( edges[1], b[0], b[1] + b[3] - t, b[2], t, colour, alpha );
			place( edges[2], b[0], b[1], t, b[3], colour, alpha );
			place( edges[3], b[0] + b[2] - t, b[1], t, b[3], colour, alpha );
		}
		for (int i = used; i < boxes.size(); i++) {
			for (ColorBlock edge : boxes.get( i )) edge.visible = false;
		}
	}

	//MEASURE: a one-pixel line per ruler, with its length written at the middle
	private void drawRulers( List<float[]> rulers ) {
		float zoom = PixelScene.uiCamera.zoom;
		for (int i = 0; i < rulers.size(); i++) {
			float[] r = rulers.get( i );
			if (i >= rulerBlocks.size()) {
				rulerBlocks.add( solid( selGroup, RULER_COLOUR, 1f ) );
				BitmapText t = new BitmapText( PixelScene.pixelFont );
				rulerTexts.add( t );
				labelGroup.add( t );
			}
			float x = Math.round( ( Math.min( r[0], r[2] ) * zoom - fineCam.x ) / fineZoom );
			float y = Math.round( ( Math.min( r[1], r[3] ) * zoom - fineCam.y ) / fineZoom );
			float w = Math.max( 1, Math.round( Math.abs( r[2] - r[0] ) * zoom / fineZoom ) );
			float h = Math.max( 1, Math.round( Math.abs( r[3] - r[1] ) * zoom / fineZoom ) );
			place( rulerBlocks.get( i ), x, y, w, h, RULER_COLOUR, 1f );
			BitmapText t = rulerTexts.get( i );
			t.visible = true;
			t.text( String.valueOf( Math.round( r[4] ) ) );
			t.hardlight( RULER_COLOUR );
			t.x = Math.round( ( r[0] + r[2] ) / 2f ) + 1;
			t.y = Math.round( ( r[1] + r[3] ) / 2f ) + 1;
		}
		for (int i = rulers.size(); i < rulerBlocks.size(); i++) {
			rulerBlocks.get( i ).visible = false;
			rulerTexts.get( i ).visible = false;
		}
	}

	//device pixels to fine-camera pixels: {x, y, w, h}
	private float[] fineRect( UiRecord r ) {
		return new float[]{ Math.round( ( r.screen[0] - fineCam.x ) / fineZoom ), Math.round( ( r.screen[1] - fineCam.y ) / fineZoom ),
				Math.max( 1, Math.round( r.screen[2] / fineZoom ) ), Math.max( 1, Math.round( r.screen[3] / fineZoom ) ) };
	}

	private ColorBlock[] newBox() {
		ColorBlock[] edges = new ColorBlock[4];
		for (int i = 0; i < 4; i++) edges[i] = solid( boxGroup, 0xFFFFFF, BORDER_ALPHA );
		return edges;
	}

	private static void place( ColorBlock b, float x, float y, float w, float h, int rgb, float alpha ) {
		b.visible = true;
		b.x = x;
		b.y = y;
		b.scale.set( w, h );
		b.hardlight( rgb );
		b.alpha( alpha );
	}

	//Names go on the nodes that are not dimmed, at their top-left corner (a cleaner placer comes later).
	private void drawLabels( List<UiRecord> records, List<Integer> shownIdx, UiConceptView view, int selIdx, float[][] keepOuts ) {
		//priority: the selection, then its children, then the rest; dimmed nodes get no name
		List<Integer> order = new ArrayList<>();
		for (int pass = 0; pass < 3; pass++) {
			for (int idx : shownIdx) {
				UiConceptView.Emphasis e = view.emphasis( idx, selIdx );
				boolean first = e == UiConceptView.Emphasis.SELECTED;
				boolean second = e == UiConceptView.Emphasis.CHILD;
				boolean third = e == UiConceptView.Emphasis.NONE;
				if (( pass == 0 && first ) || ( pass == 1 && second ) || ( pass == 2 && third )) order.add( idx );
			}
		}
		Camera ui = PixelScene.uiCamera;
		//what the strip or panel hides gets no name: nobody can see it
		for (int i = order.size() - 1; i >= 0; i--) {
			if (UiLabelPlacer.covered( records.get( order.get( i ) ).ui, keepOuts )) order.remove( i );
		}
		int n = Math.min( order.size(), MAX_LABELS );
		float[][] boxes = new float[n][];
		float[] widths = new float[n];
		String[] texts = new String[n];
		UiLabelPlacer.Kind[] previous = new UiLabelPlacer.Kind[n];
		if (measurer == null) measurer = new BitmapText( PixelScene.pixelFont );
		for (int i = 0; i < n; i++) {
			UiRecord r = records.get( order.get( i ) );
			texts[i] = UiConcepts.cut( r.name, LABEL_CHARS );
			measurer.text( texts[i] );
			measurer.measure();
			widths[i] = measurer.width();
			boxes[i] = r.ui.clone();
			previous[i] = lastKinds.get( view.sig( order.get( i ) ) );
		}
		UiLabelPlacer.Placement[] spots = UiLabelPlacer.place( boxes, widths, keepOuts, ui.width, ui.height, previous );
		lastKinds.clear();
		legend.clear();
		int words = 0, tags = 0, leaders = 0;
		for (int i = 0; i < n; i++) {
			UiRecord r = records.get( order.get( i ) );
			UiLabelPlacer.Placement p = spots[i];
			int colour = UiInspectRules.layerColour( r.layer, r.kind );
			lastKinds.put( view.sig( order.get( i ) ), p.kind );
			if (p.kind == UiLabelPlacer.Kind.HIDDEN) {
				legend.add( p.tag + " " + r.name );
			} else if (p.kind == UiLabelPlacer.Kind.TAG) {
				legend.add( p.tag + " " + r.name );
				drawTag( tags++, p );
			} else {
				if (words >= labels.size()) {
					BitmapText t = new BitmapText( PixelScene.pixelFont );
					labels.add( t );
					labelGroup.add( t );
				}
				BitmapText t = labels.get( words++ );
				t.visible = true;
				t.text( texts[i] );
				t.hardlight( colour );
				t.x = Math.round( p.x );
				t.y = Math.round( p.y );
			}
			if (p.leader != null) drawLeader( leaders++, p.leader, colour );
		}
		for (int i = words; i < labels.size(); i++) labels.get( i ).visible = false;
		for (int i = tags; i < tagBlocks.size(); i++) {
			tagBlocks.get( i ).visible = false;
			tagTexts.get( i ).visible = false;
		}
		for (int i = leaders; i < leaderBlocks.size(); i++) leaderBlocks.get( i ).visible = false;
	}

	//a small black plate with the tag number
	private void drawTag( int slot, UiLabelPlacer.Placement p ) {
		if (slot >= tagBlocks.size()) {
			tagBlocks.add( solid( labelGroup, 0x000000, 0.85f ) );
			BitmapText t = new BitmapText( PixelScene.pixelFont );
			tagTexts.add( t );
			labelGroup.add( t );
		}
		place( tagBlocks.get( slot ), p.x, p.y, p.w, p.h, 0x000000, 0.85f );
		BitmapText t = tagTexts.get( slot );
		t.visible = true;
		t.text( String.valueOf( p.tag ) );
		t.hardlight( 0xFFFFFF );
		t.x = Math.round( p.x ) + 1;
		t.y = Math.round( p.y ) + 1;
	}

	//a thin leader line, one fine pixel wide, from a label to its box ({x, y, w, h} in ui pixels)
	private void drawLeader( int slot, float[] l, int rgb ) {
		if (slot >= leaderBlocks.size()) leaderBlocks.add( solid( boxGroup, 0xFFFFFF, BORDER_ALPHA ) );
		float zoom = PixelScene.uiCamera.zoom;
		float x = Math.round( ( l[0] * zoom - fineCam.x ) / fineZoom );
		float y = Math.round( ( l[1] * zoom - fineCam.y ) / fineZoom );
		float w = Math.max( 1, Math.round( l[2] * zoom / fineZoom ) );
		float h = Math.max( 1, Math.round( l[3] * zoom / fineZoom ) );
		place( leaderBlocks.get( slot ), x, y, l[2] <= 1 ? 1 : w, l[3] <= 1 ? 1 : h, rgb, BORDER_ALPHA );
	}

	//"3 Boss bar" per numbered tag of the last show(), for the Legend tab
	List<String> legend() {
		return new ArrayList<>( legend );
	}

	//The selected node: a thick white border and a light fill, with the rest of the screen darkened around it.
	private void drawSelection( List<UiRecord> records, int selIdx ) {
		boolean has = selIdx >= 0 && selIdx < records.size() && records.get( selIdx ).onScreen();
		for (ColorBlock b : selEdges) b.visible = has;
		for (ColorBlock b : scrim) b.visible = has;
		selFill.visible = has;
		if (!has) return;
		UiRecord r = records.get( selIdx );
		float[] f = fineRect( r );
		float t = SELECTION_BORDER;
		place( selEdges[0], f[0], f[1], f[2], t, 0xFFFFFF, 1f );
		place( selEdges[1], f[0], f[1] + f[3] - t, f[2], t, 0xFFFFFF, 1f );
		place( selEdges[2], f[0], f[1], t, f[3], 0xFFFFFF, 1f );
		place( selEdges[3], f[0] + f[2] - t, f[1], t, f[3], 0xFFFFFF, 1f );
		place( selFill, f[0], f[1], f[2], f[3], 0xFFFFFF, FILL_ALPHA );
		Camera ui = PixelScene.uiCamera;
		float x = r.ui[0], y = r.ui[1], w = r.ui[2], h = r.ui[3];
		place( scrim[0], 0, 0, ui.width, y, 0x000000, SCRIM_ALPHA );
		place( scrim[1], 0, y + h, ui.width, ui.height - y - h, 0x000000, SCRIM_ALPHA );
		place( scrim[2], 0, y, x, h, 0x000000, SCRIM_ALPHA );
		place( scrim[3], x + w, y, ui.width - x - w, h, 0x000000, SCRIM_ALPHA );
	}
}
