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

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.files.FileHandle;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.SPDSettings;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.scenes.PixelScene;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;
import com.watabou.noosa.Camera;
import com.watabou.noosa.Game;
import com.watabou.utils.FileUtils;
import com.watabou.utils.PlatformSupport;

import java.util.ArrayList;
import java.util.List;
import java.util.TimeZone;

//UI inspector (debug only): "Dmp". Gathers the screen and settings into a UiDump.Model, writes it as
//ui-dumps/uidump_<time>_s<size>_<W>x<H>_<port|land>[_flipT][_flipB].json, keeps the newest 20, and tells where it went (game log
//and `adb logcat -s UiInspector`). On a phone the file is in the app's files folder: see docs/labyrinth/UI-MAP.md for adb.
final class UiDumpWriter {

	private UiDumpWriter() {}

	private static final String DIR = "ui-dumps";

	static void dump( List<UiRecord> records, UiConceptView view, UiTreeWalker.Result result, UiPanels.Data data, int selIdx,
			float fineZoom ) {
		Camera ui = PixelScene.uiCamera;
		UiDump.Model m = new UiDump.Model();
		m.timeMs = System.currentTimeMillis();
		m.scene = Game.scene() == null ? "" : Game.scene().getClass().getSimpleName();
		m.depth = Dungeon.depth;
		m.gameW = Game.width;
		m.gameH = Game.height;
		m.density = Game.density;
		m.defaultZoom = PixelScene.defaultZoom;
		m.mainZoom = Camera.main == null ? 0 : Camera.main.zoom;
		m.uiZoom = ui.zoom;
		m.fineZoom = fineZoom;
		m.uiW = ui.width;
		m.uiH = ui.height;
		m.insets = UiCopy.insets();
		m.largeInsetTop = Game.platform.getSafeInsets( PlatformSupport.INSET_LRG ).scale( 1f / PixelScene.defaultZoom ).top;
		m.interfaceSize = SPDSettings.interfaceSize();
		m.flipTags = SPDSettings.flipTags();
		m.flipToolbar = SPDSettings.flipToolbar();
		m.toolbarMode = SPDSettings.toolbarMode();
		m.landscapeSetting = SPDSettings.landscape();
		m.portrait = Game.width < Game.height;
		m.viewMode = UiToggles.viewMode.name();
		m.selection = selIdx >= 0 && selIdx < records.size() ? records.get( selIdx ).name : "";
		m.records = records;
		m.view = view;
		m.layers = result.layers;
		m.truncated = result.truncated;
		m.problems = data.problems;
		m.freeRects = data.freeRects;
		int[] want = UiFreeSpace.PRESETS[UiToggles.preset];
		m.freeW = want[0];
		m.freeH = want[1];
		m.remembered = UiRemembered.sameSize( Math.round( ui.width ), Math.round( ui.height ) );
		String name = UiDump.fileName( m.timeMs, TimeZone.getDefault(), m.interfaceSize, Math.round( m.uiW ), Math.round( m.uiH ),
				m.portrait, m.flipTags, m.flipToolbar );
		save( name, UiDump.toJson( m ) );
	}

	private static void save( String name, String json ) {
		try {
			FileHandle file = FileUtils.getFileHandle( DIR + "/" + name );
			file.writeString( json, false, "UTF-8" );
			prune();
			String where = file.path();
			try {
				where = file.file().getAbsolutePath();
			} catch (RuntimeException e) {
				//not a plain file on this platform: the relative path will do
			}
			GLog.i( Messages.get( UiDumpWriter.class, "saved", name ) );
			Gdx.app.log( "UiInspector", "dump " + where );
		} catch (Exception e) {
			GLog.w( Messages.get( UiDumpWriter.class, "failed", e.getMessage() ) );
		}
	}

	//only the newest UiDump.KEEP dumps stay
	private static void prune() {
		FileHandle[] files = FileUtils.getFileHandle( DIR ).list();
		List<String> names = new ArrayList<>();
		for (FileHandle f : files) names.add( f.name() );
		for (String doomed : UiDump.toDelete( names, UiDump.KEEP )) FileUtils.getFileHandle( DIR + "/" + doomed ).delete();
	}
}
