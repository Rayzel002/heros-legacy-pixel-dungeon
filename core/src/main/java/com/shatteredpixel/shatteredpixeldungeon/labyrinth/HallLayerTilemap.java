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

//One layer of the Sanctuary hall's pictures: a full-level tilemap over labyrinth_hall_parts.png whose frames
//HallTiles works out. The hall's terrain never changes, so a layer is drawn once. Layers are rebuilt on every
//build and load (HallTiles.ensureLayers), never trusted from a save.
public abstract class HallLayerTilemap extends CustomTilemap {

	{
		texture = HallTiles.PARTS;
		setRect( 0, 0, HallLayout.WIDTH, HallLayout.HEIGHT );
	}

	//The layer's frame per cell (-1 draws nothing).
	protected abstract int[] frames( int[] map, byte[] variance );

	@Override
	public Tilemap create() {
		Tilemap v = super.create();
		v.map( frames( Dungeon.level.map, DungeonTileSheet.tileVariance ), tileW );
		return v;
	}
}
