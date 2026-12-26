/*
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

import com.shatteredpixel.shatteredpixeldungeon.tiles.CustomTilemap;
import com.watabou.noosa.Game;
import com.watabou.noosa.TextureFilm;
import com.watabou.noosa.Tilemap;

//The nave's two stone islands (art/dungeon/mother_room/island_border_tiles.px): a dressed-stone dais per island cell, with a left,
//a middle or a right piece by its island neighbours. They pulse with a holy rim while the Mother lives and sit plain after she has
//fallen. The cells are EMPTY_SP (walkable, not stitched to the water, see SanctuaryLayout) and the lair's tile sheet draws that
//floor see-through (labyrinth_nave_tiles.png), so the water shows under and around the dais. Added by MotherRoomTiles.ensureLayers (whole level rect), so a reload never doubles it.
public class IslandTilemap extends CustomTilemap implements MotherRoomTiles.Layer {

	private static final int NONE = -1;

	{
		texture = NaveArt.TEXTURE;
	}

	private int[] frames( boolean motherAlive, boolean alt ) {
		int[] data = new int[tileW * tileH];
		boolean[] islands = new boolean[data.length];
		for (int cell : SanctuaryLayout.islandCells( 1 )) {
			if (cell < islands.length) islands[cell] = true;
		}
		for (int cell = 0; cell < data.length; cell++) {
			data[cell] = NaveArt.islandFrameAt( islands, tileW, cell, motherAlive, alt );
		}
		return data;
	}

	//She still stands (render thread: the pool's own flag, never the mobs).
	private static boolean motherAlive() {
		PoolState pool = DrownedShrine.pool();
		return pool != null && pool.downCell < 0;
	}

	@Override
	public Tilemap create() {
		if (vis != null && vis.alive) vis.killAndErase();
		vis = new LayerTilemap( texture, new TextureFilm( texture, SIZE, SIZE ), this ) {

			private int shown = Integer.MIN_VALUE;

			@Override
			public void update() {
				super.update();
				boolean alive = motherAlive();
				int state = NaveArt.islandState( alive, NaveArt.pulseAlt( Game.timeTotal ) );
				if (state == shown) return;
				shown = state;
				map( frames( alive, state == NaveArt.STATE_LIT1 ), tileW );
			}
		};
		vis.x = tileX * SIZE;
		vis.y = tileY * SIZE + NaveArt.clampDrop( NaveArt.ISLAND_DROP_PX );
		vis.map( frames( motherAlive(), false ), tileW );
		return vis;
	}
}
