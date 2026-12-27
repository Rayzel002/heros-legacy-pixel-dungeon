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

//UI inspector: draws the control strip on the ui camera, from a layout and some texts. No state of
//its own: UiInspector tells it what to show and rebuilds it only when something changed.
final class UiStripView extends Group {

	interface Texts {
		String text( String id );

		boolean lit( String id );
	}

	//note may be empty.
	void rebuild( UiInspectRules.Strip strip, Texts texts, String note, boolean noteBelow ) {
		for (Gizmo g : GroupMembers.snapshot( this )) {
			if (g != null) g.destroy();
		}
		clear();
		camera = PixelScene.uiCamera;
		for (UiInspectRules.Cell c : strip.cells) addCell( c, texts );
		if (!note.isEmpty()) {
			BitmapText t = new BitmapText( note, PixelScene.pixelFont );
			t.measure();
			t.x = Math.round( strip.x );
			t.y = Math.round( noteBelow ? strip.y + strip.h + 1 : strip.y - t.height() - 1 );
			add( t );
		}
	}

	private void addCell( UiInspectRules.Cell c, Texts texts ) {
		add( block( c.x, c.y, c.w, c.h, texts.lit( c.id ) ? 0x3A6A8A : 0x101820, 0.85f ) );
		BitmapText t = new BitmapText( PixelScene.pixelFont );
		UiText.fit( t, texts.text( c.id ), c.w - 2 );
		t.x = Math.round( c.x + ( c.w - t.width() ) / 2f );
		t.y = Math.round( c.y + ( c.h - t.height() ) / 2f );
		add( t );
	}

	private static ColorBlock block( float x, float y, float w, float h, int rgb, float alpha ) {
		ColorBlock b = new ColorBlock( 1, 1, 0xFFFFFFFF );
		b.x = x;
		b.y = y;
		b.scale.set( w, h );
		b.hardlight( rgb );
		b.alpha( alpha );
		return b;
	}
}
