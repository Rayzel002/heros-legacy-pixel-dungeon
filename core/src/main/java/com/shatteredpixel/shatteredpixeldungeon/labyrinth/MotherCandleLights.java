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
import com.watabou.glwrap.Blending;
import com.watabou.noosa.Game;
import com.watabou.noosa.Group;
import com.watabou.noosa.Halo;
import com.watabou.noosa.particles.Emitter;
import com.watabou.noosa.particles.PixelParticle;
import com.watabou.utils.Random;

//The glow of her room's floor candles: a small warm halo that flickers over each cluster and a rare ember rising from a
//flame (the tiles are MotherRoomLayers.Candles; the flames are drawn dim, the light is all here). Rebuilt with the scene.
class MotherCandleLights extends Group {

	private static final int LAIR = 1;
	private static final int WARM = 0xFFB060;
	private static final float HALO_RADIUS = 10f, HALO_BRIGHTNESS = 0.16f, FLICKER = 0.2f, FLICKER_SPEED = 8f;
	private static final float EMBER_INTERVAL = 1.6f;

	//The flame tips of each candle tile (x, y within the 16 px tile), the 4 candle tiles of the room atlas (art/dungeon/mother_room/floor_candles.px lit1-lit4).
	private static final int[][][] FLAMES = {
			{ { 7, 5 }, { 2, 6 }, { 12, 6 } },
			{ { 3, 2 }, { 13, 3 }, { 8, 6 } },
			{ { 10, 4 }, { 3, 5 } },
			{ { 11, 2 }, { 1, 3 }, { 6, 6 }, { 12, 10 } }
	};

	MotherCandleLights() {
		int width = SanctuaryLayout.lairWidth( LAIR );
		int size = DungeonTilemap.SIZE;
		for (int cell : SanctuaryLayout.candleCells( LAIR )) {
			int frame = MotherRoomTiles.candleFrame( cell );
			if (frame < 0 || frame >= FLAMES.length) continue;
			float left = ( cell % width ) * size, top = ( cell / width ) * size;
			float cx = 0, cy = 0;
			for (int[] flame : FLAMES[frame]) {
				cx += flame[0];
				cy += flame[1];
				Emitter ember = new Emitter();
				ember.pos( left + flame[0], top + flame[1], 1, 1 );
				//staggered so the clusters never spark together
				ember.pour( Ember.FACTORY, EMBER_INTERVAL + Random.Float( 0.8f ) );
				add( ember );
			}
			int n = FLAMES[frame].length;
			add( new Glow( left + cx / n + 0.5f, top + cy / n + 1f ) );
		}
	}

	//A small halo that flickers and draws in light mode.
	private static class Glow extends Group {

		private final Halo halo;
		private final float phase;

		Glow( float x, float y ) {
			halo = new Halo( HALO_RADIUS, WARM, HALO_BRIGHTNESS ).point( x, y );
			phase = x * 0.53f + y * 0.29f;
			add( halo );
		}

		@Override
		public void update() {
			super.update();
			halo.alpha( HALO_BRIGHTNESS * ( 1 + FLICKER * (float) Math.sin( Game.timeTotal * FLICKER_SPEED + phase ) ) );
		}

		@Override
		public void draw() {
			Blending.setLightMode();
			super.draw();
			Blending.setNormalMode();
		}
	}

	//One warm pixel that drifts up a few pixels and fades.
	public static class Ember extends PixelParticle {

		static final Emitter.Factory FACTORY = new Emitter.Factory() {
			@Override
			public void emit( Emitter emitter, int index, float x, float y ) {
				( (Ember) emitter.recycle( Ember.class ) ).reset( x, y );
			}

			@Override
			public boolean lightMode() {
				return true;
			}
		};

		private static final float LIFESPAN = 0.9f;

		void reset( float x, float y ) {
			reset( x, y, WARM, 1f, LIFESPAN );
			speed.set( Random.Float( -1.5f, 1.5f ), -Random.Float( 5f, 9f ) );
		}

		@Override
		public void update() {
			super.update();
			am = left / lifespan;
		}
	}
}
