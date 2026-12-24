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

import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.tiles.DungeonTileSheet;
import com.watabou.noosa.TextureFilm;
import com.watabou.noosa.Tilemap;

//The six gate fronts and the tops of the statues, braziers and candles, drawn over the fog of war. Shattered's fog
//forces the inner rock cells (rock with rock below and beside) to black, and the gate fronts' two upper rows sit
//exactly on them, so in customWalls (under the fog) the beasts showed black. GameScene.effectOverFog is the engine's
//own way to draw above the fog. The hall is fully revealed, so nothing here needs to be hidden by it.
public class HallPanels {

	private static final int SIZE = 16;

	//Adds the layer to the running scene; a new scene has a new group, so this runs once per scene (a no-op without one).
	public static void addOverFog() {
		Tilemap panels = new Tilemap( HallTiles.PARTS, new TextureFilm( HallTiles.PARTS, SIZE, SIZE ) );
		panels.map( HallTiles.overFog( DungeonTileSheet.tileVariance ), HallLayout.WIDTH );
		GameScene.effectOverFog( panels );
	}
}
