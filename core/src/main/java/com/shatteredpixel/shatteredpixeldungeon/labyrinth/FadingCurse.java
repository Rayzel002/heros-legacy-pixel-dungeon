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
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.levels.Level;
import com.shatteredpixel.shatteredpixeldungeon.tiles.CustomTilemap;
import com.watabou.noosa.Game;
import com.watabou.noosa.Image;
import com.watabou.noosa.TextureFilm;
import com.watabou.noosa.Tilemap;

import java.util.Arrays;

//The flash of a new set of hidden curse tiles: the cursed stone shows faintly for a couple of turns, then fades out (as Tengu's
//traps do). Only a picture: the tiles themselves stay hidden. One permanent layer under the basin's kerb
//(MotherRoomTiles.ensureLayers) that a flash fills; never saved with its picture, so a reload mid-flash simply ends it.
//The actor thread hands over a finished frame array; the render thread swaps it in and fades it (no tilemap is added).
public class FadingCurse extends CustomTilemap implements MotherRoomTiles.Layer {

	private static final float FADE_DURATION = 1f;
	//as solid as the found curse tiles (it is the one look at a new set), glowing the same violet
	private static final float INITIAL_ALPHA = PoolRules.PUDDLE_BASE;

	//The cells of the flash now showing (replaced whole, never changed in place): their curse wisps rise while it lasts.
	private static volatile boolean[] flashingCells = new boolean[0];

	static void publishFlashing( int[] cells, int length ) {
		boolean[] set = new boolean[length];
		for (int cell : cells) if (cell >= 0 && cell < length) set[cell] = true;
		flashingCells = set;
	}

	static boolean flashing( int cell ) {
		boolean[] cells = flashingCells;
		return cell >= 0 && cell < cells.length && cells[cell];
	}

	{
		texture = CurseStone.TEXTURE;
	}

	//Written by the actor thread, read by the render thread.
	private volatile int[] pending = null;
	private volatile int flashId = 0;
	private volatile int fadeId = -1;

	//The frames of a flash of these cells: the cursed stone, tapered against the other flashed cells. Cells off the map are
	//ignored.
	static int[] flashFrames( int[] cells, int length, int width ) {
		boolean[] set = new boolean[length];
		for (int cell : cells) if (cell >= 0 && cell < length) set[cell] = true;
		return CurseStone.frames( set, width );
	}

	//Shows these cells for the given number of turns, then fades them. Does nothing outside her lair.
	static void flash( int[] cells, float turns ) {
		Level level = Dungeon.level;
		if (level == null || cells.length == 0) return;
		FadingCurse layer = null;
		for (CustomTilemap tile : level.customTiles) if (tile instanceof FadingCurse) layer = (FadingCurse) tile;
		if (layer == null) return;
		publishFlashing( cells, layer.tileW * layer.tileH );
		layer.show( flashFrames( cells, layer.tileW * layer.tileH, layer.tileW ), turns );
	}

	private void show( int[] frames, float turns ) {
		final int id = flashId + 1;
		//the id first: the render thread reads it after it sees the frames
		flashId = id;
		pending = frames;
		Actor.addDelayed( new Actor() {

			{
				actPriority = HERO_PRIO + 1;
			}

			@Override
			protected boolean act() {
				Actor.remove( this );
				fadeId = id;
				return true;
			}
		}, turns );
	}

	@Override
	public Tilemap create() {
		if (vis != null && vis.alive) vis.killAndErase();
		vis = new Flash( texture, new TextureFilm( texture, SIZE, SIZE ) );
		vis.x = tileX * SIZE;
		vis.y = tileY * SIZE;
		int[] data = new int[tileW * tileH];
		Arrays.fill( data, -1 );
		vis.map( data, tileW );
		vis.alpha( 0f );
		return vis;
	}

	@Override
	public Image image( int x, int y ) {
		return null;
	}

	//Swaps in a new flash, and fades the one whose turns are up (an older fade never touches a newer flash).
	private class Flash extends LayerTilemap {

		private int showing = -1;

		Flash( Object tx, TextureFilm film ) {
			super( tx, film, FadingCurse.this );
		}

		@Override
		public void update() {
			super.update();
			int[] next = pending;
			if (next != null && next.length == data.length) {
				pending = null;
				showing = flashId;
				System.arraycopy( next, 0, data, 0, data.length );
				alpha( INITIAL_ALPHA );
				updateMap();
			}
			if (showing >= 0) tint( PoolRules.CURSE_GLOW_COLOR, PoolRules.curseGlow( Game.timeTotal ) );
			if (showing >= 0 && fadeId == showing) {
				alpha( Math.max( 0f, alpha() - INITIAL_ALPHA * Game.elapsed / FADE_DURATION ) );
				if (alpha() <= 0f) {
					showing = -1;
					publishFlashing( new int[0], 0 );
					Arrays.fill( data, -1 );
					updateMap();
				}
			}
		}
	}
}
