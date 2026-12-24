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
import com.watabou.noosa.Tilemap;

//The roots spreading out around a giant stump, in customTiles (above the rings, below characters): a 4x3 window
//from one column left of the giant to one right, down to the row below it (GiantStumps.spillFrame). A frame shows
//only on passable floor, so GameScene.updateMap on a cell that changes re-picks it. No text of its own: a look
//falls through to the level's floor text. GiantStumpTilemap.ensure adds one per giant.
public class GiantStumpSpillTilemap extends CustomTilemap {

	{
		texture = GiantStumps.SPILL_SHEET;
	}

	//The frame for window cell i (row-major); none off the map.
	private int frameAt( int i ) {
		int col = i % tileW, row = i / tileW;
		int cell = GiantStumps.spillCell( col, row, tileX, tileY, Dungeon.level.width(), Dungeon.level.height() );
		return cell < 0 ? -1 : GiantStumps.spillFrame( col, row, Dungeon.level.map[cell] );
	}

	@Override
	public Tilemap create() {
		Tilemap v = super.create();
		int[] data = new int[tileW * tileH];
		for (int i = 0; i < data.length; i++) data[i] = frameAt( i );
		v.map( data, tileW );
		return v;
	}

	@Override
	protected boolean updateCell( int cell, int[] data ) {
		int w = Dungeon.level.width();
		int i = ( cell / w - tileY ) * tileW + ( cell % w - tileX );
		int frame = frameAt( i );
		if (data[i] == frame) return false;
		data[i] = frame;
		return true;
	}
}
