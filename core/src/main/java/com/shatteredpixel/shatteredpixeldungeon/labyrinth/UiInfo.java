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

//UI inspector: the text of the Info and Legend tabs and of Copy. Pure: records in, lines out.
//Info tab, one line each: name, purpose, path, class / camera / layer, rect, anchors (inferred), neighbours, moves,
//source anchor. Each line is cut to maxChars with ".." (Copy uses a huge maxChars, so nothing is cut).
final class UiInfo {

	private UiInfo() {}

	static final int INFO_LINES = 9;

	//insets = {left, top, right, bottom} in ui px
	static String[] infoLines( List<UiRecord> records, int sel, UiConceptView view, float uiW, float uiH, float[] insets, int maxChars ) {
		return infoLines( records, sel, view, uiW, uiH, insets, maxChars, null );
	}

	//listeners: the engine's pointer listeners (newest first) or null; only a PointerArea's order line uses it
	static String[] infoLines( List<UiRecord> records, int sel, UiConceptView view, float uiW, float uiH, float[] insets,
			int maxChars, List<Object> listeners ) {
		UiRecord r = records.get( sel );
		UiConcepts.Entry e = r.key.isEmpty() ? null : UiConcepts.find( r.key );
		String[] out = new String[INFO_LINES];
		out[0] = r.name + ( r.concept ? "" : " [part]" );
		out[1] = e != null ? e.purpose : "Not in the dictionary yet.";
		out[2] = r.path.isEmpty() ? r.cls + " (no field)" : r.path;
		out[3] = r.cls + "  cam " + r.cameraName + "  L" + r.layer;
		out[4] = "x " + Math.round( r.ui[0] ) + " y " + Math.round( r.ui[1] ) + " w " + Math.round( r.ui[2] ) + " h "
				+ Math.round( r.ui[3] ) + "  (W" + Math.round( uiW ) + " H" + Math.round( uiH ) + ")";
		out[5] = r.kind == UiRecord.Kind.HIT ? UiHits.orderText( r, listeners ) : "inferred " + UiAnchors.brief( UiAnchors.xAnchor( r.ui[0], r.ui[2], uiW, insets[0], insets[2] ) ) + "  "
				+ UiAnchors.brief( UiAnchors.yAnchor( r.ui[1], r.ui[3], uiH, insets[1], insets[3] ) );
		String near = UiAnchors.neighbours( r.ui, neighbourRects( records, sel, view ) );
		out[6] = r.kind == UiRecord.Kind.HIT ? UiHits.describe( r ) : near.isEmpty() ? "next to: nothing" : near;
		out[7] = e == null ? "moves: unknown" : e.moves == 0 ? "moves: nothing" : "moves: " + UiConcepts.movesText( e.moves );
		out[8] = e == null ? "grep: class " + r.cls : "src " + e.srcFile + " \"" + e.srcFind + "\"";
		for (int i = 0; i < out.length; i++) out[i] = UiConcepts.cut( out[i], maxChars );
		return out;
	}

	//The other concepts that could touch the selection: same space (ui or world), on screen, not its own family.
	static List<UiAnchors.Rect> neighbourRects( List<UiRecord> records, int sel, UiConceptView view ) {
		UiRecord self = records.get( sel );
		List<UiAnchors.Rect> out = new ArrayList<>();
		for (int i = 0; i < records.size(); i++) {
			UiRecord o = records.get( i );
			if (i == sel || o.world != self.world || !o.onScreen() || !o.effVisible || !view.isConcept( i )) continue;
			if (isAncestor( records, i, sel ) || view.emphasis( i, sel ) == UiConceptView.Emphasis.CHILD) continue;
			out.add( new UiAnchors.Rect( o.name, o.ui[0], o.ui[1], o.ui[2], o.ui[3] ) );
		}
		return out;
	}

	static boolean isAncestor( List<UiRecord> records, int candidate, int of ) {
		for (int p = records.get( of ).parentIndex; p >= 0; p = records.get( p ).parentIndex) {
			if (p == candidate) return true;
		}
		return false;
	}

	//MEASURE: the two boxes' numbers, nine lines like the info tab. a and b are record indices.
	static String[] measureLines( List<UiRecord> records, int a, int b, float uiW, float uiH, float[] insets, int maxChars ) {
		UiRecord ra = records.get( a );
		UiRecord rb = records.get( b );
		UiMeasure.Result m = UiMeasure.between( ra.ui, rb.ui );
		String[] out = {
				"A: " + ra.name, "B: " + rb.name, "A " + rectText( ra.ui ), "B " + rectText( rb.ui ),
				"x: " + m.dx.text(), "y: " + m.dy.text(),
				"A " + UiMeasure.edgeLine( ra.ui, uiW, uiH, insets ), "B " + UiMeasure.edgeLine( rb.ui, uiW, uiH, insets ),
				"insets L" + Math.round( insets[0] ) + " T" + Math.round( insets[1] ) + " R" + Math.round( insets[2] ) + " B" + Math.round( insets[3] ) };
		for (int i = 0; i < out.length; i++) out[i] = UiConcepts.cut( out[i], maxChars );
		return out;
	}

	private static String rectText( float[] r ) {
		return "x " + Math.round( r[0] ) + " y " + Math.round( r[1] ) + " w " + Math.round( r[2] ) + " h " + Math.round( r[3] );
	}

	//"W160 H355 zoom 9 portrait interfaceSize 0 flipTags false flipToolbar true toolbarMode 1"
	static String header( float uiW, float uiH, float zoom, boolean portrait, int interfaceSize, boolean flipTags,
			boolean flipToolbar, String toolbarMode ) {
		String z = zoom == Math.round( zoom ) ? String.valueOf( Math.round( zoom ) ) : String.format( Locale.ENGLISH, "%.1f", zoom );
		return "W" + Math.round( uiW ) + " H" + Math.round( uiH ) + " zoom " + z + ( portrait ? " portrait" : " landscape" )
				+ " interfaceSize " + interfaceSize + " flipTags " + flipTags + " flipToolbar " + flipToolbar
				+ " toolbarMode " + toolbarMode;
	}

	//What Copy puts on the clipboard: the header, then the info lines.
	static String copyText( String header, String[] lines ) {
		StringBuilder out = new StringBuilder( header );
		for (String line : lines) out.append( '\n' ).append( line );
		return out.toString();
	}

	//The Legend tab: "1 Name" per numbered tag, `rows` lines in all; when there are too many the last line says how many more.
	static String[] legendLines( List<String> entries, int rows, int maxChars ) {
		String[] out = new String[rows];
		boolean overflow = entries.size() > rows;
		int shown = overflow ? rows - 1 : entries.size();
		for (int i = 0; i < rows; i++) {
			if (i < shown) out[i] = UiConcepts.cut( entries.get( i ), maxChars );
			else if (overflow && i == rows - 1) out[i] = "+" + ( entries.size() - shown ) + " more";
			else out[i] = "";
		}
		return out;
	}
}
