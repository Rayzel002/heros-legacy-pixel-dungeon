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

//The living crystal (the Sacred Deer's brood; the class keeps its saved name): a floating pane drawn in art/mobs/living_crystal.px.
//Sheet of 15 frames of 16x16: idle 0-3, run 4-7, attack 8-10, die 11-14.
public class CrystalFawnSprite extends MobSprite {

	static final String TEXTURE = "sprites/living_crystal.png";
	static final int FRAME = 16;
	static final int FRAMES = 15;

	public CrystalFawnSprite() {
		super();
		texture( TEXTURE );

		TextureFilm frames = new TextureFilm( texture, FRAME, FRAME );

		idle = new Animation( 5, true );
		idle.frames( frames, 0, 1, 2, 3, 2, 1 );

		run = new Animation( 11, true );
		run.frames( frames, 4, 5, 6, 7 );

		attack = new Animation( 15, false );
		attack.frames( frames, 8, 9, 10 );

		die = new Animation( 12, false );
		die.frames( frames, 11, 12, 13, 14 );

		//texture() resets the frame to the whole sheet; force idle so the sprite is one cell wide before it is placed
		play( idle, true );
	}
}
