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

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.tiles.DungeonTilemap;
import com.badlogic.gdx.graphics.Pixmap;
import com.watabou.glwrap.Texture;
import com.watabou.gltextures.SmartTexture;
import com.watabou.gltextures.TextureCache;
import com.watabou.noosa.Game;
import com.watabou.noosa.Image;

//One footprint in the town snow: a small code-drawn shadow that fades out and is then reused.
public class Footprint extends Image {

	private float remaining;

	public Footprint() {
		super( stampTexture() );
		hardlight( FootprintRules.COLOR );
		origin.set( width / 2f, height / 2f );
	}

	//white pixels whose alpha is the stamp mask; hardlight tints them, alpha() fades them
	private static SmartTexture stampTexture() {
		SmartTexture tx = TextureCache.create( "labyrinth_footprint", FootprintRules.STAMP_LENGTH, FootprintRules.STAMP_WIDTH );
		float[][] mask = FootprintRules.stampMask();
		Pixmap bitmap = tx.bitmap;
		//already painted on an earlier call
		if ((bitmap.getPixel( 1, 1 ) & 0xFF) != 0) return tx;
		for (int row = 0; row < mask.length; row++) {
			for (int col = 0; col < mask[row].length; col++) {
				bitmap.drawPixel( col, row, 0xFFFFFF00 | Math.round( mask[row][col] * 255f ) );
			}
		}
		tx.bitmap( bitmap );
		tx.filter( Texture.NEAREST, Texture.NEAREST );
		return tx;
	}

	//cell is the cell the hero left; (dx, dy) is the step just taken; side is this foot's
	//centre from the cell centre, from FootprintRules.pair.
	public void reset( int cell, int dx, int dy, float[] side ) {
		revive();
		float size = DungeonTilemap.SIZE;
		float cx = (cell % Dungeon.level.width() + 0.5f) * size + side[0];
		float cy = (cell / Dungeon.level.width() + 0.5f) * size + side[1];
		x = cx - width / 2f;
		y = cy - height / 2f;
		angle = FootprintRules.angle( dx, dy );
		remaining = FootprintRules.LIFETIME;
		alpha( FootprintRules.alpha( remaining ) );
	}

	@Override
	public void update() {
		super.update();
		remaining -= Game.elapsed;
		if (remaining <= 0f) {
			kill();
		} else {
			alpha( FootprintRules.alpha( remaining ) );
		}
	}
}
