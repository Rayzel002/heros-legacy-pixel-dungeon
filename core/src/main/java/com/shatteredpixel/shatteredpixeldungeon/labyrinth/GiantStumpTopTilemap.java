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
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.tiles.CustomTilemap;
import com.shatteredpixel.shatteredpixeldungeon.tiles.DungeonWallsTilemap;
import com.watabou.noosa.Tilemap;

//A giant stump's tall top, in customWalls (above characters, like Shattered's statue overhangs). It covers the
//row above the giant and the giant's own top row, so a crack there (GameScene.updateMap) reaches it; only the
//upper row is drawn. It also hides the stock small-stump tops in those cells through
//DungeonWallsTilemap.skipCells, the same public hook Shattered's CrystalSpireSprite uses: no upstream lines.
public class GiantStumpTopTilemap extends CustomTilemap {

	{
		texture = GiantStumps.SHEET;
	}

	private int giantTopLeft() {
		return ( tileY + 1 ) * Dungeon.level.width() + tileX;
	}

	private int frameAt( int column ) {
		return GiantStumps.overFrame( column, Dungeon.level.map[giantTopLeft() + column] );
	}

	@Override
	public Tilemap create() {
		Tilemap v = super.create();
		v.map( new int[]{ frameAt( 0 ), frameAt( 1 ), -1, -1 }, tileW );
		//the walls tilemap is built (and its skip list cleared) before custom walls are created: skip, then redraw
		for (int cell : GiantStumps.wallSkipCells( giantTopLeft(), Dungeon.level.width() )) {
			DungeonWallsTilemap.skipCells.add( cell );
			GameScene.updateMap( cell );
		}
		return v;
	}

	@Override
	protected boolean updateCell( int cell, int[] data ) {
		boolean changed = false;
		for (int column = 0; column < 2; column++) {
			int frame = frameAt( column );
			if (data[column] != frame) {
				data[column] = frame;
				changed = true;
			}
		}
		return changed;
	}
}
