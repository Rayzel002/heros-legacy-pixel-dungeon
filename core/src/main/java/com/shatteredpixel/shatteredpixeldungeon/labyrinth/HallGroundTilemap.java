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
import com.shatteredpixel.shatteredpixeldungeon.levels.Terrain;
import com.watabou.noosa.Image;

//The hall's floors by zone (raw entry, steps, polished upper tier) and the special wall faces, in customTiles:
//above the tiles sheet and under the wall shadows. A tap on a prop cell must reach the prop, so the layer shows no
//picture of its own on decoration cells (the info window takes the last picture it finds in customTiles).
public class HallGroundTilemap extends HallLayerTilemap {

	@Override
	protected int[] frames( int[] map, byte[] variance ) {
		return HallTiles.ground( map, variance );
	}

	@Override
	public Image image( int x, int y ) {
		int tile = Dungeon.level.map[( tileY + y ) * Dungeon.level.width() + tileX + x];
		if (tile == Terrain.CUSTOM_DECO || tile == Terrain.CUSTOM_DECO_EMPTY) return null;
		return super.image( x, y );
	}
}
