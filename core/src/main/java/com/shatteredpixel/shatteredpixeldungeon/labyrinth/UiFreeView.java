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
import java.util.List;

//UI inspector: draws the free rectangles as green dashed boxes with their numbers. The dashes are thin blocks on the fine
//camera (one device-density pixel wide), pooled and hidden when unused; the numbers sit on the ui camera.
final class UiFreeView extends Group {

	private static final int GREEN = 0x40FF60;
	private static final int PICKED = 0xD0FFD8;
	private static final int DASHES_PER_SIDE = 10;
	private static final float MIN_DASH = 3f;

	private final Camera fineCam;
	private final float fineZoom;
	private final Group lines = new Group();
	private final Group numbers = new Group();
	private final List<ColorBlock> blocks = new ArrayList<>();
	private final List<BitmapText> texts = new ArrayList<>();

	UiFreeView( Camera fineCam, float fineZoom ) {
		this.fineCam = fineCam;
		this.fineZoom = fineZoom;
		lines.camera = fineCam;
		numbers.camera = PixelScene.uiCamera;
		add( lines );
		add( numbers );
	}

	//rects in ui px; picked = the rect to draw brighter (or -1)
	void show( List<float[]> rects, int picked ) {
		int block = 0;
		for (int i = 0; i < rects.size(); i++) {
			float[] r = rects.get( i );
			int colour = i == picked ? PICKED : GREEN;
			block = dashed( r[0], r[1], r[0] + r[2], r[1], block, colour );
			block = dashed( r[0], r[1] + r[3], r[0] + r[2], r[1] + r[3], block, colour );
			block = dashed( r[0], r[1], r[0], r[1] + r[3], block, colour );
			block = dashed( r[0] + r[2], r[1], r[0] + r[2], r[1] + r[3], block, colour );
			if (i >= texts.size()) {
				BitmapText t = new BitmapText( PixelScene.pixelFont );
				texts.add( t );
				numbers.add( t );
			}
			BitmapText t = texts.get( i );
			t.visible = true;
			t.text( String.valueOf( i + 1 ) );
			t.hardlight( colour );
			t.x = Math.round( r[0] ) + 2;
			t.y = Math.round( r[1] ) + 2;
		}
		for (int i = block; i < blocks.size(); i++) blocks.get( i ).visible = false;
		for (int i = rects.size(); i < texts.size(); i++) texts.get( i ).visible = false;
	}

	void hide() {
		show( new ArrayList<float[]>(), -1 );
	}

	//A horizontal or vertical dashed line (ui px) as thin blocks; returns the next free block slot.
	private int dashed( float x0, float y0, float x1, float y1, int slot, int colour ) {
		boolean horizontal = y0 == y1;
		float length = horizontal ? x1 - x0 : y1 - y0;
		float dash = Math.max( MIN_DASH, length / ( DASHES_PER_SIDE * 2 - 1 ) );
		float zoom = PixelScene.uiCamera.zoom;
		for (float at = 0; at < length; at += dash * 2) {
			float len = Math.min( dash, length - at );
			if (slot >= blocks.size()) {
				ColorBlock b = new ColorBlock( 1, 1, 0xFFFFFFFF );
				b.alpha( 0.95f );
				lines.add( b );
				blocks.add( b );
			}
			ColorBlock b = blocks.get( slot++ );
			float sx = horizontal ? x0 + at : x0;
			float sy = horizontal ? y0 : y0 + at;
			b.visible = true;
			b.x = Math.round( ( sx * zoom - fineCam.x ) / fineZoom );
			b.y = Math.round( ( sy * zoom - fineCam.y ) / fineZoom );
			b.scale.set( horizontal ? Math.max( 1, Math.round( len * zoom / fineZoom ) ) : 1,
					horizontal ? 1 : Math.max( 1, Math.round( len * zoom / fineZoom ) ) );
			b.hardlight( colour );
		}
		return slot;
	}
}
