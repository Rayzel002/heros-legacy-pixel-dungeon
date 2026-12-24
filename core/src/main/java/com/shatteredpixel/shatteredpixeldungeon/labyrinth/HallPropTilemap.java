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

import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.watabou.noosa.Image;
import com.watabou.noosa.TextureFilm;

//The hall's solid pieces in customTerrain (above the occlusion, under the characters): the six statues, twelve
//braziers, the altar's lower row and the stair out to the town. It also answers taps for the pictures that live in
//the walls layer (gate fronts, the altar's upper row), because the info window never reads that layer: those cells
//show their own frame here, and the gate fronts carry the beast's name and what it teaches.
public class HallPropTilemap extends HallLayerTilemap {

	@Override
	protected int[] frames( int[] map, byte[] variance ) {
		return HallTiles.props();
	}

	private static int cell( int x, int y ) {
		return y * HallLayout.WIDTH + x;
	}

	@Override
	public Image image( int x, int y ) {
		int frame = HallTiles.infoFrame( cell( x, y ) );
		if (frame < 0) return null;
		Image image = new Image( texture );
		image.frame( new TextureFilm( texture, SIZE, SIZE ).get( frame ) );
		return image;
	}

	@Override
	public String name( int x, int y ) {
		String key = HallTiles.infoKey( cell( x, y ) );
		return key == null ? null : Messages.get( this, "name_" + key );
	}

	@Override
	public String desc( int x, int y ) {
		String key = HallTiles.infoKey( cell( x, y ) );
		return key == null ? null : Messages.get( this, "desc_" + key );
	}
}
