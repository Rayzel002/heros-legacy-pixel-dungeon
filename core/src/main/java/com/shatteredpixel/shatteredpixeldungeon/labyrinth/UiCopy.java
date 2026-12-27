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
import com.shatteredpixel.shatteredpixeldungeon.SPDSettings;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.scenes.PixelScene;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;
import com.watabou.noosa.Camera;
import com.watabou.noosa.Game;
import com.watabou.utils.RectF;

import java.util.List;

//UI inspector: Copy. Puts the header and the info lines of the selection (uncut) on the clipboard and in the log
//(adb logcat -s UiInspector), and says so in the game log. The clipboard can fail on a thread or device without one;
//the log line always has the text.
final class UiCopy {

	private UiCopy() {}

	//{left, top, right, bottom} safe insets in ui pixels
	static float[] insets() {
		RectF i = ( (PixelScene) Game.scene() ).getCommonInsets();
		return new float[]{ i.left, i.top, i.right, i.bottom };
	}

	//anchor: the MEASURE anchor (-1 if none); its numbers are copied too
	static void copy( List<UiRecord> records, int sel, UiConceptView view, int anchor ) {
		if (sel < 0 || sel >= records.size()) {
			GLog.w( Messages.get( UiCopy.class, "none" ) );
			return;
		}
		Camera ui = PixelScene.uiCamera;
		String header = UiInfo.header( ui.width, ui.height, ui.zoom, !PixelScene.landscape(), SPDSettings.interfaceSize(),
				SPDSettings.flipTags(), SPDSettings.flipToolbar(), SPDSettings.toolbarMode() );
		String text = UiInfo.copyText( header,
				UiInfo.infoLines( records, sel, view, ui.width, ui.height, insets(), Integer.MAX_VALUE ) );
		if (anchor >= 0 && anchor != sel && anchor < records.size()) {
			text = UiInfo.copyText( text, UiInfo.measureLines( records, anchor, sel, ui.width, ui.height, insets(), Integer.MAX_VALUE ) );
		}
		try {
			Gdx.app.getClipboard().setContents( text );
		} catch (RuntimeException e) {
			//no clipboard here: the log line below still has it
		}
		Gdx.app.log( "UiInspector", text );
		GLog.i( Messages.get( UiCopy.class, "done" ) );
	}
}
