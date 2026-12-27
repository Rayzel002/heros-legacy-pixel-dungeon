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
import java.util.Collections;
import java.util.Comparator;
import java.util.List;

//UI inspector: guesses how a rect is positioned from one screenshot of it ("x = W - 46 (right)", "above Toolbar (gap 2)").
//Everything here is inferred from numbers at one screen size; it is shown as "inferred" until dumps from other sizes confirm it.
//Pure. Numbers are rounded to whole ui pixels.
final class UiAnchors {

	private UiAnchors() {}

	private static final float CENTRE_TOLERANCE = 1f;
	private static final float TOUCH_DISTANCE = 2f;
	private static final int MAX_NEIGHBOURS = 2;

	static final class Rect {
		final String name;
		final float x, y, w, h;

		Rect( String name, float x, float y, float w, float h ) {
			this.name = name;
			this.x = x;
			this.y = y;
			this.w = w;
			this.h = h;
		}
	}

	private static int n( float v ) {
		return Math.round( v );
	}

	//Horizontal anchor: full width, centred, else the nearer of "iL + d" and "W - iR - w - gap (right)". Inset terms only
	//when non-zero; a right anchor prints the gap from the right edge (nothing when it is 0).
	static String xAnchor( float x, float w, float uiW, float insetLeft, float insetRight ) {
		if (Math.abs( x - insetLeft ) <= 0.5f && Math.abs( w - ( uiW - insetLeft - insetRight ) ) <= 1f) {
			return "x = " + ( insetLeft != 0 ? "iL" : "0" ) + ", full width";
		}
		if (Math.abs( x - ( uiW - w ) / 2f ) <= CENTRE_TOLERANCE) return "x = (W - w) / 2 (centred)";
		float fromLeft = x - insetLeft;
		float fromRight = ( uiW - insetRight ) - ( x + w );
		if (fromLeft <= fromRight) return "x = " + offset( "iL", insetLeft != 0, fromLeft );
		return "x = W - " + ( insetRight != 0 ? "iR - " : "" ) + "w" + ( n( fromRight ) != 0 ? " - " + n( fromRight ) : "" ) + " (right)";
	}

	//Vertical anchor: full height, centred, else the nearer of "iT + d (top)" and "H - iB - h - gap (bottom)".
	static String yAnchor( float y, float h, float uiH, float insetTop, float insetBottom ) {
		if (Math.abs( y - insetTop ) <= 0.5f && Math.abs( h - ( uiH - insetTop - insetBottom ) ) <= 1f) {
			return "y = " + ( insetTop != 0 ? "iT" : "0" ) + ", full height";
		}
		if (Math.abs( y - ( uiH - h ) / 2f ) <= CENTRE_TOLERANCE) return "y = (H - h) / 2 (centred)";
		float fromTop = y - insetTop;
		float fromBottom = ( uiH - insetBottom ) - ( y + h );
		if (fromTop <= fromBottom) return "y = " + offset( "iT", insetTop != 0, fromTop ) + " (top)";
		return "y = H - " + ( insetBottom != 0 ? "iB - " : "" ) + "h" + ( n( fromBottom ) != 0 ? " - " + n( fromBottom ) : "" ) + " (bottom)";
	}

	private static String offset( String inset, boolean useInset, float d ) {
		int v = n( d );
		if (!useInset) return String.valueOf( v );
		if (v == 0) return inset;
		return v < 0 ? inset + " - " + -v : inset + " + " + v;
	}

	//"x = W - w - 3 (right)" -> "x = W - w - 3"
	static String brief( String anchor ) {
		int paren = anchor.lastIndexOf( " (" );
		return paren < 0 || !anchor.endsWith( ")" ) ? anchor : anchor.substring( 0, paren );
	}

	private static final class Touch {
		final float gap;
		final String text;

		Touch( float gap, String text ) {
			this.gap = gap;
			this.text = text;
		}
	}

	//The boxes this one touches (within 2 px, sharing a span): "above Toolbar (gap 2), right of X (gap 1)". "" if none.
	static String neighbours( float[] r, List<Rect> others ) {
		List<Touch> touches = new ArrayList<>();
		for (Rect o : others) {
			boolean shareX = r[0] < o.x + o.w && o.x < r[0] + r[2];
			boolean shareY = r[1] < o.y + o.h && o.y < r[1] + r[3];
			if (shareX) {
				add( touches, o.y - ( r[1] + r[3] ), "above " + o.name );
				add( touches, r[1] - ( o.y + o.h ), "below " + o.name );
			}
			if (shareY) {
				add( touches, o.x - ( r[0] + r[2] ), "left of " + o.name );
				add( touches, r[0] - ( o.x + o.w ), "right of " + o.name );
			}
		}
		Collections.sort( touches, new Comparator<Touch>() {
			@Override
			public int compare( Touch a, Touch b ) {
				return Float.compare( a.gap, b.gap );
			}
		} );
		StringBuilder out = new StringBuilder();
		for (int i = 0; i < touches.size() && i < MAX_NEIGHBOURS; i++) {
			if (i > 0) out.append( ", " );
			out.append( touches.get( i ).text );
		}
		return out.toString();
	}

	private static void add( List<Touch> touches, float gap, String text ) {
		if (gap >= 0 && gap <= TOUCH_DISTANCE) touches.add( new Touch( gap, text + " (gap " + n( gap ) + ")" ) );
	}
}
