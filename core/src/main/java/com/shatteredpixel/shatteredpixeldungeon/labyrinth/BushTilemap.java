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

//One dead bush of the town: a single cell showing the standing frame or the broken one of labyrinth_bushes.png
//(frame 0 standing, frame 1 broken). The bush's pixel offset inside its cell comes from TownLayout. Whether it is
//broken lives in TownLevel, so the town is the only thing that is saved; the town rebuilds these on every load.
public class BushTilemap extends CustomTilemap {

	static final String TEXTURE = "environment/custom_tiles/labyrinth_bushes.png";
	static final int STANDING = 0;
	static final int BROKEN = 1;

	{
		texture = TEXTURE;
	}

	BushTilemap place( int x, int y ) {
		setRect( x, y, 1, 1 );
		return this;
	}

	private int index() {
		return BushRules.indexAt( TownLayout.bushCells(), tileY * TownLayout.WIDTH + tileX );
	}

	@Override
	public Tilemap create() {
		Tilemap v = super.create();
		int i = index();
		if (i >= 0) {
			int[] bush = TownLayout.bushes()[i];
			v.x += bush[2];
			v.y += bush[3];
		}
		v.map( new int[] { frameNow() }, 1 );
		return v;
	}

	//Shows the frame for the town's current state. Call on the render thread.
	void refresh() {
		if (vis != null) vis.map( new int[] { frameNow() }, 1 );
	}

	private int frameNow() {
		int i = index();
		boolean broken = i >= 0 && Dungeon.level instanceof TownLevel && ( (TownLevel) Dungeon.level ).bushBroken( i );
		return broken ? BROKEN : STANDING;
	}
}
