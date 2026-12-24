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

//The grove's wood rings (GroveRings) over the whole lair, drawn in customTiles: above the floor tiles and under
//the wall shadows, as in the approved mock. Frames come from the level's current map; GameScene.updateMap(cell),
//which Shattered calls after every terrain change (a split stump, a trampled fern), re-picks that cell.
//The level rebuilds this layer on every load, so a save never holds a stale one.
public class GroveRingTilemap extends CustomTilemap {

	{
		texture = GroveTiles.RINGS;
	}

	//Leaves exactly one ring layer, first in the list (under the other pictures), when the lair is the grove;
	//none otherwise.
	static void ensure( List<CustomTilemap> tiles, int lair, int width, int height ) {
		tiles.removeIf( tile -> tile instanceof GroveRingTilemap );
		if (!GroveTiles.isGrove( lair )) return;
		GroveRingTilemap rings = new GroveRingTilemap();
		rings.setRect( 0, 0, width, height );
		tiles.add( 0, rings );
	}

	@Override
	public Tilemap create() {
		Tilemap v = super.create();
		v.map( GroveRings.frames( Dungeon.level.map, tileW, tileH, DungeonTileSheet.tileVariance ), tileW );
		return v;
	}

	@Override
	protected boolean updateCell( int cell, int[] data ) {
		return GroveRings.refresh( data, Dungeon.level.map, tileW, tileH, DungeonTileSheet.tileVariance, cell );
	}
}
