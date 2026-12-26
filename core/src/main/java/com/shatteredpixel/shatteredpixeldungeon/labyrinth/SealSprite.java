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

import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.effects.Speck;
import com.shatteredpixel.shatteredpixeldungeon.effects.particles.BlastParticle;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.sprites.MobSprite;
import com.watabou.glwrap.Blending;
import com.watabou.noosa.Game;
import com.watabou.noosa.Halo;
import com.watabou.noosa.MovieClip;
import com.watabou.noosa.TextureFilm;
import com.watabou.noosa.audio.Sample;
import com.watabou.noosa.particles.Emitter;
import com.watabou.noosa.tweeners.PosTweener;
import com.watabou.utils.PointF;

//A seal of the Drowned Mother's cage: a worn stele (art/mobs/mother_seal.px, frames 0 whole and dim, 1 struck and lit, 2 broken)
//with its orb of holy light floating above it (art/mobs/mother_seal_orb.px, a separate 4-frame spin). The glow is a Halo and
//rising light motes in code, never drawn. The orb is made the first time the sprite is updated on screen, and goes when the
//stele breaks: it flies to her (flyTo) if the cage asks for that, else it fades out after a moment.
public class SealSprite extends MobSprite {

	static final String TEXTURE = "sprites/mother_seal.png";
	static final String ORB_TEXTURE = "sprites/mother_seal_orb.png";

	private static final int ORB_FPS = 7;
	private static final float MOTE_INTERVAL = 0.35f;
	private static final float FLIGHT_TIME = 0.4f;
	//The orb waits this long after the stele breaks for the cage to send it; then it goes out on its own.
	private static final float LINGER = 1.0f;
	private static final float TRAIL_EVERY = 0.04f;

	private final Animation dimIdle;
	private final Animation litIdle;

	private boolean lit = false;
	private boolean broken = false;
	private float sinceBroken = 0f;

	private MovieClip orb;
	private Halo halo;
	private Emitter motes;

	//Set by the actor thread (flyTo), taken by the render thread in update().
	private volatile PointF flightTarget;
	private volatile Runnable flightDone;
	private boolean flying = false;
	private float untilTrail = 0f;

	public SealSprite() {
		super();

		perspectiveRaise = SealArt.PERSPECTIVE_RAISE;
		renderShadow = false;

		texture( TEXTURE );

		TextureFilm frames = new TextureFilm( texture, SealArt.STELE_WIDTH, SealArt.STELE_HEIGHT );

		dimIdle = new Animation( 1, false );
		dimIdle.frames( frames, SealArt.frame( false, true ) );
		idle = dimIdle.clone();

		litIdle = new Animation( 1, false );
		litIdle.frames( frames, SealArt.frame( true, true ) );

		run = idle.clone();
		attack = idle.clone();

		die = new Animation( 1, false );
		die.frames( frames, SealArt.frame( false, false ) );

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

	//The seal is struck (lit) or dim again.
	public void light( boolean value ) {
		if (broken || lit == value) return;
		lit = value;
		idle = ( value ? litIdle : dimIdle ).clone();
		idle();
		applyGlow();
	}

	@Override
	public void play( Animation anim ) {
		if (anim == die) {
			broken = true;
			turnTo( ch.pos, ch.pos + 1 );
			emitter().burst( BlastParticle.FACTORY, 20 );
			Sample.INSTANCE.play( Assets.Sounds.BLAST );
			if (motes != null) motes.on = false;
			if (halo != null) halo.alpha( 0f );
		}
		super.play( anim );
	}

	//The orb flies to a point (her centre) in about 0.4 s with a trail of motes, then done runs (the cage's flare). Safe to call
	//from the actor thread. With no orb on screen done runs at once.
	public void flyTo( PointF target, Runnable done ) {
		if (orb == null) {
			if (done != null) done.run();
			return;
		}
		flightDone = done;
		flightTarget = target;
	}

	@Override
	public void update() {
		super.update();
		ensureOrb();
		if (orb == null) return;

		PointF target = flightTarget;
		if (target != null && !flying) startFlight( target );

		orb.visible = visible;
		if (halo != null) halo.visible = visible && !flying && !broken;
		if (motes != null) motes.visible = visible;
		if (!flying) {
			orb.x = SealArt.orbX( x );
			orb.y = SealArt.orbY( y, SealArt.bob( Game.timeTotal ) );
			placeGlow();
		} else {
			trail();
		}

		if (broken && !flying) {
			sinceBroken += Game.elapsed;
			if (sinceBroken > LINGER) killOrb();
		}
	}

	private void ensureOrb() {
		if (orb != null || parent == null || ch == null || ( broken && !flying )) return;

		orb = new MovieClip( ORB_TEXTURE );
		TextureFilm film = new TextureFilm( orb.texture, SealArt.ORB_SIZE, SealArt.ORB_SIZE );
		Animation spin = new Animation( ORB_FPS, true );
		spin.frames( film, 0, 1, 2, 3 );
		orb.play( spin );
		parent.add( orb );

		halo = new LightHalo();
		parent.add( halo );

		motes = new Emitter();
		motes.autoKill = false;
		motes.on = false;
		parent.add( motes );
		motes.pour( Speck.factory( Speck.LIGHT ), MOTE_INTERVAL );

		applyGlow();
	}

	//Brightness and radius follow the lit state; the motes run only while lit.
	private void applyGlow() {
		if (orb == null) return;
		orb.alpha( SealArt.orbAlpha( lit ) );
		halo.radius( SealArt.haloRadius( lit ) );
		halo.alpha( SealArt.haloBrightness( lit ) );
		motes.on = SealArt.emitsMotes( lit, !broken );
	}

	private void placeGlow() {
		float cx = orb.x + SealArt.ORB_SIZE / 2f;
		float cy = orb.y + SealArt.ORB_SIZE / 2f;
		halo.point( cx, cy );
		motes.pos( cx - 3, cy, 6, 4 );
	}

	private void startFlight( PointF target ) {
		flying = true;
		motes.on = false;
		halo.visible = false;
		PointF end = new PointF( target.x - SealArt.ORB_SIZE / 2f, target.y - SealArt.ORB_SIZE / 2f );
		final Runnable done = flightDone;
		parent.add( new PosTweener( orb, end, FLIGHT_TIME ) {
			@Override
			protected void onComplete() {
				super.onComplete();
				flightTarget = null;
				flightDone = null;
				killOrb();
				if (done != null) done.run();
			}
		} );
	}

	//Light motes along the orb's path.
	private void trail() {
		untilTrail -= Game.elapsed;
		if (untilTrail > 0 || orb == null) return;
		untilTrail = TRAIL_EVERY;
		Emitter trail = GameScene.emitter();
		if (trail == null) return;
		trail.pos( orb.x + 2, orb.y + 2, SealArt.ORB_SIZE - 4, SealArt.ORB_SIZE - 4 );
		trail.burst( Speck.factory( Speck.LIGHT ), 1 );
	}

	private void killOrb() {
		flying = false;
		if (orb != null) {
			orb.killAndErase();
			orb = null;
		}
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
		killOrb();
	}

	@Override
	public void killAndErase() {
		killOrb();
		super.killAndErase();
	}

	@Override
	public int blood() {
		return 0xFFFFFF88;
	}

	//A halo that always draws as light (so a dark backdrop shows it and a bright one hardly does).
	static class LightHalo extends Halo {

		LightHalo() {
			super( SealArt.haloRadius( false ), 0xFFFFFF, SealArt.haloBrightness( false ) );
		}

		@Override
		public void draw() {
			Blending.setLightMode();
			super.draw();
			Blending.setNormalMode();
		}
	}
}
