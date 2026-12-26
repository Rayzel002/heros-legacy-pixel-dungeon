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

//Pure numbers behind the cage seal's picture (SealSprite, StumpVisual): which frame, where the orb floats and how it glows,
//and which stands show a broken stump. No engine imports, so they are unit-tested. First guesses, tuned on the phone.
final class SealArt {

	private SealArt() {}

	//The stele's sheet (art/mobs/mother_seal.px): three 10x20 frames.
	static final int STELE_WIDTH = 10;
	static final int STELE_HEIGHT = 20;
	static final int FRAME_WHOLE = 0;
	static final int FRAME_LIT = 1;
	static final int FRAME_BROKEN = 2;
	//The orb's sheet (art/mobs/mother_seal_orb.px): four 9x9 spin frames.
	static final int ORB_SIZE = 9;
	//Clear pixels between the orb and the top of the stele.
	static final int ORB_GAP = 3;
	//As the Pylon: the sprite stands this much of a tile higher than its cell's bottom edge.
	static final float PERSPECTIVE_RAISE = 5 / 16f;
	static final int TILE = 16;

	//The orb bobs between two pixel rows, this many seconds for a full cycle.
	private static final float BOB_PERIOD = 2.4f;

	//The glow around the orb: a lit seal shines wider and brighter than a dim one.
	private static final float HALO_RADIUS_LIT = 22f, HALO_RADIUS_DIM = 12f;
	private static final float HALO_BRIGHTNESS_LIT = 0.55f, HALO_BRIGHTNESS_DIM = 0.2f;
	//The orb itself is drawn fainter while its seal is dim (alpha is set in code, never drawn).
	private static final float ORB_ALPHA_LIT = 1f, ORB_ALPHA_DIM = 0.7f;

	//Whole while dim, struck (lit, strikeable) while lit, broken once dead.
	static int frame( boolean lit, boolean alive ) {
		if (!alive) return FRAME_BROKEN;
		return lit ? FRAME_LIT : FRAME_WHOLE;
	}

	//Where the orb's left edge goes, given the stele's left edge: centred.
	static float orbX( float steleX ) {
		return steleX + ( STELE_WIDTH - ORB_SIZE ) / 2f;
	}

	//Where the orb's top edge goes, given the stele's top edge and the bob (0 or 1 pixels down).
	static float orbY( float steleY, int bob ) {
		return steleY - ORB_SIZE - ORB_GAP + bob;
	}

	//One pixel of bob at a time: 0 or 1.
	static int bob( float time ) {
		return Math.sin( time * 2 * Math.PI / BOB_PERIOD ) > 0 ? 1 : 0;
	}

	static float haloRadius( boolean lit ) {
		return lit ? HALO_RADIUS_LIT : HALO_RADIUS_DIM;
	}

	static float haloBrightness( boolean lit ) {
		return lit ? HALO_BRIGHTNESS_LIT : HALO_BRIGHTNESS_DIM;
	}

	static float orbAlpha( boolean lit ) {
		return lit ? ORB_ALPHA_LIT : ORB_ALPHA_DIM;
	}

	//Rising light motes: only from a lit seal that still stands.
	static boolean emitsMotes( boolean lit, boolean alive ) {
		return lit && alive;
	}

	//The stands that show a broken stump: those whose seal is gone, while she is caged and alive. The seals break in the order the
	//light visits the stands, so these are the stands before the light's index (CageRules.sealsStanding is the rest).
	static int[] stumpCells( int[] stands, int lightIndex, boolean awake, boolean motherAlive ) {
		if (awake || !motherAlive || lightIndex <= 0) return new int[0];
		return java.util.Arrays.copyOf( stands, Math.min( lightIndex, stands.length ) );
	}

	//Where the engine puts a seal's sprite for a cell (CharSprite.worldToCamera, before it snaps to the screen's pixels).
	static float[] spriteOrigin( int cell, int levelWidth ) {
		return new float[] {
				( cell % levelWidth + 0.5f ) * TILE - STELE_WIDTH * 0.5f,
				( cell / levelWidth + 1.0f ) * TILE - STELE_HEIGHT - TILE * PERSPECTIVE_RAISE };
	}
}
