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

import com.shatteredpixel.shatteredpixeldungeon.sprites.MobSprite;
import com.watabou.noosa.TextureFilm;

//The dying barbarian (2 fps, about 450 ms a frame): frames 0-2 idle (played 0,1,2,1), 3 dying, 4 dead. The texture path lives here, not in Assets.
public class DyingBarbarianSprite extends MobSprite {

	static final String TEXTURE = "sprites/dying_barbarian.png";

	public DyingBarbarianSprite() {
		super();

		texture( TEXTURE );
		TextureFilm film = new TextureFilm( texture, 16, 16 );

		idle = new Animation( 2, true );
		idle.frames( film, 0, 1, 2, 1 );

		die = new Animation( 2, false );
		die.frames( film, 3, 4 );

		run = idle.clone();

		attack = idle.clone();

		idle();
	}

	//The body stays: after the die frames (and when a saved quarry is loaded) the idle loop is the dead frame alone.
	public void lieDown() {
		Animation lying = new Animation( 1, true );
		lying.frames( new TextureFilm( texture, 16, 16 ), 4 );
		idle = lying;
		run = lying;
		attack = lying;
		if (curAnim != die) idle();
	}

	@Override
	public void onComplete( Animation anim ) {
		if (anim == die) {
			//no fade: the body lies there
			lieDown();
			idle();
			return;
		}
		super.onComplete( anim );
	}
}
