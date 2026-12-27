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

import com.badlogic.gdx.files.FileHandle;
import com.shatteredpixel.shatteredpixeldungeon.SPDSettings;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;
import com.watabou.utils.DeviceCompat;
import com.shatteredpixel.shatteredpixeldungeon.ShatteredPixelDungeon;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.scenes.PixelScene;
import com.shatteredpixel.shatteredpixeldungeon.ui.Toolbar;
import com.watabou.noosa.Game;
import com.watabou.utils.FileUtils;

//UI inspector (debug only): runs UiCapture's state machine against the real settings. It changes the interface size and the
//flips the way the settings window does (a size change resets the scene, a flip re-lays out the tags or the toolbar), and
//always puts the player's own settings back: at the end, on cancel, on any error, and, from the file written before the first
//change, if the game was closed in the middle. Everything is static, because a size change rebuilds the scene and the
//inspector with it; the new inspector carries on from the next refresh.
final class UiCaptureDriver {

	private UiCaptureDriver() {}

	private static final String RESTORE_FILE = "ui-dumps/restore.txt";
	private static final int SETTLE_REFRESHES = 2;
	private static UiCapture.Machine machine;
	private static boolean fileChecked;

	static boolean running() {
		return machine != null && machine.running();
	}

	//what the strip shows while it runs
	static String progress() {
		if (machine == null) return "";
		return GameScene.showingWindow() ? Messages.get( UiCaptureDriver.class, "close_windows" ) : machine.progress();
	}

	//Start (or, when already running, cancel).
	static void begin() {
		if (running()) {
			cancel();
			return;
		}
		if (!UiCapture.mayStart( machine, GameScene.showingWindow() )) {
			//a restore that never finished is tried again instead; an open window is asked to be closed
			if (machine != null && machine.restorePending()) restore( machine.retryRestore() );
			else GLog.w( Messages.get( UiCaptureDriver.class, "close_windows" ) );
			return;
		}
		UiCapture.Combo original = new UiCapture.Combo( SPDSettings.interfaceSize(), SPDSettings.flipTags(), SPDSettings.flipToolbar() );
		boolean big = Math.min( Game.width / PixelScene.MIN_WIDTH_FULL, Game.height / PixelScene.MIN_HEIGHT_FULL ) >= 2 * Game.density;
		try {
			FileUtils.getFileHandle( RESTORE_FILE ).writeString( UiCapture.serialize( original ), false );
		} catch (Exception e) {
			//no restore file: the in-memory restore still works
		}
		machine = new UiCapture.Machine( UiCapture.combos( big, original.flipToolbar ), original, SETTLE_REFRESHES );
	}

	//Called after every inspector refresh; `dump` writes the dump of what is on screen now.
	static void afterRefresh( Runnable dump ) {
		//the scene rebuild would close an open window, so nothing changes until the windows are closed
		if (!running() || GameScene.showingWindow()) return;
		try {
			UiCapture.Action a = machine.tick();
			if (a.kind == UiCapture.Kind.APPLY) apply( a.combo );
			else if (a.kind == UiCapture.Kind.DUMP) dump.run();
			else if (a.kind == UiCapture.Kind.RESTORE) restore( a );
		} catch (Throwable t) {
			cancel();
		}
	}

	static void cancel() {
		if (machine == null) return;
		restore( machine.cancel() );
	}

	//Early: when a game starts or loads (Labyrinth.reset), before any game scene exists, so only the settings are put back and
	//the scene about to be built simply uses them.
	static void recoverEarly() {
		try {
			if (DeviceCompat.isDebug() && machine == null) recoverFromFile( false );
		} catch (RuntimeException | LinkageError e) {
			//no engine here (a unit test), or nothing to recover
		}
	}

	//Gets the player's settings back if a restore is pending (a failed one, or one from a game that was closed mid-capture).
	static void recover() {
		if (machine != null) {
			//a capture in progress is not interrupted by the scene rebuilding under it
			if (!machine.running()) restore( machine.retryRestore() );
			return;
		}
		recoverFromFile( true );
	}

	private static void recoverFromFile( boolean mayResetScene ) {
		if (fileChecked) return;
		try {
			FileHandle f = FileUtils.getFileHandle( RESTORE_FILE );
			if (!f.exists()) {
				fileChecked = true;
				return;
			}
			UiCapture.Combo combo = UiCapture.parse( f.readString() );
			if (combo != null) set( combo, mayResetScene );
			f.delete();
			fileChecked = true;
		} catch (Exception e) {
			//nothing to recover
		}
	}

	private static void restore( UiCapture.Action a ) {
		if (a.kind != UiCapture.Kind.RESTORE) return;
		try {
			set( a.combo, true );
			machine.restored();
			FileUtils.getFileHandle( RESTORE_FILE ).delete();
		} catch (Throwable t) {
			//still pending: the next reinstall tries again
		}
	}

	private static void apply( UiCapture.Combo c ) {
		set( c, true );
	}

	//Same calls as WndSettings: a new interface size resets the scene, a flip only re-lays out.
	private static void set( UiCapture.Combo c, boolean mayResetScene ) {
		boolean sizeChanged = SPDSettings.interfaceSize() != c.size;
		SPDSettings.flipTags( c.flipTags );
		SPDSettings.flipToolbar( c.flipToolbar );
		SPDSettings.interfaceSize( c.size );
		if (!mayResetScene) return;
		if (sizeChanged) {
			ShatteredPixelDungeon.seamlessResetScene();
		} else if (Game.scene() instanceof GameScene) {
			GameScene.layoutTags();
			Toolbar.updateLayout();
		}
	}
}
