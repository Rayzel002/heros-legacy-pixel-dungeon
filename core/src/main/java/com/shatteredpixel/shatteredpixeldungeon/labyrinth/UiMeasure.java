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

import java.util.ArrayList;
import java.util.List;

//UI inspector: MEASURE. The gap, overlap or margins between two boxes on each axis, the rulers to draw for them, and the
//distance of a box to the screen edges and insets. All in ui pixels, boxes as {x, y, w, h}. Pure.
final class UiMeasure {

	private UiMeasure() {}

	enum Kind { GAP, TOUCH, OVERLAP, A_IN_B, B_IN_A }

	static final class Axis {
		final Kind kind;
		//the gap or overlap length; for containment, the margin before the inner box
		final float value;
		//for containment, the margin after the inner box
		final float other;

		Axis( Kind kind, float value, float other ) {
			this.kind = kind;
			this.value = value;
			this.other = other;
		}

		String text() {
			switch (kind) {
				case GAP:     return "gap " + n( value );
				case TOUCH:   return "touching";
				case OVERLAP: return "overlap " + n( value );
				case A_IN_B:  return "A in B (" + n( value ) + " | " + n( other ) + ")";
				default:      return "B in A (" + n( value ) + " | " + n( other ) + ")";
			}
		}
	}

	static final class Result {
		final Axis dx, dy;
		//{x0, y0, x1, y1, length}: axis-aligned lines to draw
		final List<float[]> rulers;

		Result( Axis dx, Axis dy, List<float[]> rulers ) {
			this.dx = dx;
			this.dy = dy;
			this.rulers = rulers;
		}
	}

	static int n( float v ) {
		return Math.round( v );
	}

	static Result between( float[] a, float[] b ) {
		Axis dx = axis( a[0], a[0] + a[2], b[0], b[0] + b[2] );
		Axis dy = axis( a[1], a[1] + a[3], b[1], b[1] + b[3] );
		List<float[]> rulers = new ArrayList<>();
		//a ruler on one axis sits in the middle of the span the boxes share on the other axis (or of A, if none)
		float midY = mid( a[1], a[1] + a[3], b[1], b[1] + b[3] );
		float midX = mid( a[0], a[0] + a[2], b[0], b[0] + b[2] );
		rulerFor( dx, a[0], a[0] + a[2], b[0], b[0] + b[2], midY, true, rulers );
		rulerFor( dy, a[1], a[1] + a[3], b[1], b[1] + b[3], midX, false, rulers );
		return new Result( dx, dy, rulers );
	}

	private static float mid( float a0, float a1, float b0, float b1 ) {
		float lo = Math.max( a0, b0 );
		float hi = Math.min( a1, b1 );
		return hi > lo ? ( lo + hi ) / 2f : ( a0 + a1 ) / 2f;
	}

	private static Axis axis( float a0, float a1, float b0, float b1 ) {
		if (a0 >= b0 && a1 <= b1) return new Axis( Kind.A_IN_B, a0 - b0, b1 - a1 );
		if (b0 >= a0 && b1 <= a1) return new Axis( Kind.B_IN_A, b0 - a0, a1 - b1 );
		float gap = Math.max( b0 - a1, a0 - b1 );
		if (gap > 0) return new Axis( Kind.GAP, gap, 0 );
		if (gap == 0) return new Axis( Kind.TOUCH, 0, 0 );
		return new Axis( Kind.OVERLAP, Math.min( a1, b1 ) - Math.max( a0, b0 ), 0 );
	}

	private static void rulerFor( Axis axis, float a0, float a1, float b0, float b1, float cross, boolean horizontal, List<float[]> out ) {
		switch (axis.kind) {
			case GAP: {
				float from = a1 <= b0 ? a1 : b1;
				float to = a1 <= b0 ? b0 : a0;
				out.add( line( from, to, cross, horizontal ) );
				break;
			}
			case OVERLAP:
				out.add( line( Math.max( a0, b0 ), Math.min( a1, b1 ), cross, horizontal ) );
				break;
			case A_IN_B:
				out.add( line( b0, a0, cross, horizontal ) );
				out.add( line( a1, b1, cross, horizontal ) );
				break;
			case B_IN_A:
				out.add( line( a0, b0, cross, horizontal ) );
				out.add( line( b1, a1, cross, horizontal ) );
				break;
			default:
				break;
		}
	}

	private static float[] line( float from, float to, float cross, boolean horizontal ) {
		float length = Math.abs( to - from );
		return horizontal ? new float[]{ from, cross, to, cross, length } : new float[]{ cross, from, cross, to, length };
	}

	//Distance of a box to the left, right, top and bottom edge of the screen.
	static float[] edges( float[] r, float uiW, float uiH ) {
		return new float[]{ r[0], uiW - ( r[0] + r[2] ), r[1], uiH - ( r[1] + r[3] ) };
	}

	//"L114 R0 T0 B334", plus " | in insets L.. R.. T.. B.." when a safe inset is non-zero. insets = {l, t, r, b}.
	static String edgeLine( float[] r, float uiW, float uiH, float[] insets ) {
		float[] e = edges( r, uiW, uiH );
		String plain = "L" + n( e[0] ) + " R" + n( e[1] ) + " T" + n( e[2] ) + " B" + n( e[3] );
		if (insets[0] == 0 && insets[1] == 0 && insets[2] == 0 && insets[3] == 0) return plain;
		return plain + " | in insets L" + n( e[0] - insets[0] ) + " R" + n( e[1] - insets[2] ) + " T" + n( e[2] - insets[1] )
				+ " B" + n( e[3] - insets[3] );
	}
}
