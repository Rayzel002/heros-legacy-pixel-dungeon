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
import com.watabou.utils.ColorMath;
import com.watabou.utils.Random;

//A curse wisp of the Drowned Mother's black water: a big dark-violet blot that drifts up and fades, much slower and
//larger than ShadowParticle.CURSE so that the curse reads as curse and not as dark water.
public class CurseWispParticle extends PixelParticle.Shrinking {

	static final Emitter.Factory FACTORY = new Emitter.Factory() {
		@Override
		public void emit( Emitter emitter, int index, float x, float y ) {
			( (CurseWispParticle) emitter.recycle( CurseWispParticle.class ) ).reset( x, y );
		}
	};

	//Emitter.recycle builds particles through this constructor.
	public CurseWispParticle() {
		super();
	}

	public void reset( float x, float y ) {
		revive();
		this.x = x;
		this.y = y;
		speed.set( Random.Float( -4, 4 ), Random.Float( -16, -8 ) );
		size = 10;
		left = lifespan = 1.2f;
	}

	@Override
	public void update() {
		super.update();
		float p = left / lifespan;
		// alpha: 0 -> 1 -> 0; colour: violet when born, black when it fades
		color( ColorMath.interpolate( 0x000000, 0x5A1470, p ) );
		am = p < 0.5f ? p * p * 4 : ( 1 - p ) * 2;
	}
}
