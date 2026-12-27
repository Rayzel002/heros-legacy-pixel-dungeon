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

import static com.shatteredpixel.shatteredpixeldungeon.labyrinth.UiToggles.*;

import com.badlogic.gdx.Input;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.scenes.PixelScene;
import com.watabou.input.KeyEvent;
import com.watabou.input.PointerEvent;
import com.watabou.noosa.Camera;
import com.watabou.noosa.Game;
import com.watabou.noosa.Group;
import com.watabou.noosa.PointerArea;
import com.watabou.utils.DeviceCompat;
import com.watabou.utils.PointF;
import com.watabou.utils.Signal;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

//Debug-only UI inspector (plan: docs/labyrinth/ui-inspector-plan-v2.md): outlines the game scene as named concepts, folds
//small parts into them and explains the one you tap. Toggled from the debug menu's World page or F10; while off, nothing
//of it exists. A full-screen catcher at the front of the pointer stack swallows taps ("Pick" off shrinks it to the strip).
//Windows opened later draw above the outlines: the overlay is not re-fronted, because the actor thread walks the scene
//members unlocked and a reorder could break it. Taps still win (the catcher renews its priority).
final class UiInspector extends Group {

	private static final int WALK_EVERY_FRAMES = 15;
	private static final int PROBLEMS_EVERY_FRAMES = 60;
	private static final long LONG_PRESS_MS = 400;
	private static final float TAP_SLOP = 3f;
	//what survives a scene switch (the group itself does not)
	private static boolean on;
	private static UiInspector instance;
	private static Camera fineCam;
	private static float fineZoom = 1f;
	private static Signal.Listener<KeyEvent> keys;

	static boolean isOn() {
		return on;
	}

	static boolean isToggleKey( int code ) {
		return code == Input.Keys.F10;
	}

	static void toggle() {
		if (!DeviceCompat.isDebug()) return;
		if (on) {
			on = false;
			UiCaptureDriver.cancel();
			teardown();
		} else if (Game.scene() instanceof GameScene && PixelScene.uiCamera != null) {
			on = true;
			build();
		}
	}

	//Called when the game scene is built again: the old overlay died with the old scene.
	static void reinstall() {
		UiCaptureDriver.recover();
		if (!on) return;
		if (!DeviceCompat.isDebug() || !( Game.scene() instanceof GameScene ) || PixelScene.uiCamera == null) {
			on = false;
			teardown();
			return;
		}
		build();
	}

	private static void build() {
		teardown();
		fineZoom = DeviceCompat.isDesktop() ? 1f : Math.max( 1, Math.round( Game.density ) );
		fineCam = Camera.add( Camera.createFullscreen( fineZoom ) );
		instance = new UiInspector();
		instance.camera = PixelScene.uiCamera;
		Game.scene().add( instance );
		keys = new Signal.Listener<KeyEvent>() {
			@Override
			public boolean onSignal( KeyEvent event ) {
				return instance != null && Game.scene() instanceof GameScene && instance.onKey( event );
			}
		};
		KeyEvent.addKeyListener( keys );
	}

	private static void teardown() {
		if (keys != null) {
			KeyEvent.removeKeyListener( keys );
			keys = null;
		}
		releaseCamera();
		UiInspector old = instance;
		instance = null;
		if (old != null) {
			old.remove();
			old.destroy();
		}
	}

	private static void releaseCamera() {
		if (fineCam != null) {
			Camera.remove( fineCam );
			fineCam = null;
		}
	}

	// ---- the overlay ----

	private final UiBoxView boxView;
	private final UiStripView stripView = new UiStripView();
	private final Catcher catcher;
	private final UiPanels panels;
	private final UiChanges changes = new UiChanges();
	//Find opened a window over the inspector: it eats no taps until that window is gone
	private boolean suspended;

	//the last refresh, for taps and for keys
	private List<UiRecord> records = new ArrayList<>();
	private List<UiRecord> visible = new ArrayList<>();
	private List<Integer> shownIdx = new ArrayList<>();
	private UiConceptView view = new UiConceptView( records );
	private UiInspectRules.Strip strip;
	private float[] panel;
	private int selIdx = -1;
	private int anchorIdx = -1;
	//the panel keeps its place while you work in it (taps on its rows); it re-docks on a tap on the map, Up and Exp
	private boolean dockLocked;
	private float[] dockSel;
	private UiPanels.Data data = new UiPanels.Data();
	private UiTreeWalker.Result lastResult;
	private int[] counts = new int[0];
	private int layerTotal;
	private String layerName = "";
	private String stripKey = "";
	private int frames;
	private int problemsAt = -PROBLEMS_EVERY_FRAMES;
	private boolean dirty = true;
	private float lastTapX = -100, lastTapY = -100;
	//Hit mode: the engine's pointer listeners, newest first (null = unreadable, so draw order is used), and the
	//listeners that are PointerAreas outside the scene tree
	private List<Object> pointerOrder;
	private List<String> orphans = new ArrayList<>();
	private UiBoxView.Frame lastFrame;

	private UiInspector() {
		boxView = new UiBoxView( fineCam, fineZoom );
		add( boxView );
		add( stripView );
		catcher = new Catcher();
		add( catcher );
		panels = new UiPanels( new UiTreeTab.Host() {
			@Override
			public void select( int recordIndex ) {
				UiInspector.this.select( recordIndex );
				dockLocked = true;
			}

			@Override
			public void changed() {
				stripKey = "";
				dirty = true;
			}

			@Override
			public void suspend() {
				suspended = true;
				catcher.fit( 0, 0, 0, 0 );
				panels.hideAll();
			}
		}, fineCam, fineZoom );
		add( panels );
	}

	//The scene destroys its members when it ends (death, title, rankings): the listener and camera go with the overlay.
	//`on` stays set, so reinstall() brings the inspector back in the next game scene.
	@Override
	public void destroy() {
		if (instance == this) {
			instance = null;
			if (keys != null) {
				KeyEvent.removeKeyListener( keys );
				keys = null;
			}
			releaseCamera();
		}
		super.destroy();
	}

	@Override
	public void update() {
		super.update();
		if (!on || instance != this) return;
		if (suspended) {
			if (GameScene.showingWindow()) return;
			suspended = false;
			stripKey = "";
			dirty = true;
		}
		frames++;
		boolean tick = frames % WALK_EVERY_FRAMES == 0;
		if (dirty || ( ( !freeze || UiCaptureDriver.running() ) && tick )) {
			dirty = false;
			refresh();
		} else if (freeze && flash && lastFrame != null && changes.anyActive( lastFrame.now ) && !changes.anyActive( Game.realTime )) {
			//frozen: nothing refreshes, so a lit flash is put out on a timer
			lastFrame.now = Game.realTime;
			boxView.show( lastFrame );
		}
		//a window opened later must not trap taps, even while frozen
		if (tick) {
			catcher.givePointerPriority();
			panels.givePriority();
		}
	}

	private void refresh() {
		UiTreeWalker.Result result = UiScan.walk( Game.scene(), this, particles );
		lastResult = result;
		records = result.records;
		view = new UiConceptView( records );
		layerTotal = result.layers.size();
		if (layer >= layerTotal) layer = -1;
		layerName = layer < 0 ? "" : result.layers.get( layer ).name;
		counts = UiInspectRules.layerCounts( records, layerTotal, mode, showHidden );
		visible = UiInspectRules.filter( records, viewMode == ViewMode.LAYERS ? layer : -1, mode, showHidden );
		selIdx = selSig.isEmpty() ? -1 : view.find( selSig );
		anchorIdx = anchorSig.isEmpty() ? -1 : view.find( anchorSig );
		shownIdx = UiShown.choose( records, visible, view, selIdx, anchorIdx );
		readPointers( result );
		if (flash) changes.update( records, view, Game.realTime );
		else changes.clear();

		Camera ui = PixelScene.uiCamera;
		layoutChrome();
		//the problems badge is refreshed about once a second; the Problems tab keeps them current
		boolean problemsNow = tab == Tab.PROBLEMS || frames - problemsAt >= PROBLEMS_EVERY_FRAMES;
		if (problemsNow) problemsAt = frames;
		data = UiPanels.collect( records, view, visible, selIdx, anchorIdx, measuring(), ui.width, ui.height, boxView.legend(), orphans,
				pointerOrder, keepOuts(), problemsNow );
		UiBoxView.Frame frame = new UiBoxView.Frame();
		frame.records = records;
		frame.shown = shownIdx;
		frame.view = view;
		frame.sel = selIdx;
		frame.keepOuts = keepOuts();
		frame.changes = changes;
		frame.now = Game.realTime;
		frame.flash = flash;
		if (measuring()) frame.rulers = UiMeasure.between( records.get( anchorIdx ).ui, records.get( selIdx ).ui ).rulers;
		boxView.show( frame );
		lastFrame = frame;
		updateStrip( result.truncated );
		if (UiCaptureDriver.running()) UiCaptureDriver.afterRefresh( () -> dumpNow() );
	}

	private void dumpNow() {
		UiDumpWriter.dump( records, view, lastResult, data, selIdx, fineZoom );
	}

	//Hit mode only: the real listener order, and the leaked (orphan) areas.
	private void readPointers( UiTreeWalker.Result result ) {
		pointerOrder = hit ? UiPointers.listeners() : null;
		Set<Object> known = new java.util.HashSet<>( result.areas );
		known.add( catcher );
		known.addAll( panels.ownAreas() );
		orphans = hit ? UiPointers.orphanLines( pointerOrder, known ) : new ArrayList<String>();
	}

	private boolean measuring() {
		return measure && anchorIdx >= 0 && selIdx >= 0 && anchorIdx != selIdx;
	}

	// ---- strip and panel ----

	private String viewLabel() {
		if (UiCaptureDriver.running()) return UiCaptureDriver.progress();
		if (selIdx >= 0 && selIdx < records.size()) return records.get( selIdx ).name;
		if (viewMode == ViewMode.LAYERS) {
			return layer < 0 ? msg( "all_label", layerTotal )
					: msg( "layer_label", layer, layerTotal - 1, UiConcepts.cut( layerName, 10 ) );
		}
		return msg( viewMode == ViewMode.CONCEPTS ? "view_concepts" : "view_parts" );
	}

	//The strip's rows and the panel's place, which the labels must keep clear of.
	private void layoutChrome() {
		Camera ui = PixelScene.uiCamera;
		UiToggles.optionPages = UiInspectRules.optionPageCount( ui.width );
		if (optionsPage >= optionPages) optionsPage = 0;
		strip = UiInspectRules.stripLayout( edge, ui.width, ui.height, collapsed, more, optionsPage );
		panel = null;
		boolean hasSel = selIdx >= 0 && selIdx < records.size();
		if (!collapsed && ( tab == Tab.INFO ? hasSel : tab != Tab.OFF )) {
			float[] sel = hasSel ? records.get( selIdx ).ui : new float[]{ 0, ui.height / 2f, 0, 0 };
			if (dockLocked && dockSel != null) sel = dockSel;
			else dockSel = sel.clone();
			panel = UiInspectRules.panelPlace( sel, ui.width, ui.height, edge, strip.h, panels.height( tab, ui.height ) );
		}
	}

	private float[][] keepOuts() {
		return panel == null ? new float[][]{ { strip.x, strip.y, strip.w, strip.h } }
				: new float[][]{ { strip.x, strip.y, strip.w, strip.h }, panel };
	}

	private void updateStrip( boolean truncated ) {
		Camera ui = PixelScene.uiCamera;
		panels.showFreeBoxes( free, data.freeRects );
		panels.show( tab, panel, data );
		int overflow = Math.max( 0, shownIdx.size() - UiBoxView.MAX_BOXES ) + ( truncated ? 1 : 0 );
		final String label = viewLabel();
		String key = UiToggles.key() + "|" + label + "|" + overflow + "|" + orphans.size();
		if (key.equals( stripKey )) return;
		stripKey = key;
		catcher.fit( pick ? 0 : strip.x, pick ? 0 : strip.y, pick ? ui.width : strip.w, pick ? ui.height : strip.h );
		stripView.rebuild( strip, new UiStripView.Texts() {
			@Override
			public String text( String id ) {
				return UiToggles.text( id, label );
			}

			@Override
			public boolean lit( String id ) {
				return UiToggles.lit( id );
			}
		}, ( overflow > 0 ? msg( "note", overflow ) + " " : "" ) + ( orphans.isEmpty() ? "" : msg( "orphans", orphans.size() ) ),
				edge == UiInspectRules.Edge.TOP );
	}

	private static String msg( String key, Object... args ) {
		return Messages.get( UiInspector.class, key, args );
	}

	// ---- actions ----

	private void select( int index ) {
		selSig = index < 0 ? "" : view.sig( index );
		selIdx = index;
	}

	//A strip button was tapped (or its key). State changes redraw on the next update.
	private void press( String id ) {
		dockLocked = false;
		if (!UiToggles.toggle( id )) {
			switch (id) {
				case UiInspectRules.UP:      up(); break;
				case UiInspectRules.EXP:     expand(); break;
				case UiInspectRules.COPY:    UiCopy.copy( records, selIdx, view, anchorIdx ); break;
				case UiInspectRules.MEASURE:
					//the current selection becomes point A; the next tap is point B
					measure = !measure;
					anchorSig = measure && selIdx >= 0 ? view.sig( selIdx ) : "";
					break;
				case UiInspectRules.REM:     UiPanels.remember( records, data ); break;
				case UiInspectRules.DUMP:    dumpNow(); break;
				case UiInspectRules.CAPTURE: UiCaptureDriver.begin(); break;
				case UiInspectRules.FORGET:  UiPanels.forget(); break;
				case UiInspectRules.CLOSE:   on = false; UiCaptureDriver.cancel(); teardown(); return;
				default: return;
			}
		}
		stripKey = "";
		dirty = true;
	}

	//Up: select the parent and fold it back; nothing selected: fold all. Layers view: previous layer.
	private void up() {
		if (viewMode == ViewMode.LAYERS) {
			layer = UiInspectRules.nextLayer( counts, layer, -1 );
		} else if (selIdx < 0) {
			expandedSigs.clear();
		} else {
			int parent = view.up( selIdx );
			if (parent >= 0) {
				expandedSigs.remove( view.sig( parent ) );
				select( parent );
			}
		}
	}

	//Exp: open the selection (concept children, else parts); nothing selected: one level deeper. Layers view: next layer.
	private void expand() {
		if (viewMode == ViewMode.LAYERS) {
			layer = UiInspectRules.nextLayer( counts, layer, 1 );
		} else if (selIdx >= 0) {
			if (!view.children( selIdx ).isEmpty()) expandedSigs.add( view.sig( selIdx ) );
		} else {
			for (int i : view.expandAll( UiShown.indices( view, expandedSigs ) )) expandedSigs.add( view.sig( i ) );
		}
	}

	// ---- input ----

	private final class Catcher extends PointerArea {
		private long downAt;

		Catcher() {
			super( 0, 0, PixelScene.uiCamera.width, PixelScene.uiCamera.height );
			camera = PixelScene.uiCamera;
			blockLevel = ALWAYS_BLOCK;
		}

		void fit( float x, float y, float w, float h ) {
			this.x = x;
			this.y = y;
			this.width = w;
			this.height = h;
		}

		//only the first finger counts: a second finger's down must not restart the long-press clock
		@Override
		protected void onPointerDown( PointerEvent event ) {
			if (curEvent == event) downAt = Game.realTime;
		}

		@Override
		protected void onClick( PointerEvent event ) {
			if (strip == null) return;
			PointF p = PixelScene.uiCamera.screenToCamera( (int)event.current.x, (int)event.current.y );
			//a drag is not a tap
			float moved = Math.max( Math.abs( event.current.x - event.start.x ), Math.abs( event.current.y - event.start.y ) );
			if (moved / PixelScene.uiCamera.zoom > TAP_SLOP) return;
			String id = strip.cellAt( p.x, p.y );
			if (id != null) {
				press( id );
			} else if (pick && !panels.contains( p )) {
				tapMap( p.x, p.y, Game.realTime - downAt >= LONG_PRESS_MS );
			}
		}
	}

	//A tap picks the whole concept (in Hit mode: the PointerArea under it); tapping the same spot again steps down the
	//stack; a long press picks the smallest part. With Ms on, the first pick is point A and later picks are point B.
	private void tapMap( float x, float y, boolean longPress ) {
		dockLocked = false;
		int picked;
		if (longPress) {
			picked = view.partAt( visible, x, y );
		} else {
			List<Integer> stack = hit ? UiHits.stack( records, x, y, pointerOrder ) : view.hitStack( shownIdx, x, y );
			picked = UiConceptView.pick( stack, selIdx, UiConceptView.sameSpot( x, y, lastTapX, lastTapY ) );
		}
		if (measure && anchorIdx < 0 && picked >= 0) anchorSig = view.sig( picked );
		select( picked );
		lastTapX = x;
		lastTapY = y;
		stripKey = "";
		dirty = true;
	}

	//[ is Up, ] is Exp, A deselects, Esc deselects, then drops the measure anchor, then closes. Everything else passes on
	//(F10 and F9 are DebugMenu's).
	private boolean onKey( KeyEvent event ) {
		if (suspended) return false;
		int code = event.code;
		boolean ours = code == Input.Keys.LEFT_BRACKET || code == Input.Keys.RIGHT_BRACKET
				|| code == Input.Keys.A || code == Input.Keys.ESCAPE;
		if (!ours) return false;
		if (!event.pressed) {
			if (code == Input.Keys.LEFT_BRACKET) press( UiInspectRules.UP );
			else if (code == Input.Keys.RIGHT_BRACKET) press( UiInspectRules.EXP );
			else if (code == Input.Keys.A || selIdx >= 0) {
				select( -1 );
				stripKey = "";
				dirty = true;
			} else if (!anchorSig.isEmpty()) {
				anchorSig = "";
				stripKey = "";
				dirty = true;
			} else press( UiInspectRules.CLOSE );
		}
		return true;
	}
}
