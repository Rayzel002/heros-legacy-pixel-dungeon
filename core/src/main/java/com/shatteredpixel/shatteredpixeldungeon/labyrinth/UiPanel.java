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
import com.watabou.noosa.ColorBlock;
import com.watabou.noosa.Gizmo;
import com.watabou.noosa.Group;
import com.watabou.noosa.GroupMembers;
import com.watabou.noosa.PointerArea;
import com.watabou.utils.PointF;

//UI inspector: the docked text panel (Info and Legend tabs) on the ui camera. It also eats taps over itself, so with Pick
//off they do not reach the map under it. Holds no state beyond what it draws; UiInspector rebuilds it when the text changes.
final class UiPanel extends Group {

	static final int LINES = UiInfo.INFO_LINES;
	private static final float LINE_HEIGHT = 7f;
	private static final float PADDING = 4f;

	private final Group content = new Group();
	private final PointerArea block = new PointerArea( 0, 0, 0, 0 );
	private float[] rect;

	UiPanel() {
		camera = PixelScene.uiCamera;
		block.camera = PixelScene.uiCamera;
		block.blockLevel = PointerArea.ALWAYS_BLOCK;
		add( content );
		add( block );
	}

	static float height() {
		return LINES * LINE_HEIGHT + PADDING;
	}

	//A generous character budget for a line (the narrowest letters are about 3 px); show() trims each line by measuring.
	static int chars( float panelWidth ) {
		return (int)( ( panelWidth - PADDING ) / 3f );
	}

	//the area that eats taps over the panel (the inspector's own, so it is not an "orphan")
	PointerArea blocker() {
		return block;
	}

	float[] rect() {
		return rect == null ? null : rect.clone();
	}

	boolean contains( PointF p ) {
		return rect != null && p.x >= rect[0] && p.x < rect[0] + rect[2] && p.y >= rect[1] && p.y < rect[1] + rect[3];
	}

	void givePriority() {
		block.givePointerPriority();
	}

	void hide() {
		show( null, null );
	}

	//rect and lines null = hidden
	void show( float[] where, String[] lines ) {
		for (Gizmo g : GroupMembers.snapshot( content )) {
			if (g != null) g.destroy();
		}
		content.clear();
		rect = where == null ? null : where.clone();
		block.x = where == null ? 0 : where[0];
		block.y = where == null ? 0 : where[1];
		block.width = where == null ? 0 : where[2];
		block.height = where == null ? 0 : where[3];
		if (where == null || lines == null) return;
		ColorBlock bg = new ColorBlock( 1, 1, 0xFFFFFFFF );
		bg.x = where[0];
		bg.y = where[1];
		bg.scale.set( where[2], where[3] );
		bg.hardlight( 0x000000 );
		bg.alpha( 0.88f );
		content.add( bg );
		for (int i = 0; i < lines.length; i++) {
			BitmapText t = new BitmapText( PixelScene.pixelFont );
			UiText.fit( t, lines[i], where[2] - PADDING );
			t.x = Math.round( where[0] + PADDING / 2f );
			t.y = Math.round( where[1] + PADDING / 2f + i * LINE_HEIGHT );
			t.hardlight( i == 0 ? 0xFFFFFF : 0xC8D0D8 );
			content.add( t );
		}
	}
}
