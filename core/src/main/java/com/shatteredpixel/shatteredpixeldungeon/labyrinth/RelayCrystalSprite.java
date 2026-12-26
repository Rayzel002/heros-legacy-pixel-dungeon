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

import com.shatteredpixel.shatteredpixeldungeon.effects.particles.SparkParticle;
import com.shatteredpixel.shatteredpixeldungeon.sprites.PylonSprite;
import com.watabou.noosa.TextureFilm;
import com.watabou.noosa.particles.Emitter;

//A relay crystal's picture: Shattered's pylon stands in until the crystal is drawn (frames 0 idle, 1 active, 2 destroyed). A
//charged crystal shows frame 1 and a slow stream of sparks. It holds no game state and has no update(): charged() is called
//only from the actor thread (RelayCrystal.setLit) and when the sprite is first made.
public class RelayCrystalSprite extends PylonSprite {

	private final Animation dark;
	private final Animation lit;
	private final Animation broken;
	private boolean brokenShown;
	private Emitter sparks;

	public RelayCrystalSprite() {
		super();
		dark = idle;
		TextureFilm frames = new TextureFilm( texture, 10, 20 );
		lit = new Animation( 1, false );
		lit.frames( frames, 1 );
		//the pylon's destroyed frame, shown while spent; its own animation, never the death one
		broken = new Animation( 1, false );
		broken.frames( frames, 2 );
	}

	//The crystal is spent (true) or has recovered (false): the broken frame, no sparks.
	public void spent( boolean on ) {
		brokenShown = on;
		idle = on ? broken : dark;
		idle();
		if (on && sparks != null) sparks.on = false;
	}

	//The crystal lights up (true) or goes dark (false).
	public void charged( boolean on ) {
		idle = brokenShown ? broken : on ? lit : dark;
		idle();
		if (sparks == null) {
			if (!on) return;
			sparks = emitter();
			if (sparks == null) return;
			sparks.autoKill = false;
			sparks.pour( SparkParticle.STATIC, 0.15f );
		}
		sparks.on = on;
	}
}
