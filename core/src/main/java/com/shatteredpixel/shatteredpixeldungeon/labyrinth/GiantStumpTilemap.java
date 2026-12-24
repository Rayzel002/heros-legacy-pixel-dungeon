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
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.tiles.CustomTilemap;
import com.watabou.noosa.Tilemap;

import java.util.List;

//A giant stump's ground picture in customTiles: its four see-through quarters over the grove floor and rings
//(the roots around it are GiantStumpSpillTilemap). Frames follow each cell's terrain, so GameScene.updateMap on
//a cracked or split cell re-picks it. Rebuilt on every load.
public class GiantStumpTilemap extends CustomTilemap {

	{
		texture = GiantStumps.SHEET;
	}

	//Leaves exactly one ground picture (in tiles) and one top (in walls) per giant of the lair; none outside the
	//grove. Ground pictures go at the end, after the rings and small stumps, so they lie on top of them.
	static void ensure( List<CustomTilemap> tiles, List<CustomTilemap> walls, int lair ) {
		tiles.removeIf( tile -> tile instanceof GiantStumpTilemap || tile instanceof GiantStumpSpillTilemap );
		walls.removeIf( tile -> tile instanceof GiantStumpTopTilemap );
		if (!GroveTiles.isGrove( lair )) return;
		int w = SanctuaryLayout.lairWidth( lair );
		for (int topLeft : SanctuaryLayout.giantTopLefts( lair )) {
			GiantStumpTilemap ground = new GiantStumpTilemap();
			ground.setRect( topLeft % w, topLeft / w, 2, 2 );
			tiles.add( ground );
			GiantStumpSpillTilemap spill = new GiantStumpSpillTilemap();
			spill.setRect( topLeft % w - 1, topLeft / w, GiantStumps.SPILL_COLUMNS, GiantStumps.SPILL_ROWS );
			tiles.add( spill );
			GiantStumpTopTilemap top = new GiantStumpTopTilemap();
			top.setRect( topLeft % w, topLeft / w - 1, 2, 2 );
			walls.add( top );
		}
	}

	private int topLeft() {
		return tileY * Dungeon.level.width() + tileX;
	}

	private int frameAt( int cell ) {
		int w = Dungeon.level.width();
		return GiantStumps.groundFrame( GiantStumps.quarter( topLeft(), w, cell ), Dungeon.level.map[cell] );
	}

	@Override
	public Tilemap create() {
		Tilemap v = super.create();
		int w = Dungeon.level.width();
		int[] data = new int[tileW * tileH];
		for (int i = 0; i < data.length; i++) data[i] = frameAt( topLeft() + ( i / tileW ) * w + i % tileW );
		v.map( data, tileW );
		return v;
	}

	@Override
	protected boolean updateCell( int cell, int[] data ) {
		int w = Dungeon.level.width();
		int i = ( cell / w - tileY ) * tileW + ( cell % w - tileX );
		int frame = frameAt( cell );
		if (data[i] == frame) return false;
		data[i] = frame;
		return true;
	}

	@Override
	public String name( int tileX, int tileY ) {
		String key = GiantStumps.textKey( terrain( tileX, tileY ) );
		return key == null ? null : Messages.get( this, key + "_name" );
	}

	@Override
	public String desc( int tileX, int tileY ) {
		String key = GiantStumps.textKey( terrain( tileX, tileY ) );
		return key == null ? null : Messages.get( this, key + "_desc" );
	}

	private int terrain( int x, int y ) {
		return Dungeon.level.map[( this.tileY + y ) * Dungeon.level.width() + this.tileX + x];
	}
}
