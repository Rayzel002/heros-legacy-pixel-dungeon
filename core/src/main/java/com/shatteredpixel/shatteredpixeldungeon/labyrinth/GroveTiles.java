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

import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.levels.Terrain;
import com.shatteredpixel.shatteredpixeldungeon.tiles.CustomTilemap;

import java.util.List;

//The stump grove's sheets (lair 0, the Hornfather's lair), packed by art/dungeon/grove/pack_grove.py. The grove
//sheet has Shattered's tiles layout, so the stock tilemaps draw it; the raised and feature sheets are copies of
//Shattered's with the grove ferns, litter and a cleared statue double in their region-0 slots.
public class GroveTiles {

	static final String TILES = "environment/custom_tiles/labyrinth_grove.png";
	static final String RINGS = "environment/custom_tiles/labyrinth_grove_rings.png";
	static final String RAISED = "environment/custom_tiles/labyrinth_grove_raised.png";
	static final String FEATURES = "environment/custom_tiles/labyrinth_grove_features.png";

	static boolean isGrove( int lair ) {
		return lair == 0;
	}

	static String raisedTex( int lair ) {
		return isGrove( lair ) ? RAISED : Assets.Environment.RAISED_TERRAIN;
	}

	static String featuresTex( int lair ) {
		return isGrove( lair ) ? FEATURES : lair == 1 ? MotherRoomTiles.NAVE_FEATURES : Assets.Environment.TERRAIN_FEATURES;
	}

	//The lairlevel text key (before _name / _desc) for a grove tile, or null when Shattered's own text fits.
	static String tileKey( int terrain ) {
		switch (terrain) {
			case Terrain.EMPTY_DECO: return "split";
			case Terrain.GRASS: return "litter";
			case Terrain.HIGH_GRASS: return "fern";
			case Terrain.FURROWED_GRASS: return "trampled";
			case Terrain.WALL: case Terrain.WALL_DECO: return "trunk";
			case Terrain.STATUE: return "pillar";
			case Terrain.STATUE_SP: return "cracked";
			default: return null;
		}
	}

	//Leaves exactly one of each grove picture, in draw order: rings on the floor, then the small stumps, then the
	//giants' ground (customTiles); the giants' tops in customWalls. None outside the grove. Build and load call it.
	static void ensureLayers( List<CustomTilemap> tiles, List<CustomTilemap> walls, int lair, int width, int height ) {
		GroveRingTilemap.ensure( tiles, lair, width, height );
		GroveStumpTilemap.ensure( tiles, lair, width, height );
		GiantStumpTilemap.ensure( tiles, walls, lair );
	}

	private static int currentLair() {
		return Dungeon.level instanceof LairLevel ? ( (LairLevel) Dungeon.level ).lair() : -1;
	}

	//RaisedTerrainTilemap's texture for the level being shown (//Labyrinth hook).
	public static String raisedTex() {
		return raisedTex( currentLair() );
	}

	//TerrainFeaturesTilemap's texture for the level being shown (//Labyrinth hook).
	public static String featuresTex() {
		return featuresTex( currentLair() );
	}
}
