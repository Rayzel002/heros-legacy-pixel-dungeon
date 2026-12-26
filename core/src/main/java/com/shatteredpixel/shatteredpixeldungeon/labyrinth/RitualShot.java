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

//The ending ritual as a short shot, in seconds from the moment she falls: the boss banner lands (HOLD), every stand fires a beam
//into the pond where she fell and gives its light away (BEAM_AT), the light swells there into a ball (until TRAVEL_AT), the ball
//travels north to the altar with the camera on it (until ARRIVE_AT), becomes the scroll, and the camera goes back to the hero.
//The game's state is final at her death; this is only how it is shown. Pure numbers, so it is unit-tested; the picture is RitualVisual.
final class RitualShot {

	private RitualShot() {}

	//Which way the camera should be pointed: left alone, on the ball, or on the hero.
	enum Pan { KEEP, BALL, HERO }

	//The shot starts this long after the last open window closes (a primer card, a message the player is reading).
	static final float READY_DELAY = 0.3f;
	static final float BEAM_AT = 0.5f;
	//The one shake, as the beams meet.
	static final float SHAKE_AT = 0.6f;
	//A stand's glow goes from full to dark over this long after its beam fires.
	static final float DIM_TIME = 0.6f;
	static final float TRAVEL_AT = 1.3f;
	static final float ARRIVE_AT = 2.4f;
	//The ball's glow fades this long after it has become the scroll.
	static final float FADE_TIME = 0.8f;
	//The camera goes back to the hero a moment after the reveal, so the scroll is seen to appear.
	static final float PAN_BACK_AT = 2.8f;

	//Seconds between motes of the ball's trail while it travels.
	static final float TRAIL_EVERY = 0.04f;
	static final float ORBIT_START_RADIUS = 20f, ORBIT_END_RADIUS = 5f, ORBIT_TURNS_PER_SECOND = 1.5f;
	//The hero sprite moving more than this (pixels) from where it rested when the pan began counts as the hero acting.
	static final float HERO_MOVED = 1f;
	static final float BALL_RADIUS_START = 8f, BALL_RADIUS_FULL = 30f;

	private static float clamp01( float v ) {
		return Math.max( 0f, Math.min( 1f, v ) );
	}

	static boolean beamsFired( float t ) {
		return t >= BEAM_AT;
	}

	static boolean shakeDue( float t ) {
		return t >= SHAKE_AT;
	}

	//How much of its light a stand still shows, 1 full to 0 dark: it keeps it until its beam fires, then gives it away.
	static float standDim( float t ) {
		return 1f - clamp01( ( t - BEAM_AT ) / DIM_TIME );
	}

	//How far the swell has come, 0 at the beams to 1 when the ball sets off.
	private static float swell( float t ) {
		return clamp01( ( t - BEAM_AT ) / ( TRAVEL_AT - BEAM_AT ) );
	}

	//How bright the ball is, 0 to 1: it grows with the beams, is full on its way and as it becomes the scroll, then fades.
	static float ballGlow( float t ) {
		if (t < ARRIVE_AT) return swell( t );
		return 1f - clamp01( ( t - ARRIVE_AT ) / FADE_TIME );
	}

	//The ball's halo radius in pixels: it swells while the light gathers, then keeps its size.
	static float ballRadius( float t ) {
		return BALL_RADIUS_START + ( BALL_RADIUS_FULL - BALL_RADIUS_START ) * swell( t );
	}

	//Where the ball is: at the pond until it sets off, then a smooth line to the altar's gather point.
	static float[] ballPoint( float pondX, float pondY, float altarX, float altarY, float t ) {
		float f = clamp01( ( t - TRAVEL_AT ) / ( ARRIVE_AT - TRAVEL_AT ) );
		float eased = f * f * ( 3f - 2f * f );
		return new float[] { pondX + ( altarX - pondX ) * eased, pondY + ( altarY - pondY ) * eased };
	}

	//A mote circling the swelling ball, closing in on it as the light gathers.
	static float[] orbitPoint( float cx, float cy, float t ) {
		float radius = ORBIT_START_RADIUS + ( ORBIT_END_RADIUS - ORBIT_START_RADIUS ) * swell( t );
		double angle = t * ORBIT_TURNS_PER_SECOND * 2 * Math.PI;
		return new float[] { cx + (float) Math.cos( angle ) * radius, cy + (float) Math.sin( angle ) * radius };
	}

	static boolean travelling( float t ) {
		return t >= TRAVEL_AT && t < ARRIVE_AT;
	}

	//The camera: left alone until the beams, on the ball until just after the reveal, then the hero. A hero who has acted gets it back
	//at once (only once it has left him).
	static Pan pan( float t, boolean heroActed ) {
		if (t < BEAM_AT) return Pan.KEEP;
		if (heroActed) return Pan.HERO;
		return t < PAN_BACK_AT ? Pan.BALL : Pan.HERO;
	}

	//The scroll drops and the rune lights as the ball arrives.
	static boolean scrollShown( float t ) {
		return t >= ARRIVE_AT;
	}

	static boolean over( float t ) {
		return t >= ARRIVE_AT + FADE_TIME;
	}

	//The pond's centre, in world pixels: the middle of the given cell (the basin centre).
	static float[] pondPoint( int cell, int width ) {
		return new float[] { ( cell % width + 0.5f ) * RitualArt.TILE, ( cell / width + 0.5f ) * RitualArt.TILE };
	}

	//Has the hero acted since the camera left him? The baseline (position and order) is taken once the pan has begun and the sprite
	//rests, so the blow that killed her (still his order, his sprite still settling) does not count. After it, a new non-empty order or
	//a move of the sprite does.
	static final class HeroWatch {
		private boolean based = false;
		private boolean acted = false;
		private float x, y;
		private Object action;

		void observe( float t, float spriteX, float spriteY, Object curAction, boolean spriteMoving ) {
			if (t < BEAM_AT || acted) return;
			if (!based) {
				if (spriteMoving) return;
				based = true;
				x = spriteX;
				y = spriteY;
				action = curAction;
				return;
			}
			boolean ordered = curAction != null && curAction != action;
			boolean moved = Math.abs( spriteX - x ) > HERO_MOVED || Math.abs( spriteY - y ) > HERO_MOVED;
			acted = ordered || moved;
		}

		boolean acted() {
			return acted;
		}
	}

	//Whether the shot's clock may run this frame: not while a window is open, and only after the last window has been closed for
	//READY_DELAY. Once running, a window freezes it and closing the window resumes it at once.
	static final class Gate {
		private float wait = READY_DELAY;
		private boolean started = false;

		boolean advance( float elapsed, boolean windowOpen ) {
			if (windowOpen) {
				if (!started) wait = READY_DELAY;
				return false;
			}
			if (started) return true;
			wait -= elapsed;
			if (wait <= 0f) started = true;
			return false;
		}
	}
}
