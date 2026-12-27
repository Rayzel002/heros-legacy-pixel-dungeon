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

import static com.shatteredpixel.shatteredpixeldungeon.labyrinth.UiToggles.Tab;

import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;
import com.watabou.noosa.Camera;
import com.watabou.noosa.Group;
import com.watabou.utils.PointF;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

//UI inspector: the docked panel and everything that can fill it: the text tabs (Info, Legend, Measure), the Tree, the
//Problems list and the Free list, plus the green free-space boxes. UiInspector tells it which tab to show, where, and hands
//it the latest data; it hides the other tabs. Each view has its own tap blocker, kept ahead of the inspector's catcher.
final class UiPanels extends Group {

	//what the inspector knows after a refresh
	static final class Data {
		List<UiRecord> records = new ArrayList<>();
		UiConceptView view;
		List<UiRecord> visible = new ArrayList<>();
		int selIdx = -1, anchorIdx = -1;
		boolean measuring;
		float uiW, uiH;
		float[] insets = new float[4];
		List<String> legend = new ArrayList<>();
		List<String> orphans = new ArrayList<>();
		List<Object> pointerOrder;
		List<UiProblems.Problem> problems = new ArrayList<>();
		//free rectangles for the chosen preset, and the text of the "not seen" note
		List<float[]> freeRects = new ArrayList<>();
		String freeNote = "";
		//what took up room on the ui camera, for Rem
		List<float[]> obstacles = new ArrayList<>();
		//the inspector's own strip and panel: they take room too, but are not part of what Rem keeps
		float[][] chrome = new float[0][];
		//how many problems were hidden as ignored
		int ignored;
	}

	static Data collect( List<UiRecord> records, UiConceptView view, List<UiRecord> visible, int selIdx, int anchorIdx,
			boolean measuring, float uiW, float uiH, List<String> legend, List<String> orphans, List<Object> pointerOrder,
			float[][] chrome, boolean recomputeProblems ) {
		Data d = new Data();
		d.records = records;
		d.view = view;
		d.visible = visible;
		d.selIdx = selIdx;
		d.anchorIdx = anchorIdx;
		d.measuring = measuring;
		d.uiW = uiW;
		d.uiH = uiH;
		d.insets = UiCopy.insets();
		d.legend = legend;
		d.orphans = orphans;
		d.pointerOrder = pointerOrder;
		d.chrome = chrome;
		analyse( d, recomputeProblems );
		return d;
	}

	//Rem: keep what takes up room right now (with the screen size, the settings and whether a boss is up).
	static void remember( List<UiRecord> records, Data d ) {
		boolean boss = false;
		for (UiRecord r : records) boss |= "GameScene.boss".equals( r.key ) && r.effVisible;
		UiRemembered.add( Math.round( d.uiW ), Math.round( d.uiH ), UiToggles.key(), boss, d.obstacles );
		GLog.i( Messages.get( UiPanels.class, "remembered", UiRemembered.count(), UiRemembered.MAX ) );
	}

	//Fills in the problems list and (when free space is on) the free rectangles for the chosen preset.
	//The problems are only worked out when asked (the badge refreshes now and then; the Problems tab, always).
	static void analyse( Data d, boolean recomputeProblems ) {
		if (recomputeProblems) {
			List<UiProblems.Problem> all = UiProblems.find( d.records, d.view, d.uiW, d.uiH );
			d.problems = UiIgnored.real( all, d.records );
			d.ignored = all.size() - d.problems.size();
			UiToggles.problemCount = d.problems.size();
		}
		d.obstacles = UiFreeSpace.obstacles( d.records, d.uiW, d.uiH );
		d.freeRects = new ArrayList<>();
		d.freeNote = "";
		if (!UiToggles.free) return;
		int[] want = UiFreeSpace.PRESETS[UiToggles.preset];
		int w = Math.round( d.uiW ), h = Math.round( d.uiH );
		List<float[]> blocked = new ArrayList<>( d.obstacles );
		for (float[] c : d.chrome) blocked.add( c );
		String note = UiFreeSpace.notSeen( d.records );
		if (UiToggles.allRem) {
			blocked.addAll( UiRemembered.joined( w, h ) );
			int skipped = UiRemembered.otherSizes( w, h );
			if (skipped > 0) note += ( note.isEmpty() ? "" : "; " ) + skipped + " other sizes skipped";
		}
		d.freeRects = UiFreeSpace.find( d.uiW, d.uiH, blocked, want[0], want[1] );
		d.freeNote = note;
	}

	private final UiPanel text = new UiPanel();
	private final UiTreeTab tree;
	private final UiListTab problemsTab;
	private final UiListTab freeTab;
	private final UiFreeView freeView;
	private final UiTreeTab.Host host;
	private Data data = new Data();
	private int freePicked = -1;
	private int problemPicked = -1;

	UiPanels( UiTreeTab.Host host, Camera fineCam, float fineZoom ) {
		this.host = host;
		tree = new UiTreeTab( host );
		problemsTab = new UiListTab( new UiListTab.Pick() {
			@Override
			public void pick( int row ) {
				pickProblem( row );
			}
		}, "problems", Messages.get( UiListTab.class, "nav_problems" ).split( "\\|" ) );
		freeTab = new UiListTab( new UiListTab.Pick() {
			@Override
			public void pick( int row ) {
				if (row >= 0) freePicked = row;
				UiPanels.this.host.changed();
			}
		}, "free", null );
		freeView = new UiFreeView( fineCam, fineZoom );
		add( freeView );
		add( text );
		add( tree.view() );
		add( problemsTab.view() );
		add( freeTab.view() );
	}

	float height( Tab tab, float uiH ) {
		boolean list = tab == Tab.TREE || tab == Tab.PROBLEMS || tab == Tab.FREE;
		return list ? UiTreeLayout.height( UiTreeLayout.rowsPerPage( uiH ) ) : UiPanel.height();
	}

	void hideAll() {
		text.hide();
		tree.hide();
		problemsTab.hide();
		freeTab.hide();
	}

	//Free boxes are drawn whenever free space is on, whichever tab shows.
	void showFreeBoxes( boolean on, List<float[]> rects ) {
		if (!on) {
			freeView.hide();
			return;
		}
		if (freePicked >= rects.size()) freePicked = -1;
		freeView.show( rects, freePicked );
	}

	//rect null = no panel
	void show( Tab tab, float[] rect, Data d ) {
		data = d;
		hideAll();
		if (rect == null) return;
		switch (tab) {
			case TREE:
				tree.update( d.records, d.view, d.visible, d.selIdx, d.uiH );
				tree.show( rect );
				break;
			case PROBLEMS:
				showProblems( rect );
				break;
			case FREE:
				showFree( rect );
				break;
			default:
				text.show( rect, textLines( tab, UiPanel.chars( rect[2] ) ) );
		}
	}

	//a tap on a problem row selects its element; Ok ignores the picked problem for good; Un brings them all back
	private void pickProblem( int row ) {
		if (row == UiListTab.ROW_OK) {
			int at = problemsTab.selectedRow();
			if (at >= 0 && at < data.problems.size()) UiIgnored.add( data.problems.get( at ).key( data.records ) );
			host.changed();
		} else if (row == UiListTab.ROW_UNIGNORE) {
			UiIgnored.unignoreAll();
			host.changed();
		} else if (row >= 0 && row < data.problems.size()) {
			problemPicked = row;
			host.select( data.problems.get( row ).index );
		} else {
			host.changed();
		}
	}

	static void forget() {
		UiRemembered.clear();
		GLog.i( Messages.get( UiPanels.class, "forgotten" ) );
	}

	private void showProblems( float[] rect ) {
		String[] labels = new String[data.problems.size()];
		int selected = -1;
		for (int i = 0; i < labels.length; i++) {
			UiProblems.Problem p = data.problems.get( i );
			labels[i] = p.label( data.records );
			if (selected < 0 && p.index == data.selIdx) selected = i;
		}
		if (problemPicked >= 0 && problemPicked < labels.length && data.problems.get( problemPicked ).index == data.selIdx) selected = problemPicked;
		problemsTab.set( labels, selected, data.uiH,
				data.ignored > 0 ? "  " + Messages.get( UiListTab.class, "ignored", data.ignored ) : "" );
		problemsTab.show( rect );
	}

	private void showFree( float[] rect ) {
		String[] labels = new String[data.freeRects.size() + ( data.freeNote.isEmpty() ? 0 : 1 )];
		for (int i = 0; i < data.freeRects.size(); i++) {
			labels[i] = UiFreeSpace.line( i + 1, data.freeRects.get( i ), data.uiW, data.uiH, data.insets );
		}
		if (!data.freeNote.isEmpty()) labels[labels.length - 1] = Messages.get( UiPanels.class, "not_seen", data.freeNote );
		freeTab.set( labels, freePicked, data.uiH, "" );
		freeTab.show( rect );
	}

	//Info, Measure and Legend: nine lines of text.
	private String[] textLines( Tab tab, int chars ) {
		Data d = data;
		if (tab == Tab.LEGEND) {
			List<String> entries = new ArrayList<>( d.orphans );
			entries.addAll( d.legend );
			return UiInfo.legendLines( entries, UiPanel.LINES, chars );
		}
		if (d.measuring) return UiInfo.measureLines( d.records, d.anchorIdx, d.selIdx, d.uiW, d.uiH, d.insets, chars );
		return UiInfo.infoLines( d.records, d.selIdx, d.view, d.uiW, d.uiH, d.insets, chars, d.pointerOrder );
	}

	void givePriority() {
		text.givePriority();
		tree.view().givePriority();
		problemsTab.view().givePriority();
		freeTab.view().givePriority();
	}

	boolean contains( PointF p ) {
		return text.contains( p ) || tree.view().contains( p ) || problemsTab.view().contains( p ) || freeTab.view().contains( p );
	}

	//the inspector's own pointer areas, which must not be reported as leaks
	Set<Object> ownAreas() {
		Set<Object> out = new HashSet<>();
		out.add( text.blocker() );
		out.add( tree.view().blocker() );
		out.add( problemsTab.view().blocker() );
		out.add( freeTab.view().blocker() );
		return out;
	}

	//Free tab and boxes pick state is per refresh data: forget it when free space is switched off.
	void resetFreePick() {
		freePicked = -1;
	}
}
