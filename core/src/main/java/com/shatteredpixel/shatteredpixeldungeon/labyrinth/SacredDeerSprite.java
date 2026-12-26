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
import com.watabou.utils.PointF;

//The Sacred Deer: a 34x28 golden fawn on its own sheet (9 columns, 2 rows; art/mobs/sacred_deer.px, exported with
//python tools/pixelart/px.py render art/mobs/sacred_deer.px core/src/main/assets/sprites/sacred_deer.png --columns 9).
//Frames: 0-2 idle (0 rest, 1 glow, 2 ear flick), 3-6 trot, 7-9 antler thrust (7 wind-up, 8 thrust, 9 impact), 10-12 cast (10 gather,
//11 charge, held while a beam is told, 12 release), 13-16 die. The art faces right.
public class SacredDeerSprite extends MobSprite {

	static final String TEXTURE = "sprites/sacred_deer.png";
	static final int FRAME_WIDTH = 34;
	static final int FRAME_HEIGHT = 28;
	static final int FRAMES = 17;

	//Two of the antler tips of frame 12 (sacred_deer.px "BEAM ORIGINS": cell x, y), the starts of his two rays; x is mirrored
	//when he faces left.
	private static final int[][] TIPS = { { 14, 2 }, { 28, 3 } };

	//The slow glow of an awake deer (frames 10, 11) and the release flash of his light landing (frame 12)
	private final Animation alertLoop;
	private final Animation release;
	private boolean alert;

	public SacredDeerSprite() {
		super();

		texture( TEXTURE );

		TextureFilm frames = new TextureFilm( texture, FRAME_WIDTH, FRAME_HEIGHT );

		idle = new Animation( 3, true );
		idle.frames( frames, 0, 0, 0, 1, 0, 0, 2 );

		run = new Animation( 7, true );
		run.frames( frames, 3, 4, 5, 6 );

		attack = new Animation( 15, false );
		attack.frames( frames, 7, 8, 9, 9 );

		die = new Animation( 8, false );
		die.frames( frames, 13, 14, 15, 16 );

		alertLoop = new Animation( 2, true );
		alertLoop.frames( frames, 10, 11 );

		release = new Animation( 12, false );
		release.frames( frames, 12, 12 );

		//texture() shows the whole sheet; a forced play makes the sprite one frame wide before it is first placed
		play( idle, true );
	}

	//Awake, his antlers glow slowly (called from the actor thread); asleep they rest.
	public void alert( boolean on ) {
		alert = on;
		idle();
	}

	@Override
	public void idle() {
		play( alert ? alertLoop : idle );
	}

	//His light lands (frame 12), then back to the glow.
	public void fire() {
		play( release, true );
	}

	//Where one of his two rays starts, in world pixels (called on the actor thread when the beam leaves him).
	public PointF tipWorld( int index ) {
		int[] tip = TIPS[index % TIPS.length];
		float tx = flipHorizontal ? FRAME_WIDTH - 1 - tip[0] : tip[0];
		return new PointF( x + tx + 0.5f, y + tip[1] + 0.5f );
	}

	public static int tipCount() {
		return TIPS.length;
	}

	@Override
	public void onComplete( Animation anim ) {
		super.onComplete( anim );
		if (anim == release) idle();
	}
}
