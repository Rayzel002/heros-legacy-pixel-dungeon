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
import com.shatteredpixel.shatteredpixeldungeon.tiles.DungeonTileSheet;
import com.watabou.noosa.Tilemap;

import java.util.List;

//The grove's small stumps and split logs (GroveStumps) over the whole lair, in customTiles right after the rings,
//so each stump sits on the real floor. GameScene.updateMap(cell) re-picks a cell when a stump cracks or splits.
//No text of its own: a look falls through to LairLevel.tileName. Rebuilt on every load, like the rings.
public class GroveStumpTilemap extends CustomTilemap {

	{
		texture = GroveStumps.SHEET;
	}

	//Leaves exactly one stump layer, straight after the rings (or first when there are none); none outside the grove.
	static void ensure( List<CustomTilemap> tiles, int lair, int width, int height ) {
		tiles.removeIf( tile -> tile instanceof GroveStumpTilemap );
		if (!GroveTiles.isGrove( lair )) return;
		GroveStumpTilemap stumps = new GroveStumpTilemap();
		stumps.setRect( 0, 0, width, height );
		int at = 0;
		for (int i = 0; i < tiles.size(); i++) if (tiles.get( i ) instanceof GroveRingTilemap) at = i + 1;
		tiles.add( at, stumps );
	}

	private int lair() {
		return Dungeon.level instanceof LairLevel ? ( (LairLevel) Dungeon.level ).lair() : -1;
	}

	@Override
	public Tilemap create() {
		Tilemap v = super.create();
		v.map( GroveStumps.frames( Dungeon.level.map, lair(), DungeonTileSheet.tileVariance ), tileW );
		return v;
	}

	@Override
	protected boolean updateCell( int cell, int[] data ) {
		return GroveStumps.refresh( data, Dungeon.level.map, lair(), DungeonTileSheet.tileVariance, cell );
	}
}
