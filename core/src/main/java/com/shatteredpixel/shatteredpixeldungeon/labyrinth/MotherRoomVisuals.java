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
import com.shatteredpixel.shatteredpixeldungeon.levels.Terrain;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.tiles.CustomTilemap;
import com.shatteredpixel.shatteredpixeldungeon.tiles.DungeonTileSheet;
import com.shatteredpixel.shatteredpixeldungeon.tiles.DungeonWallsTilemap;
import com.watabou.gltextures.TextureCache;
import com.watabou.glwrap.Texture;
import com.watabou.noosa.Game;
import com.watabou.noosa.Image;
import com.watabou.noosa.TextureFilm;
import com.watabou.noosa.Tilemap;
import com.watabou.noosa.particles.Emitter;
import com.watabou.utils.RectF;

import java.util.Arrays;

//The Mother's room, drawn as Shattered draws CityBossLevel: CustomGroundVisuals in customTiles, CustomTerrainVisuals in
//customTerrain, CustomWallVisuals in customWalls, all over one atlas (MotherRoomTiles.ATLAS). Unlike the city's, a frame is
//re-picked when the map changes (the niche's sealed wall opens), which re-picks the whole room: cheap at its size. Saved with
//the level by class name and rebuilt on load (MotherRoomTiles.ensureLayers), so never rename these classes.
public final class MotherRoomVisuals {

	private MotherRoomVisuals() {}

	abstract static class RoomVisuals extends CustomTilemap implements MotherRoomTiles.Layer {

		{
			texture = MotherRoomTiles.ATLAS;
		}

		protected abstract int frameAt( int[] map, int width, int cell );

		protected int[] frames() {
			int width = Dungeon.level.width();
			int[] map = Dungeon.level.map;
			int[] data = new int[tileW * tileH];
			for (int i = 0; i < data.length; i++) {
				data[i] = frameAt( map, width, ( tileY + i / tileW ) * width + tileX + i % tileW );
			}
			return data;
		}

		@Override
		public Tilemap create() {
			Tilemap v = super.create();
			v.map( frames(), tileW );
			return v;
		}

		@Override
		protected boolean updateCell( int cell, int[] data ) {
			int[] now = frames();
			if (Arrays.equals( now, data )) return false;
			System.arraycopy( now, 0, data, 0, data.length );
			return true;
		}

		protected int terrainAt( int tileX, int tileY ) {
			return Dungeon.level.map[( this.tileY + tileY ) * Dungeon.level.width() + this.tileX + tileX];
		}
	}

	private static boolean alt( int cell ) {
		return DungeonTileSheet.getVisualWithAlts( DungeonTileSheet.RAISED_WALL, cell ) != DungeonTileSheet.RAISED_WALL;
	}

	//The church floor, with the bronze ring and the basin's collar baked in (CityBossLevel.CustomGroundVisuals).
	public static class CustomGroundVisuals extends RoomVisuals {

		@Override
		protected int frameAt( int[] map, int width, int cell ) {
			return MotherRoomTiles.groundFrame( map, width, cell );
		}

		//a tap on stone shows the floor; on the pond, its water (PondWater)
		@Override
		public Image image( int tileX, int tileY ) {
			return terrainAt( tileX, tileY ) == Terrain.WATER ? null : super.image( tileX, tileY );
		}

		//only a look: water may still spread over her stone as anywhere else
		@Override
		public boolean allowWater( int tileX, int tileY ) {
			return true;
		}
	}

	//The basin's kerb, the walls' faces with their icons, pilasters and windows, the saints and the floor candles
	//(CityBossLevel.CustomTerrainVisuals, which holds the city's statues).
	public static class CustomTerrainVisuals extends RoomVisuals {

		@Override
		protected int frameAt( int[] map, int width, int cell ) {
			return MotherRoomTiles.terrainFrame( map, width, cell, alt( cell ), MotherView.altarLit(), MotherView.altarBeat() );
		}

		//The altar's lit state is the pool's until the ritual's own clock takes over (RitualVisual): a rebuilt scene starts right.
		@Override
		public Tilemap create() {
			RitualVisual.syncAltar();
			return super.create();
		}

		//walls, saints and her door answer a tap; the kerb and the candles are pictures over the floor
		@Override
		public Image image( int tileX, int tileY ) {
			int terrain = terrainAt( tileX, tileY );
			boolean solid = terrain == Terrain.WALL || terrain == Terrain.STATUE || DungeonTileSheet.doorTile( terrain );
			return solid ? super.image( tileX, tileY ) : null;
		}
	}

	//The walls' tops and overhangs, above characters (CityBossLevel.CustomWallVisuals). Shattered's statue overhang is skipped
	//over her saints through DungeonWallsTilemap.skipCells, the public hook CrystalSpireSprite uses.
	public static class CustomWallVisuals extends RoomVisuals {

		@Override
		protected int frameAt( int[] map, int width, int cell ) {
			return MotherRoomTiles.wallFrame( map, width, cell );
		}

		@Override
		public Tilemap create() {
			Tilemap v = super.create();
			//the walls tilemap is built (and its skip list cleared) before custom walls are created: skip, then redraw
			for (int cell : MotherRoomTiles.statueOverhangCells( Dungeon.level.map, Dungeon.level.width() )) {
				DungeonWallsTilemap.skipCells.add( cell );
				GameScene.updateMap( cell );
			}
			return v;
		}

		@Override
		public Image image( int tileX, int tileY ) {
			return null;
		}
	}

	//The pond's darker depth, faint (its alpha is code's, the atlas cells are opaque), over the curse and under the kerb.
	public static class BasinDepth extends RoomVisuals {

		@Override
		protected int frameAt( int[] map, int width, int cell ) {
			return MotherRoomTiles.depthFrame( cell % width, cell / width );
		}

		@Override
		public Tilemap create() {
			Tilemap v = super.create();
			v.alpha( MotherRoomTiles.DEPTH_ALPHA );
			return v;
		}

		@Override
		public Image image( int tileX, int tileY ) {
			return null;
		}
	}

	//The pond's violet-umber water over the basin square (the ground's collar keeps it to the round pond). The
	//level's water is one SkinnedBlock for the whole level (GameScene), so her room's own water is a tilemap that scrolls
	//the same way: its texture repeats and each quarter's frame slides 5 px a second.
	public static class PondWater extends CustomTilemap implements MotherRoomTiles.Layer {

		{
			texture = MotherRoomTiles.WATER;
		}

		@Override
		public Tilemap create() {
			if (vis != null && vis.alive) vis.killAndErase();
			TextureCache.get( texture ).wrap( Texture.REPEAT, Texture.REPEAT );
			vis = new Scrolling( texture, new TextureFilm( texture, SIZE, SIZE ), this );
			vis.x = tileX * SIZE;
			vis.y = tileY * SIZE;
			int[] data = new int[tileW * tileH];
			for (int i = 0; i < data.length; i++) data[i] = MotherRoomTiles.waterFrame( tileX + i % tileW, tileY + i / tileW );
			vis.map( data, tileW );
			return vis;
		}

		@Override
		public Image image( int x, int y ) {
			int cell = ( tileY + y ) * Dungeon.level.width() + tileX + x;
			return Dungeon.level.map[cell] == Terrain.WATER ? super.image( x, y ) : null;
		}

		private static class Scrolling extends LayerTilemap {

			private final TextureFilm film;
			private final float[] tops = new float[4];
			private float seconds = 0f;

			Scrolling( Object tx, TextureFilm film, CustomTilemap layer ) {
				super( tx, film, layer );
				this.film = film;
				for (int i = 0; i < tops.length; i++) tops[i] = film.get( i ).top;
			}

			@Override
			public void update() {
				super.update();
				if (!Emitter.freezeEmitters) seconds += Game.elapsed;
				float shift = MotherRoomTiles.waterScroll( seconds ) / texture.height;
				for (int i = 0; i < tops.length; i++) {
					RectF frame = film.get( i );
					float height = frame.height();
					frame.top = tops[i] + shift;
					frame.bottom = frame.top + height;
				}
				updateMap();
			}
		}
	}
}
