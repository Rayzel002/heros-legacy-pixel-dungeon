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
import com.shatteredpixel.shatteredpixeldungeon.effects.Speck;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.watabou.glwrap.Blending;
import com.watabou.noosa.Game;
import com.watabou.noosa.Halo;
import com.watabou.noosa.MovieClip;
import com.watabou.noosa.TextureFilm;
import com.watabou.noosa.particles.Emitter;
import com.watabou.utils.PointF;

//The freed saint's soul: a pure visual (not a Char, nothing in the game waits for it). It fades in over the remains,
//hovers, opens her arms, then rises two cells and fades out, in additive light like the Sad Ghost, with a soft halo
//behind her and white motes rising from her. Timings are in SoulAscent. A reload mid-ascent simply shows no soul.
public class SaintSoulSprite extends MovieClip {

	static final String TEXTURE = "sprites/saint_soul.png";
	static final int FRAME_WIDTH = 14;
	static final int FRAME_HEIGHT = 16;
	private static final int HALO_COLOR = 0xFFFFFF;
	private static final float HALO_RADIUS = 20f;
	private static final float HALO_SHARE = 0.5f;
	private static final float MOTE_EVERY = 0.12f;

	private final Animation hover;
	private final Animation release;
	private final Halo halo;
	private final Emitter motes;
	private final float startX;
	private final float startY;
	private float clock = 0f;
	private SoulAscent.Stage shown = null;

	//Starts the ascent over this cell; nothing happens when no scene is up.
	public static void rise( int cell ) {
		Emitter motes = GameScene.emitter();
		if (motes == null) return;
		PointF at = DungeonTilemap.tileCenterToWorld( cell );
		Halo halo = new Halo( HALO_RADIUS, HALO_COLOR, 0f ) {
			@Override
			public void draw() {
				Blending.setLightMode();
				super.draw();
				Blending.setNormalMode();
			}
		};
		GameScene.effect( halo );
		GameScene.effect( new SaintSoulSprite( at.x, at.y, halo, motes ) );
	}

	private SaintSoulSprite( float centerX, float centerY, Halo halo, Emitter motes ) {
		super( TEXTURE );
		this.halo = halo;
		this.motes = motes;
		startX = centerX - FRAME_WIDTH / 2f;
		startY = centerY - FRAME_HEIGHT * 0.75f;

		TextureFilm frames = new TextureFilm( texture, FRAME_WIDTH, FRAME_HEIGHT );
		hover = new Animation( 6, true );
		hover.frames( frames, 0, 1, 2, 1 );
		release = new Animation( 6, false );
		release.frames( frames, 3, 4, 5 );
		origin.set( width / 2, height / 2 );
		place( 0f );
	}

	private void place( float lift ) {
		x = startX;
		y = startY - lift;
		halo.point( x + width / 2f, y + height / 2f );
	}

	@Override
	public void update() {
		super.update();
		clock += Game.elapsed;
		if (SoulAscent.over( clock )) {
			finish();
			return;
		}
		SoulAscent.Stage stage = SoulAscent.stage( clock );
		if (stage != shown) {
			shown = stage;
			play( stage == SoulAscent.Stage.RELEASE || stage == SoulAscent.Stage.RISE ? release : hover );
		}
		float alpha = SoulAscent.alpha( clock );
		alpha( alpha );
		halo.alpha( alpha * HALO_SHARE );
		place( SoulAscent.lift( clock ) );
		if (motes != null) {
			motes.pos( x + 2, y + 4, width - 4, height - 6 );
			if (!motes.on && stage != SoulAscent.Stage.FADE_IN) {
				motes.pour( Speck.factory( Speck.LIGHT ), MOTE_EVERY );
			}
		}
	}

	private void finish() {
		if (motes != null) motes.on = false;
		halo.killAndErase();
		killAndErase();
	}

	@Override
	public void draw() {
		Blending.setLightMode();
		super.draw();
		Blending.setNormalMode();
	}
}
