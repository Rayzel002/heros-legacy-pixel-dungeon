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

//Pure numbers behind the holy brazier's picture (BrazierSprite): which frame, where it glows, and the stream of light motes of the
//surge. No engine imports, so they are unit-tested. First guesses, tuned on the phone.
final class BrazierArt {

	private BrazierArt() {}

	//The sheet (art/mobs/holy_brazier.px): six 10x26 frames. 0 unlit stump, 1-4 lit loop, 5 surge.
	static final int WIDTH = 10;
	static final int HEIGHT = 26;
	static final int FRAME_UNLIT = 0;
	static final int FRAME_LIT_FIRST = 1;
	static final int LIT_FRAMES = 4;
	static final int FRAME_SURGE = 5;
	static final int LIT_FPS = 5;
	//Same stance as the seal's stump: the sprite's bottom edge sits this much of a tile above its cell's bottom.
	static final float PERSPECTIVE_RAISE = 5 / 16f;
	static final int TILE = 16;

	//Seconds the surge frame holds before the loop takes over, and how long the mote stream flies to her.
	static final float SURGE_TIME = 0.5f;
	static final float STREAM_TIME = 0.45f;
	//Seconds between motes of the stream.
	static final float STREAM_EVERY = 0.04f;
	//The glow sits over the hovering blocks, this many pixels below the sprite's top.
	static final float GLOW_DROP = 9f;

	private static final float HALO_RADIUS_LIT = 18f;
	private static final float HALO_BRIGHTNESS_LIT = 0.4f;

	//What the sprite should do about a change: nothing, show the cold stump, loop the lit frames, or surge then loop.
	enum Show { NONE, UNLIT, LOOP, SURGE }

	//wasLit is what the sprite shows now, nowLit what the pool says, surge whether this is the lighting itself (the prayer) and not
	//a reload or a repaint. The surge plays once, on the transition.
	static Show show( boolean wasLit, boolean nowLit, boolean surge ) {
		if (!nowLit) return Show.UNLIT;
		if (wasLit) return Show.NONE;
		return surge ? Show.SURGE : Show.LOOP;
	}

	static int[] litLoop() {
		int[] frames = new int[LIT_FRAMES];
		for (int i = 0; i < LIT_FRAMES; i++) frames[i] = FRAME_LIT_FIRST + i;
		return frames;
	}

	static float haloRadius( boolean lit ) {
		return lit ? HALO_RADIUS_LIT : 0f;
	}

	static float haloBrightness( boolean lit ) {
		return lit ? HALO_BRIGHTNESS_LIT : 0f;
	}

	//Where the engine puts the sprite for a cell (CharSprite.worldToCamera, before it snaps to the screen's pixels).
	static float[] spriteOrigin( int cell, int levelWidth ) {
		return new float[] {
				( cell % levelWidth + 0.5f ) * TILE - WIDTH * 0.5f,
				( cell / levelWidth + 1.0f ) * TILE - HEIGHT - TILE * PERSPECTIVE_RAISE };
	}

	//The glow's centre, from the sprite's top left.
	static float[] glowCentre( float spriteX, float spriteY ) {
		return new float[] { spriteX + WIDTH / 2f, spriteY + GLOW_DROP };
	}

	//A point along the stream from the brazier to her, t seconds after the surge began (clamped to the ends).
	static float[] streamPoint( float fromX, float fromY, float toX, float toY, float t ) {
		float f = Math.max( 0f, Math.min( 1f, t / STREAM_TIME ) );
		return new float[] { fromX + ( toX - fromX ) * f, fromY + ( toY - fromY ) * f };
	}
}
