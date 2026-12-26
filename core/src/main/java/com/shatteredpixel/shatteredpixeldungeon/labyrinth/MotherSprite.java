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

import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.effects.particles.ShadowParticle;
import com.shatteredpixel.shatteredpixeldungeon.sprites.MobSprite;
import com.watabou.noosa.TextureFilm;
import com.watabou.noosa.particles.Emitter;

//The Drowned Mother: a 32x22 lamprey on its own sheet (8 columns, 2 rows). Frames: 0 idle, 1 sway, 2 gape, 3-6 run,
//7 recoil, 8 lunge, 9 latch, 10 half-sunk, 11 sunk (only her back shows), 12-14 die. The art faces right.
//While submerged her idle and run both show the sunk pose (the ripples of a moving sprite carry her path); a bite
//surfaces her for the blow because Submerged leaves at that moment. Sinking and rising are one-shots that nothing
//but a bite or her death may cut; a request made meanwhile waits and is applied when the one-shot completes.
public class MotherSprite extends MobSprite {

	static final String TEXTURE = "sprites/drowned_mother.png";
	static final int FRAME_WIDTH = 32;
	static final int FRAME_HEIGHT = 22;
	static final int LAST_FRAME = 14;

	private final Animation openIdle;
	private final Animation openRun;
	private final Animation sinking;
	private final Animation surfacing;
	private final Animation sunk;
	private final Animation beamRise;
	private final Animation beamLoop;
	private final Animation beamFire;
	private final Animation beamRecover;
	//told / shot, set by the actor thread and read here by the render thread
	private volatile boolean charging = false;
	private volatile boolean firing = false;
	private volatile MotherPose.Beam beam = MotherPose.Beam.NONE;
	//what the Submerged buff asks for, and what is actually drawn (they differ while a one-shot animation finishes)
	private boolean wantSunk = false;
	private boolean shownSunk = false;
	//Violet light gathers on her while her beam is told (made the first time it is needed).
	private Emitter chargeParticles;

	public MotherSprite() {
		super();

		texture( TEXTURE );

		TextureFilm frames = new TextureFilm( texture, FRAME_WIDTH, FRAME_HEIGHT );

		openIdle = new Animation( 3, true );
		openIdle.frames( frames, 0, 1, 0, 2 );

		openRun = new Animation( 12, true );
		openRun.frames( frames, 3, 4, 5, 6 );

		attack = new Animation( 12, false );
		attack.frames( frames, 7, 8, 9 );

		sinking = new Animation( 6, false );
		sinking.frames( frames, 10, 11 );

		surfacing = new Animation( 6, false );
		surfacing.frames( frames, 11, 10, 0 );

		beamRise = new Animation( 6, false );
		beamRise.frames( frames, 15 );

		beamLoop = new Animation( 4, true );
		beamLoop.frames( frames, 16, 17 );

		beamFire = new Animation( 10, false );
		beamFire.frames( frames, 18, 19 );

		beamRecover = new Animation( 6, false );
		beamRecover.frames( frames, 20 );

		sunk = new Animation( 1, true );
		sunk.frames( frames, 11 );

		die = new Animation( 8, false );
		die.frames( frames, 12, 13, 14 );

		idle = openIdle;
		run = openRun;
		perspectiveRaise = MotherPose.PERSPECTIVE_RAISE;
		play( idle );
	}

	//The ripple under her is her shadow, so the grey ellipse is not drawn.
	@Override
	public void link( Char ch ) {
		super.link( ch );
		renderShadow = false;
	}

	//Never faint: Submerged is gameplay only, her sunk frame is the whole look.
	@Override
	public void add( State state ) {
		if (MotherPose.refusesState( state )) return;
		super.add( state );
	}

	private MotherPose.Busy busy() {
		if (curAnim == die) return MotherPose.Busy.DYING;
		if (curAnim == attack && !finished) return MotherPose.Busy.ATTACK;
		if (beam != MotherPose.Beam.NONE) return MotherPose.Busy.BEAM;
		if ((curAnim == sinking || curAnim == surfacing) && !finished) return MotherPose.Busy.TRANSITION;
		return MotherPose.Busy.NONE;
	}

	private void showSunk( boolean sunkNow ) {
		shownSunk = sunkNow;
		idle = sunkNow ? sunk : openIdle;
		run = sunkNow ? sunk : openRun;
	}

	//Applies the pending request when nothing is playing that it would cut.
	private void reconcile() {
		switch (MotherPose.decide( wantSunk, shownSunk, busy() )) {
			case SINK:
				showSunk( true );
				super.play( sinking );
				break;
			case SURFACE:
				showSunk( false );
				super.play( surfacing );
				break;
			case SURFACE_INSTANT:
				showSunk( false );
				break;
			default:
		}
	}

	@Override
	public void play( Animation anim ) {
		//a told or fired beam is cut only by her death
		if (beam != MotherPose.Beam.NONE) {
			if (anim != die) return;
			beam = MotherPose.Beam.NONE;
		}
		boolean biting = anim == attack;
		if (busy() == MotherPose.Busy.TRANSITION && !MotherPose.mayInterruptTransition( biting, anim == die )) {
			return;
		}
		if (biting && !wantSunk && shownSunk) showSunk( false );
		super.play( anim );
	}

	//Sinks under the black water: idle and run turn into the sunk pose once nothing is playing that it would cut.
	public void submerge() {
		wantSunk = true;
		reconcile();
	}

	//Rises for a bite or because the water ran clean.
	public void surface() {
		wantSunk = false;
		reconcile();
	}

	//Her beam is gathering (true) or has gone or been cancelled (false), as the Eye's charge is.
	public void charge( boolean gathering ) {
		charging = gathering;
		if (chargeParticles == null) {
			if (!gathering) return;
			chargeParticles = centerEmitter();
			chargeParticles.autoKill = false;
			chargeParticles.pour( CurseWispParticle.FACTORY, 0.05f );
		}
		chargeParticles.on = gathering;
	}

	//Her beam leaves her now: the shot frames play whether or not the tell is still held.
	public void fire() {
		firing = true;
	}

	//Moves the beam animation on: called every frame and when one of its one-shots ends.
	private void advanceBeam( boolean animDone ) {
		MotherPose.Beam now = beam;
		if (curAnim == die) {
			beam = MotherPose.Beam.NONE;
			return;
		}
		//a bite or a sink in progress finishes before the beam starts
		if (now == MotherPose.Beam.NONE && !animDone && ( !finished && ( curAnim == attack || curAnim == sinking
				|| curAnim == surfacing ) )) {
			if (MotherPose.dropsShot( now, now, firing )) firing = false;
			return;
		}
		MotherPose.Beam next = MotherPose.stepBeam( now, animDone, charging, firing, shownSunk );
		if (MotherPose.dropsShot( now, next, firing )) firing = false;
		if (next == now) return;
		beam = next;
		switch (next) {
			case RISE: super.play( beamRise ); break;
			case LOOP: super.play( beamLoop ); break;
			case FIRE:
				firing = false;
				super.play( beamFire );
				break;
			case RECOVER: super.play( beamRecover ); break;
			default:
				//settled: back to what she was doing
				super.play( idle );
				reconcile();
		}
	}

	@Override
	public void update() {
		advanceBeam( false );
		super.update();
		if (chargeParticles != null) {
			chargeParticles.pos( center() );
			chargeParticles.visible = visible;
		}
	}

	@Override
	public void die() {
		super.die();
		if (chargeParticles != null) chargeParticles.on = false;
	}

	@Override
	public void kill() {
		super.kill();
		if (chargeParticles != null) {
			chargeParticles.killAndErase();
			chargeParticles = null;
		}
	}

	@Override
	public synchronized void onComplete( Animation anim ) {
		if (anim == beamRise || anim == beamFire || anim == beamRecover) {
			advanceBeam( true );
			return;
		}
		if (anim == sinking || anim == surfacing) {
			play( idle );
		} else {
			super.onComplete( anim );
		}
		reconcile();
	}

	@Override
	public int blood() {
		return 0xFF1B2E36;
	}

	//What is left of her: the last frame of her death, with the curse still rising from it. It never moves.
	public static class Remains extends MotherSprite {

		private Emitter curse;

		public Remains() {
			super();
			Animation body = new Animation( 1, true );
			body.frames( new TextureFilm( texture, FRAME_WIDTH, FRAME_HEIGHT ), LAST_FRAME );
			idle = body;
			run = body;
			play( body );
		}

		@Override
		public void link( Char ch ) {
			super.link( ch );
			if (curse == null) {
				curse = emitter();
				if (curse != null) curse.pour( ShadowParticle.CURSE, 0.25f );
			}
		}

		@Override
		public void killAndErase() {
			if (curse != null) curse.killAndErase();
			curse = null;
			super.killAndErase();
		}
	}
}
