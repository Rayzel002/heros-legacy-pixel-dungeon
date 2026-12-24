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

import com.shatteredpixel.shatteredpixeldungeon.effects.particles.ShaftParticle;
import com.shatteredpixel.shatteredpixeldungeon.effects.particles.SnowParticle;
import com.watabou.glwrap.Blending;
import com.watabou.noosa.Game;
import com.watabou.noosa.Group;
import com.watabou.noosa.Halo;
import com.watabou.noosa.Image;
import com.watabou.noosa.particles.Emitter;

import java.util.List;

//Builds the hall's light into the level's two visuals groups (Level.addVisuals draws under the characters,
//addWallVisuals over the wall overhangs). Positions come from HallLights. The mock's light was a posterised lift;
//here it is soft Halos, kept modest, to be tuned on the phone.
public class HallLightVisuals {

	private static final int WARM = 0xFFB060, COLD = 0xC8D8FF;
	private static final float CANDLE_GLOW = 0.28f, NICHE_GLOW = 0.22f, ALTAR_GLOW = 0.3f, STAIR_GLOW = 0.25f;
	private static final float STAIR_GLOW_X = 152, STAIR_GLOW_Y = 312, STAIR_GLOW_RADIUS = 26;
	private static final float DUST_INTERVAL = 0.5f, SHAFT_INTERVAL = 1.4f, SNOW_INTERVAL = 0.25f;
	//Dust turns in the beam: columns 140 to 164, from the roof down to the pool.
	private static final float[] DUST_AREA = { 140, 4, 24, 40 };

	//Under the characters: candles, niches and the cold light and snow of the stair.
	public static void addVisuals( Group visuals ) {
		HallLights.Points p = HallLights.points();
		addGlows( visuals, p.candles, WARM, CANDLE_GLOW );
		addGlows( visuals, p.niches, WARM, NICHE_GLOW );
		visuals.add( new Glow( STAIR_GLOW_X, STAIR_GLOW_Y, STAIR_GLOW_RADIUS, COLD, STAIR_GLOW ) );
		Emitter snow = new Emitter();
		snow.pos( p.snow[0], p.snow[1], p.snow[2], 0 );
		snow.pour( SnowParticle.FACTORY, SNOW_INTERVAL );
		visuals.add( snow );
	}

	//Over the wall overhangs: braziers, the altar's candles and the shaft.
	public static void addWallVisuals( Group walls ) {
		HallLights.Points p = HallLights.points();
		for (float[] f : p.flames) walls.add( new HallFlame( f[0], f[1], f[2] ) );
		addGlows( walls, p.altarCandles, WARM, ALTAR_GLOW );
		Image shaft = new Image( HallTiles.SHAFT );
		shaft.x = p.shaft[0];
		shaft.y = p.shaft[1];
		walls.add( shaft );
		Emitter dust = new Emitter();
		dust.pos( DUST_AREA[0], DUST_AREA[1], DUST_AREA[2], DUST_AREA[3] );
		dust.pour( DustMote.FACTORY, DUST_INTERVAL );
		walls.add( dust );
		Emitter rays = new Emitter();
		rays.pos( DUST_AREA[0], DUST_AREA[1] + DUST_AREA[3], DUST_AREA[2], 0 );
		rays.pour( ShaftParticle.FACTORY, SHAFT_INTERVAL );
		walls.add( rays );
	}

	private static void addGlows( Group group, List<float[]> points, int color, float brightness ) {
		for (float[] pt : points) group.add( new Glow( pt[0], pt[1], pt[2], color, brightness ) );
	}

	//A halo that flickers a little and always draws in light mode.
	private static class Glow extends Group {

		private static final float FLICKER = 0.25f, SPEED = 7f;

		private final Halo halo;
		private final float base;
		private final float phase;

		Glow( float x, float y, float radius, int color, float brightness ) {
			base = brightness;
			halo = new Halo( radius, color, brightness ).point( x, y );
			phase = x * 0.53f + y * 0.29f;
			add( halo );
		}

		@Override
		public void update() {
			super.update();
			halo.alpha( base * ( 1 + FLICKER * (float) Math.sin( Game.timeTotal * SPEED + phase ) ) );
		}

		@Override
		public void draw() {
			Blending.setLightMode();
			super.draw();
			Blending.setNormalMode();
		}
	}
}
