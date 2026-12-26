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

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.shatteredpixel.shatteredpixeldungeon.levels.Terrain;
import com.shatteredpixel.shatteredpixeldungeon.tiles.CustomTilemap;

import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

class GroveTilesTest {

	@Test
	void onlyLairZeroIsAGrove() {
		assertTrue( GroveTiles.isGrove( 0 ) );
		for (int lair = 1; lair < SanctuaryRules.LAIRS; lair++) assertFalse( GroveTiles.isGrove( lair ) );
		assertFalse( GroveTiles.isGrove( -1 ) );
	}

	@Test
	void theGroveSwapsTheRaisedAndFeatureSheetsAndNothingElseDoes() {
		assertEquals( GroveTiles.RAISED, GroveTiles.raisedTex( 0 ) );
		assertEquals( GroveTiles.FEATURES, GroveTiles.featuresTex( 0 ) );
		for (int lair = -1; lair < SanctuaryRules.LAIRS; lair++) {
			if (lair == 0) continue;
			assertEquals( Assets.Environment.RAISED_TERRAIN, GroveTiles.raisedTex( lair ) );
			//lair 1 has its own features sheet: the church door's leaf over the stock door overlays
			assertEquals( lair == 1 ? MotherRoomTiles.NAVE_FEATURES : Assets.Environment.TERRAIN_FEATURES, GroveTiles.featuresTex( lair ) );
		}
	}

	private static class Other extends CustomTilemap {
	}

	@Test
	void ensureRingLayerAddsExactlyOne() {
		List<CustomTilemap> tiles = new ArrayList<>();
		Other other = new Other();
		tiles.add( new GroveRingTilemap() );
		tiles.add( other );
		tiles.add( new GroveRingTilemap() );

		GroveRingTilemap.ensure( tiles, 0, 15, 24 );

		int rings = 0;
		for (CustomTilemap tile : tiles) {
			if (!( tile instanceof GroveRingTilemap )) continue;
			rings++;
			assertEquals( 0, tile.tileX );
			assertEquals( 0, tile.tileY );
			assertEquals( 15, tile.tileW );
			assertEquals( 24, tile.tileH );
		}
		assertEquals( 1, rings );
		assertTrue( tiles.contains( other ) );
		//the rings lie on the floor: first in the list, under every other picture
		assertTrue( tiles.get( 0 ) instanceof GroveRingTilemap );
	}

	@Test
	void ensureRingLayerAddsNoneOutsideTheGrove() {
		List<CustomTilemap> tiles = new ArrayList<>();
		tiles.add( new GroveRingTilemap() );

		GroveRingTilemap.ensure( tiles, 2, 15, 16 );

		assertTrue( tiles.isEmpty() );
	}

	@Test
	void ensureTwiceStillLeavesOne() {
		List<CustomTilemap> tiles = new ArrayList<>();
		GroveRingTilemap.ensure( tiles, 0, 15, 24 );
		GroveRingTilemap.ensure( tiles, 0, 15, 24 );

		assertEquals( 1, tiles.size() );
		assertSame( GroveRingTilemap.class, tiles.get( 0 ).getClass() );
	}

	@Test
	void refreshRepicksOnlyTheChangedCell() {
		int w = SanctuaryLayout.lairWidth( 0 ), h = SanctuaryLayout.lairHeight( 0 );
		int[] map = SanctuaryLayout.lairTiles( 0 );
		byte[] variance = new byte[map.length];
		java.util.Arrays.fill( variance, (byte) 80 );
		int[] frames = GroveRings.frames( map, w, h, variance );
		//a fern next to the south wall is trampled: same band, trampled layer
		int fern = 21 * w + 10;
		assertEquals( GroveRings.FERN, frames[fern] / 32 * 32 );
		map[fern] = Terrain.FURROWED_GRASS;

		assertTrue( GroveRings.refresh( frames, map, w, h, variance, fern ) );
		assertEquals( GroveRings.TRAMPLED, frames[fern] / 32 * 32 );
		assertFalse( GroveRings.refresh( frames, map, w, h, variance, fern ) );
		//a stump split into logs keeps the floor's ring under it, the same frame as plain floor there
		int stump = 3 * w + 3;
		map[stump] = Terrain.EMPTY_DECO;
		GroveRings.refresh( frames, map, w, h, variance, stump );
		assertEquals( GroveRings.frame( GroveRings.wallMap( map ), w, h, stump, Terrain.EMPTY, 80 ), frames[stump] );
		assertTrue( frames[stump] >= 0 );
	}

	@Test
	void groveTilesHaveTheirOwnNames() {
		assertEquals( "split", GroveTiles.tileKey( Terrain.EMPTY_DECO ) );
		assertEquals( "litter", GroveTiles.tileKey( Terrain.GRASS ) );
		assertEquals( "fern", GroveTiles.tileKey( Terrain.HIGH_GRASS ) );
		assertEquals( "trampled", GroveTiles.tileKey( Terrain.FURROWED_GRASS ) );
		assertEquals( "trunk", GroveTiles.tileKey( Terrain.WALL ) );
		assertEquals( "trunk", GroveTiles.tileKey( Terrain.WALL_DECO ) );
		assertEquals( "pillar", GroveTiles.tileKey( Terrain.STATUE ) );
		assertEquals( "cracked", GroveTiles.tileKey( Terrain.STATUE_SP ) );
		assertEquals( null, GroveTiles.tileKey( Terrain.EMPTY ) );
		assertEquals( null, GroveTiles.tileKey( Terrain.LOCKED_DOOR ) );
	}

	//Lairs are depth 0. TerrainFeaturesTilemap (stage) and RaisedTerrainTilemap (region) both use (depth-1)/5,
	//which Java truncates towards zero, so the grove sheets' slots in stage/region 0 are the ones drawn.
	@Test
	void lairDepthMapsToStageZero() {
		int depth = 0;
		assertTrue( SanctuaryRules.isSanctuary( depth, SanctuaryRules.FIRST_LAIR_BRANCH ) );
		assertEquals( 0, ( depth - 1 ) / 5 );
		assertEquals( 0, Math.min( ( depth - 1 ) / 5, 4 ) * 16 );
		assertEquals( 0, ( depth - 1 ) / 5 * 8 );
	}
}
