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

//Pure numbers behind the rune ward around the caged Mother (MotherWard): which arc frame, where the light bars stand on the ring,
//which of them her told beam strains, and how they shimmer. No engine imports, so they are unit-tested. First guesses, tuned on
//the phone.
final class WardArt {

	private WardArt() {}

	//The ward's sheet (art/mobs/rune_ward.px): arc_N, arc_E, arc_W lit, then the same three dark; 80x80 each, centred on her cell.
	static final int SIZE = 80;
	static final int ARCS = 3;
	//Radius of the outer ring line, where the bars stand.
	static final int RIM = 35;
	//The bar sheet (art/mobs/light_bar.px): shimmer0-2 and strained, 3x20 each.
	static final int BAR_WIDTH = 3;
	static final int BAR_HEIGHT = 20;
	static final int FRAME_STRAINED = 3;
	static final float ARC_ALPHA = 0.7f;
	static final float BAR_ALPHA = 0.5f;
	static final float FLICKER_ALPHA = 0.25f;
	//A bar this many degrees (or fewer) from her told beam is strained.
	static final float STRAIN_TOLERANCE = 30f;
	static final float NO_BEAM = -1f;
	//Seconds per shimmer step.
	static final float SHIMMER_STEP = 0.15f;

	private static final int[][] BAR_ANGLES = { { 240, 270, 300 }, { 330, 15, 60 }, { 120, 165, 210 } };
	private static final int[] PING_PONG = { 0, 1, 2, 1 };

	//Lit frame 0-2 per arc (N, E, W), its dark twin 3-5.
	static int arcFrame( int arc, boolean lit ) {
		return lit ? arc : ARCS + arc;
	}

	//An arc goes dark with its seal: seal i is the arc i (N, E, W, as the stands are ordered).
	static boolean arcLit( int arc, int lightIndex, boolean awake, boolean motherAlive ) {
		for (int index : CageRules.sealsStanding( lightIndex, awake, motherAlive )) {
			if (index == arc) return true;
		}
		return false;
	}

	//The prison shows only while she is caged and alive.
	static boolean shown( boolean awake, boolean motherAlive ) {
		return !awake && motherAlive;
	}

	//Screen degrees (0 right, 90 down) of the three bars of an arc.
	static int[] barAngles( int arc ) {
		return BAR_ANGLES[arc].clone();
	}

	//Where a bar's foot is, from the ring's centre.
	static float[] barOffset( float angle ) {
		double radians = Math.toRadians( angle );
		return new float[] { (float) ( RIM * Math.cos( radians ) ), (float) ( RIM * Math.sin( radians ) ) };
	}

	//A bar whose foot is south of the ring's centre (lower on screen) stands in front of her body and draws above her; the rest
	//(and the horizon line) stay behind her.
	static boolean inFront( float angle ) {
		return barOffset( angle )[1] > 0.5f;
	}

	//A bar's top left corner: the foot is its bottom row, in its middle column.
	static float[] barOrigin( float angle, float centreX, float centreY ) {
		float[] foot = barOffset( angle );
		return new float[] { Math.round( centreX + foot[0] ) - 1, Math.round( centreY + foot[1] ) - ( BAR_HEIGHT - 1 ) };
	}

	//The shimmer climbs 0-1-2 and back; each bar is a step behind the one before.
	static int barFrame( int bar, int tick, boolean strained ) {
		if (strained) return FRAME_STRAINED;
		return PING_PONG[Math.floorMod( tick + bar, PING_PONG.length )];
	}

	//Whether a bar's angle is within tolerance of the beam's (both in degrees, wrapping at 360).
	static boolean strained( float barAngle, float beamAngle, float tolerance ) {
		if (beamAngle < 0) return false;
		float diff = Math.abs( ( barAngle - beamAngle ) % 360f );
		if (diff > 180f) diff = 360f - diff;
		return diff <= tolerance;
	}

	//Screen angle from her cell to a target cell, or NO_BEAM for no target or no direction.
	static float angleTo( int her, int target, int levelWidth ) {
		if (target < 0 || target == her) return NO_BEAM;
		double dx = target % levelWidth - her % levelWidth;
		double dy = target / levelWidth - her / levelWidth;
		double degrees = Math.toDegrees( Math.atan2( dy, dx ) );
		return (float) ( degrees < 0 ? degrees + 360 : degrees );
	}

	//Strained bars flicker: every other tick they dim.
	static float flickerAlpha( int tick ) {
		return Math.floorMod( tick, 2 ) == 0 ? BAR_ALPHA : FLICKER_ALPHA;
	}
}
