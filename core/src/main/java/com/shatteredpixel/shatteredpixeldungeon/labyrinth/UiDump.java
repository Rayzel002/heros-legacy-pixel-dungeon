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

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Date;
import java.util.List;
import java.util.Locale;
import java.util.TimeZone;

//UI inspector: the dump. One JSON file holds everything the inspector knows at one moment: the screen (size, zoom, insets,
//settings, orientation) and every element (rects in three spaces, names, concept, path, purpose, source anchor, inferred anchor
//and neighbours, what it moves with), plus the problems, the free rectangles and a summary of the remembered layouts. The
//viewer and the draw script read these files. Pure: the engine side (UiDumpWriter) fills a Model and saves the text.
final class UiDump {

	private UiDump() {}

	static final int VERSION = 2;
	static final int KEEP = 20;
	private static final String PREFIX = "uidump_";
	private static final String SUFFIX = ".json";

	static final class Model {
		long timeMs;
		String scene = "";
		int depth;
		int gameW, gameH;
		float density, defaultZoom, mainZoom, uiZoom, fineZoom;
		float uiW, uiH;
		float[] insets = new float[4];
		float largeInsetTop;
		int interfaceSize;
		boolean flipTags, flipToolbar, landscapeSetting, portrait;
		String toolbarMode = "";
		String viewMode = "";
		String selection = "";
		List<UiRecord> records = new ArrayList<>();
		UiConceptView view;
		List<UiTreeWalker.Layer> layers = new ArrayList<>();
		boolean truncated;
		List<UiProblems.Problem> problems = new ArrayList<>();
		List<float[]> freeRects = new ArrayList<>();
		int freeW, freeH;
		List<UiRemembered.Layout> remembered = new ArrayList<>();
	}

	//uidump_20251227-094500_s0_160x355_port_flipT_flipB.json
	static String fileName( long timeMs, TimeZone zone, int interfaceSize, int w, int h, boolean portrait, boolean flipTags,
			boolean flipToolbar ) {
		SimpleDateFormat f = new SimpleDateFormat( "yyyyMMdd-HHmmss", Locale.ENGLISH );
		f.setTimeZone( zone );
		return PREFIX + f.format( new Date( timeMs ) ) + "_s" + interfaceSize + "_" + w + "x" + h + ( portrait ? "_port" : "_land" )
				+ ( flipTags ? "_flipT" : "" ) + ( flipToolbar ? "_flipB" : "" ) + SUFFIX;
	}

	//the oldest dump files beyond `keep` (names sort by time); anything that is not a dump is left alone
	static List<String> toDelete( List<String> names, int keep ) {
		List<String> dumps = new ArrayList<>();
		for (String n : names) {
			if (n.startsWith( PREFIX ) && n.endsWith( SUFFIX )) dumps.add( n );
		}
		Collections.sort( dumps );
		return new ArrayList<>( dumps.subList( 0, Math.max( 0, dumps.size() - keep ) ) );
	}

	static String toJson( Model m ) {
		UiDumpJson j = new UiDumpJson();
		j.beginObject();
		j.name( "version" ).num( VERSION );
		j.name( "time" ).num( m.timeMs );
		j.name( "scene" ).str( m.scene );
		j.name( "depth" ).num( m.depth );
		j.name( "game" ).beginObject().name( "width" ).num( m.gameW ).name( "height" ).num( m.gameH )
				.name( "density" ).num( m.density ).endObject();
		j.name( "zoom" ).beginObject().name( "default" ).num( m.defaultZoom ).name( "main" ).num( m.mainZoom )
				.name( "ui" ).num( m.uiZoom ).name( "fine" ).num( m.fineZoom ).endObject();
		j.name( "ui" ).beginObject().name( "w" ).num( m.uiW ).name( "h" ).num( m.uiH ).endObject();
		j.name( "insets" ).rect( m.insets );
		j.name( "largeInsetTop" ).num( m.largeInsetTop );
		j.name( "interfaceSize" ).num( m.interfaceSize );
		j.name( "flipTags" ).bool( m.flipTags );
		j.name( "flipToolbar" ).bool( m.flipToolbar );
		j.name( "toolbarMode" ).str( m.toolbarMode );
		j.name( "landscapeSetting" ).bool( m.landscapeSetting );
		j.name( "orientation" ).str( m.portrait ? "portrait" : "landscape" );
		j.name( "viewMode" ).str( m.viewMode );
		j.name( "selection" ).str( m.selection );
		j.name( "truncated" ).bool( m.truncated );
		layers( j, m );
		elements( j, m );
		problems( j, m );
		j.name( "free" ).beginObject().name( "w" ).num( m.freeW ).name( "h" ).num( m.freeH ).name( "rects" ).beginArray();
		for (float[] r : m.freeRects) j.rect( r );
		j.endArray().endObject();
		j.name( "remembered" ).beginArray();
		for (UiRemembered.Layout l : m.remembered) {
			j.beginObject().name( "w" ).num( l.w ).name( "h" ).num( l.h ).name( "tag" ).str( l.tag ).name( "boss" ).bool( l.boss )
					.name( "obstacles" ).num( l.obstacles.size() ).endObject();
		}
		j.endArray();
		return j.endObject().toString();
	}

	private static void layers( UiDumpJson j, Model m ) {
		j.name( "layers" ).beginArray();
		for (UiTreeWalker.Layer l : m.layers) {
			j.beginObject().name( "n" ).num( l.n ).name( "slot" ).num( l.slot ).name( "name" ).str( l.name ).name( "cls" ).str( l.cls )
					.name( "camera" ).str( l.cameraName ).name( "count" ).num( l.count ).endObject();
		}
		j.endArray();
	}

	private static void problems( UiDumpJson j, Model m ) {
		j.name( "problems" ).beginArray();
		for (UiProblems.Problem p : m.problems) {
			j.beginObject().name( "type" ).str( p.type.name() ).name( "index" ).num( p.index ).name( "other" ).num( p.other )
					.name( "name" ).str( m.records.get( p.index ).name ).name( "reason" ).str( p.reason )
					.name( "key" ).str( p.key( m.records ) ).endObject();
		}
		j.endArray();
	}

	//Which other concepts touch each element (within 2 px), found with a cheap box test first so the exact work only runs for
	//the few that are near; the same answer as UiInfo.neighbourRects + UiAnchors.neighbours.
	private static String[] neighbours( Model m ) {
		String[] out = new String[m.records.size()];
		List<Integer> pool = new ArrayList<>();
		for (int i = 0; i < out.length; i++) {
			UiRecord o = m.records.get( i );
			if (o.onScreen() && o.effVisible && m.view.isConcept( i )) pool.add( i );
		}
		for (int i = 0; i < out.length; i++) {
			UiRecord r = m.records.get( i );
			List<UiAnchors.Rect> near = new ArrayList<>();
			for (int k : pool) {
				UiRecord o = m.records.get( k );
				if (k == i || o.world != r.world || o.ui[0] > r.ui[0] + r.ui[2] + 2 || r.ui[0] > o.ui[0] + o.ui[2] + 2
						|| o.ui[1] > r.ui[1] + r.ui[3] + 2 || r.ui[1] > o.ui[1] + o.ui[3] + 2) continue;
				if (UiInfo.isAncestor( m.records, k, i ) || m.view.emphasis( k, i ) == UiConceptView.Emphasis.CHILD) continue;
				near.add( new UiAnchors.Rect( o.name, o.ui[0], o.ui[1], o.ui[2], o.ui[3] ) );
			}
			out[i] = UiAnchors.neighbours( r.ui, near );
		}
		return out;
	}

	private static void elements( UiDumpJson j, Model m ) {
		String[] near = neighbours( m );
		j.name( "elements" ).beginArray();
		for (int i = 0; i < m.records.size(); i++) {
			UiRecord r = m.records.get( i );
			UiConcepts.Entry e = r.key.isEmpty() ? null : UiConcepts.find( r.key );
			j.beginObject();
			j.name( "i" ).num( i ).name( "layer" ).num( r.layer ).name( "slot" ).num( r.slot ).name( "depth" ).num( r.depth );
			j.name( "parent" ).num( r.parentIndex ).name( "chain" ).str( r.chain ).name( "cls" ).str( r.cls );
			j.name( "name" ).str( r.name ).name( "kind" ).str( r.kind.name() ).name( "camera" ).str( r.cameraName );
			j.name( "world" ).bool( r.world );
			j.name( "rect" ).rect( r.own ).name( "ui" ).rect( r.ui ).name( "screen" ).rect( r.screen );
			j.name( "exists" ).bool( r.exists ).name( "alive" ).bool( r.alive ).name( "active" ).bool( r.active );
			j.name( "visible" ).bool( r.visible ).name( "effVisible" ).bool( r.effVisible ).name( "clipped" ).bool( r.clipped );
			j.name( "concept" ).str( r.concept ? r.name : "" );
			j.name( "isConcept" ).bool( m.view.isConcept( i ) ).name( "conceptParent" ).num( m.view.conceptParent( i ) );
			j.name( "key" ).str( r.key ).name( "path" ).str( r.path );
			j.name( "purpose" ).str( e == null ? "" : e.purpose );
			j.name( "src" ).beginObject().name( "file" ).str( e == null ? "" : e.srcFile ).name( "find" ).str( e == null ? "" : e.srcFind )
					.endObject();
			j.name( "anchor" );
			anchor( j, m, r, near[i] );
			j.name( "moves" ).beginArray();
			if (e != null && e.moves != 0) {
				for (String name : UiConcepts.movesText( e.moves ).split( ", " )) j.str( name );
			}
			j.endArray();
			j.name( "auto" ).bool( r.auto ).name( "text" ).str( r.text ).name( "blockLevel" ).num( r.blockLevel );
			j.name( "effActive" ).bool( r.effActive ).name( "alpha" ).num( r.alpha );
			j.endObject();
		}
		j.endArray();
	}

	//inferred from this one screen: marked as such by the viewer until dumps from other sizes agree
	private static void anchor( UiDumpJson j, Model m, UiRecord r, String neighbours ) {
		j.beginObject().name( "x" ).str( UiAnchors.xAnchor( r.ui[0], r.ui[2], m.uiW, m.insets[0], m.insets[2] ) )
				.name( "y" ).str( UiAnchors.yAnchor( r.ui[1], r.ui[3], m.uiH, m.insets[1], m.insets[3] ) )
				.name( "neighbours" ).str( neighbours )
				.name( "inferred" ).bool( true ).endObject();
	}
}
