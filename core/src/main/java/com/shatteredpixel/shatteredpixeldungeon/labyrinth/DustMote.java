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

import com.watabou.noosa.particles.Emitter;
import com.watabou.noosa.particles.PixelParticle;
import com.watabou.utils.Random;

//A speck of gold dust turning slowly in the hall's light shaft: it drifts down for about four seconds, fading in
//and out, drawn in light mode so it glows against the rock.
public class DustMote extends PixelParticle {

	static final int GOLD = 0xFFE2A0;
	static final float LIFESPAN = 4f;

	public static final Emitter.Factory FACTORY = new Emitter.Factory() {
		@Override
		public void emit( Emitter emitter, int index, float x, float y ) {
			( (DustMote) emitter.recycle( DustMote.class ) ).reset( x, y );
		}

		@Override
		public boolean lightMode() {
			return true;
		}
	};

	public DustMote() {
		super();
		color( GOLD );
		lifespan = LIFESPAN;
	}

	public void reset( float x, float y ) {
		revive();
		this.x = x;
		this.y = y;
		left = lifespan;
		size( 1 );
		speed.set( Random.Float( -2f, 2f ), Random.Float( 3f, 6f ) );
	}

	//Brightness over the mote's life: in, hold, out (0 at both ends, 0.8 at most).
	static float fade( float left, float lifespan ) {
		float p = left / lifespan;
		return ( p < 0.5f ? p : 1 - p ) * 1.6f;
	}

	@Override
	public void update() {
		super.update();
		am = fade( left, lifespan );
	}
}
