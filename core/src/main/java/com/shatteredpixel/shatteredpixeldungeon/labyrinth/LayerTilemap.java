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
import com.shatteredpixel.shatteredpixeldungeon.tiles.CustomTilemap;
import com.watabou.noosa.TextureFilm;
import com.watabou.noosa.Tilemap;

//The tilemap a CustomTilemap shows when it builds its own instead of calling CustomTilemap.create(). GameScene.updateMap
//hands every custom tilemap a LEVEL cell; CustomTilemap's own tilemap turns it into a cell of the layer and ignores cells
//outside it, and so does this one (a raw Tilemap would index past a smaller layer and crash in updateVertices). Extend this,
//never Tilemap, for a layer's vis.
public class LayerTilemap extends Tilemap {

	private final int tileX, tileY, tileW, tileH;

	public LayerTilemap( Object tx, TextureFilm film, CustomTilemap layer ) {
		super( tx, film );
		tileX = layer.tileX;
		tileY = layer.tileY;
		tileW = layer.tileW;
		tileH = layer.tileH;
	}

	//This level cell as a cell of a layer at tileX, tileY of tileW x tileH cells, or -1 when it lies outside.
	static int localCell( int cell, int levelWidth, int tileX, int tileY, int tileW, int tileH ) {
		if (cell < 0 || levelWidth <= 0) return -1;
		int x = cell % levelWidth - tileX, y = cell / levelWidth - tileY;
		return x >= 0 && y >= 0 && x < tileW && y < tileH ? y * tileW + x : -1;
	}

	@Override
	public synchronized void updateMapCell( int cell ) {
		int local = Dungeon.level == null ? -1 : localCell( cell, Dungeon.level.width(), tileX, tileY, tileW, tileH );
		if (local >= 0) super.updateMapCell( local );
	}
}
