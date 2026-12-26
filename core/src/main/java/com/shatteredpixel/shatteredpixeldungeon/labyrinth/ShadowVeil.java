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

import com.shatteredpixel.shatteredpixeldungeon.tiles.DungeonTilemap;
import com.watabou.noosa.ColorBlock;
import com.watabou.noosa.Group;

//The shadows behind the deer's dark crystals, drawn as a pale darkening of each shadow cell, so the safe ground can be seen. It lives
//in the level's visuals (under the sprites, above the terrain; rebuilt with the scene, nothing saved) and, as the Mother's ward does,
//reads ONLY the volatile list the deer's behaviour publishes (DeerView): never the level's mobs, no terrain and no game state. When
//a new list is published its blocks are shown or hidden: one block exists for every floor cell of his room, made once, so nothing is
//created or freed while the fight runs. It is a plain group of blocks, not a tilemap.
class ShadowVeil extends Group {

	private static final int BLACK = 0xFF000000;

	private final int lairKey;
	private final ColorBlock[] blocks;
	//The list that was drawn last: a new list is a new array, so a reference compare finds it.
	private int[] shown = new int[0];

	ShadowVeil( int lairKey ) {
		this.lairKey = lairKey;
		int lair = DeerRules.LAIR;
		int w = SanctuaryLayout.lairWidth( lair );
		boolean[] room = SanctuaryLayout.gazeRoom( lair );
		blocks = new ColorBlock[room.length];
		for (int cell = 0; cell < room.length; cell++) {
			if (!room[cell]) continue;
			ColorBlock block = new ColorBlock( DungeonTilemap.SIZE, DungeonTilemap.SIZE, BLACK );
			block.x = cell % w * DungeonTilemap.SIZE;
			block.y = cell / w * DungeonTilemap.SIZE;
			block.alpha( DeerRules.SHADOW_ALPHA );
			block.visible = false;
			blocks[cell] = block;
			add( block );
		}
	}

	@Override
	public void update() {
		int[] cells = DeerView.shadows( lairKey );
		if (cells != shown) rebuild( cells );
		super.update();
	}

	private void rebuild( int[] cells ) {
		shown = cells;
		for (ColorBlock block : blocks) if (block != null) block.visible = false;
		for (int cell : cells) if (cell >= 0 && cell < blocks.length && blocks[cell] != null) blocks[cell].visible = true;
	}
}
