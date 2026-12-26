/*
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

import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.effects.Speck;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.sprites.MobSprite;
import com.watabou.noosa.Game;
import com.watabou.noosa.Halo;
import com.watabou.noosa.TextureFilm;
import com.watabou.noosa.particles.Emitter;
import com.watabou.utils.PointF;

//The holy brazier of phase two: the broken seal's stump with two blocks hovering above it once it burns (art/mobs/holy_brazier.px,
//frames 0 unlit, 1-4 lit loop, 5 surge). The glow is a Halo and rising light motes in code, never drawn. Lighting it (surge) shows
//the surge frame and a stream of motes to her, then the loop; a reload while lit goes straight to the loop.
public class BrazierSprite extends MobSprite {

	static final String TEXTURE = "sprites/holy_brazier.png";

	private static final float MOTE_INTERVAL = 0.45f;

	private final Animation unlit;
	private final Animation litLoop;
	private final Animation surgeFrame;

	private boolean lit = false;
	//Its state is dark but the ritual's shot has not yet taken its light: read by the render thread only.
	private volatile boolean giveAway = false;

	private Halo halo;
	private Emitter motes;

	//Set by the actor thread (surge), taken by the render thread in update().
	private volatile PointF surgeTarget;
	private boolean surging = false;
	private float surgeClock = 0f;
	private float untilStream = 0f;
	private PointF streamTo;

	public BrazierSprite() {
		super();

		perspectiveRaise = BrazierArt.PERSPECTIVE_RAISE;
		renderShadow = false;

		texture( TEXTURE );
		TextureFilm frames = new TextureFilm( texture, BrazierArt.WIDTH, BrazierArt.HEIGHT );

		unlit = new Animation( 1, false );
		unlit.frames( frames, BrazierArt.FRAME_UNLIT );

		litLoop = new Animation( BrazierArt.LIT_FPS, true );
		litLoop.frames( frames, BrazierArt.FRAME_LIT_FIRST, BrazierArt.FRAME_LIT_FIRST + 1,
				BrazierArt.FRAME_LIT_FIRST + 2, BrazierArt.FRAME_LIT_FIRST + 3 );

		surgeFrame = new Animation( 1, false );
		surgeFrame.frames( frames, BrazierArt.FRAME_SURGE );

		idle = unlit.clone();
		run = idle.clone();
		attack = idle.clone();
		die = idle.clone();
		play( idle );
	}

	@Override
	public void link( Char ch ) {
		super.link( ch );
		renderShadow = false;
	}

	@Override
	public void place( int cell ) {
		if (parent != null) parent.bringToFront( this );
		super.place( cell );
	}

	//It burns (from the pool: a reload, or each turn it acts): loops the lit frames. Does nothing when it already burns.
	public void showLit() {
		apply( BrazierArt.show( lit, true, false ) );
	}

	//Its light has gone to the altar (the ending ritual): the cold stump, no glow. Does nothing when it is already dark. While the
	//ritual's shot plays it keeps burning on screen until the shot has taken its light (update), though its state is dark already.
	public void showUnlit() {
		if (!lit) return;
		if (MotherView.ritualPlaying()) {
			giveAway = true;
			return;
		}
		apply( BrazierArt.show( lit, false, false ) );
	}

	//It was just lit by the prayer: the surge frame and a stream of motes to her (a point in the world), then the loop. Safe to call
	//from the actor thread.
	public void surge( PointF her ) {
		if (BrazierArt.show( lit, true, true ) != BrazierArt.Show.SURGE) return;
		surgeTarget = her;
		apply( BrazierArt.Show.SURGE );
	}

	private void apply( BrazierArt.Show show ) {
		switch (show) {
			case NONE:
				return;
			case UNLIT:
				lit = false;
				idle = unlit.clone();
				idle();
				break;
			case LOOP:
				lit = true;
				idle = litLoop.clone();
				idle();
				break;
			case SURGE:
				lit = true;
				idle = litLoop.clone();
				surging = true;
				surgeClock = 0f;
				play( surgeFrame.clone() );
				break;
		}
		applyGlow();
	}

	@Override
	public void update() {
		super.update();
		ensureGlow();
		if (halo == null) return;

		float spent = giveAway ? spentLight() : 1f;
		halo.visible = visible && lit;
		halo.alpha( BrazierArt.haloBrightness( lit ) * spent );
		motes.on = lit && spent > 0f;
		motes.visible = visible;
		float[] glow = BrazierArt.glowCentre( x, y );
		halo.point( glow[0], glow[1] );
		motes.pos( glow[0] - 3, glow[1] - 2, 6, 3 );

		PointF target = surgeTarget;
		if (target != null) {
			surgeTarget = null;
			streamTo = target;
			untilStream = 0f;
			surgeClock = 0f;
			surging = true;
		}
		if (surging) surgeStep();
	}

	//How much of its light it still shows while the ritual's shot takes it (1 full, 0 gone). When the shot is over, or its light is
	//gone, it turns to the cold stump at last.
	private float spentLight() {
		int cell = ch == null ? -1 : ch.pos;
		float dim = MotherView.ritualPlaying() ? MotherView.standDim( cell ) : 0f;
		if (dim <= 0f) {
			giveAway = false;
			apply( BrazierArt.show( lit, false, false ) );
			return 0f;
		}
		return dim;
	}

	//The surge frame holds for a moment while motes fly from the brazier to her, then the loop starts.
	private void surgeStep() {
		surgeClock += Game.elapsed;
		if (streamTo != null && surgeClock <= BrazierArt.STREAM_TIME) {
			untilStream -= Game.elapsed;
			if (untilStream <= 0f) {
				untilStream = BrazierArt.STREAM_EVERY;
				float[] glow = BrazierArt.glowCentre( x, y );
				float[] at = BrazierArt.streamPoint( glow[0], glow[1], streamTo.x, streamTo.y, surgeClock );
				Emitter mote = GameScene.emitter();
				if (mote != null) {
					mote.pos( at[0] - 2, at[1] - 2, 4, 4 );
					mote.burst( Speck.factory( Speck.LIGHT ), 1 );
				}
			}
		}
		if (surgeClock >= BrazierArt.SURGE_TIME) {
			surging = false;
			streamTo = null;
			if (lit) idle();
		}
	}

	private void ensureGlow() {
		if (halo != null || parent == null || ch == null) return;
		halo = new SealSprite.LightHalo();
		parent.add( halo );
		motes = new Emitter();
		motes.autoKill = false;
		motes.on = false;
		parent.add( motes );
		motes.pour( Speck.factory( Speck.LIGHT ), MOTE_INTERVAL );
		applyGlow();
	}

	//Brightness and radius follow the lit state; the motes rise only while it burns.
	private void applyGlow() {
		if (halo == null) return;
		halo.radius( Math.max( 1f, BrazierArt.haloRadius( lit ) ) );
		halo.alpha( BrazierArt.haloBrightness( lit ) );
		motes.on = lit;
	}

	private void killGlow() {
		if (halo != null) {
			halo.killAndErase();
			halo = null;
		}
		if (motes != null) {
			motes.killAndErase();
			motes = null;
		}
	}

	@Override
	public void kill() {
		super.kill();
		killGlow();
	}

	@Override
	public void killAndErase() {
		killGlow();
		super.killAndErase();
	}

	@Override
	public int blood() {
		return 0xFFFFFF88;
	}
}
