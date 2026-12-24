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

import com.shatteredpixel.shatteredpixeldungeon.effects.particles.FlameParticle;
import com.watabou.noosa.Game;
import com.watabou.noosa.Halo;
import com.watabou.noosa.particles.Emitter;

//A brazier's fire: Shattered's flame particles over the bowl and a warm halo that breathes. Like PrisonLevel's torch,
//the halo is a child of the emitter, so it draws in light mode with the flames.
public class HallFlame extends Emitter {

	static final int AMBER = 0xFFB060;
	private static final float BASE = 0.3f, BREATH = 0.06f, SPEED = 5f;

	private final Halo halo;
	private final float phase;

	public HallFlame( float x, float y, float radius ) {
		super();
		pos( x - 1, y, 2, 0 );
		pour( FlameParticle.FACTORY, 0.15f );
		halo = new Halo( radius, AMBER, BASE ).point( x, y + 3 );
		add( halo );
		phase = x * 0.37f + y * 0.11f;
	}

	@Override
	public void update() {
		super.update();
		halo.alpha( BASE + BREATH * (float) Math.sin( Game.timeTotal * SPEED + phase ) );
	}
}
