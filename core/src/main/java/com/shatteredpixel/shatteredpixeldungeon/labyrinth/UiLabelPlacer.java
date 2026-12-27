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

//UI inspector: puts a name on every box without letting names cover each other or the strip and panel. Boxes are handled
//in the order given (the caller puts the important ones first), and a box never moves a label already placed, so
//the picture does not flicker when boxes come and go. Per box, the first free spot of:
//inside the top-left corner, outside above / below / right / left, then those same sides shifted along the edge in
//2 px steps up to 12 (with a thin leader line if the label no longer touches the box), and last a numbered tag
//(listed in the Legend tab). Pure.
final class UiLabelPlacer {

	private UiLabelPlacer() {}

	//HIDDEN: no spot at all, so the entry is in the Legend only (it has a number, nothing is drawn)
	enum Kind { INSIDE, OUTSIDE, SHIFTED, TAG, HIDDEN }

	//the pixel font's glyph frame is 8 px tall
	static final float TEXT_HEIGHT = 8f;
	static final float TAG_WIDTH = 9f;
	static final float TAG_HEIGHT = 7f;
	private static final float SHIFT_STEP = 2f;
	private static final float SHIFT_MAX = 12f;
	private static final float TAG_SCAN_STEP = 3f;
	private static final float TAG_SCAN_RANGE = 30f;

	static final class Placement {
		final Kind kind;
		final float x, y, w, h;
		//thin line {x, y, w, h} from the label to its box, or null
		final float[] leader;
		//1.. for a tag, 0 otherwise
		final int tag;

		Placement( Kind kind, float x, float y, float w, float h, float[] leader, int tag ) {
			this.kind = kind;
			this.x = x;
			this.y = y;
			this.w = w;
			this.h = h;
			this.leader = leader;
			this.tag = tag;
		}
	}

	//True when a keep-out (the strip, the panel) hides almost all of the box, so a name beside it would label nothing visible.
	static boolean covered( float[] box, float[][] keepOuts ) {
		for (float[] k : keepOuts) {
			float w = Math.min( box[0] + box[2], k[0] + k[2] ) - Math.max( box[0], k[0] );
			float h = Math.min( box[1] + box[3], k[1] + k[3] ) - Math.max( box[1], k[1] );
			if (w > 0 && h > 0 && w * h >= 0.9f * box[2] * box[3]) return true;
		}
		return false;
	}

	//boxes[i] = {x, y, w, h}; textWidths[i] = measured width of box i's label; keepOuts = rects labels must stay out of.
	static Placement[] place( float[][] boxes, float[] textWidths, float[][] keepOuts, float uiW, float uiH ) {
		return place( boxes, textWidths, keepOuts, uiW, uiH, null );
	}

	//previous[i] = where box i's label was last time (or null): a label that was INSIDE stays inside while the box is
	//a pixel too small, and one that was not needs a pixel to spare to move in, so a box that jitters by one pixel does
	//not make its name jump in and out.
	static Placement[] place( float[][] boxes, float[] textWidths, float[][] keepOuts, float uiW, float uiH, Kind[] previous ) {
		Placement[] out = new Placement[boxes.length];
		List<float[]> taken = new ArrayList<>();
		for (float[] k : keepOuts) taken.add( k );
		int tags = 0;
		for (int i = 0; i < boxes.length; i++) {
			boolean wasInside = previous != null && i < previous.length && previous[i] == Kind.INSIDE;
			Placement p = text( boxes[i], textWidths[i], taken, uiW, uiH, wasInside );
			if (p == null) p = tag( boxes[i], taken, uiW, uiH, tags + 1 );
			if (p.kind == Kind.TAG || p.kind == Kind.HIDDEN) tags++;
			out[i] = p;
			if (p.kind != Kind.HIDDEN) taken.add( new float[]{ p.x, p.y, p.w, p.h } );
		}
		return out;
	}

	private static Placement text( float[] box, float tw, List<float[]> taken, float uiW, float uiH, boolean wasInside ) {
		float th = TEXT_HEIGHT;
		float slack = wasInside ? -1f : 1f;
		if (tw + 2 + slack <= box[2] && th + 2 <= box[3]) {
			float[] r = { box[0] + 1, box[1] + 1, tw, th };
			if (free( r, taken, uiW, uiH )) return new Placement( Kind.INSIDE, r[0], r[1], tw, th, null, 0 );
		}
		for (int side = 0; side < 4; side++) {
			float[] r = onSide( box, tw, th, side, 0 );
			if (free( r, taken, uiW, uiH )) return new Placement( Kind.OUTSIDE, r[0], r[1], tw, th, null, 0 );
		}
		for (float shift = SHIFT_STEP; shift <= SHIFT_MAX; shift += SHIFT_STEP) {
			for (int side = 0; side < 4; side++) {
				for (int sign = 1; sign >= -1; sign -= 2) {
					float[] r = onSide( box, tw, th, side, sign * shift );
					if (free( r, taken, uiW, uiH )) return new Placement( Kind.SHIFTED, r[0], r[1], tw, th, leader( box, r, side ), 0 );
				}
			}
		}
		return null;
	}

	//side 0 above, 1 below, 2 right, 3 left; shift slides the label along that edge
	private static float[] onSide( float[] b, float w, float h, int side, float shift ) {
		switch (side) {
			case 0:  return new float[]{ b[0] + shift, b[1] - h - 1, w, h };
			case 1:  return new float[]{ b[0] + shift, b[1] + b[3] + 1, w, h };
			case 2:  return new float[]{ b[0] + b[2] + 1, b[1] + shift, w, h };
			default: return new float[]{ b[0] - w - 1, b[1] + shift, w, h };
		}
	}

	//a 1 px line from the label to the box when the label's span no longer overlaps the box's span on that edge
	private static float[] leader( float[] b, float[] r, int side ) {
		if (side <= 1) {
			if (r[0] < b[0] + b[2] && b[0] < r[0] + r[2]) return null;
			float x = clamp( r[0] + r[2] / 2f, b[0], b[0] + b[2] - 1 );
			float y0 = side == 0 ? r[1] + r[3] : b[1] + b[3];
			float y1 = side == 0 ? b[1] : r[1];
			return new float[]{ x, Math.min( y0, y1 ), 1, Math.max( 1, Math.abs( y1 - y0 ) ) };
		}
		if (r[1] < b[1] + b[3] && b[1] < r[1] + r[3]) return null;
		float y = clamp( r[1] + r[3] / 2f, b[1], b[1] + b[3] - 1 );
		float x0 = side == 2 ? b[0] + b[2] : r[0] + r[2];
		float x1 = side == 2 ? r[0] : b[0];
		return new float[]{ Math.min( x0, x1 ), y, Math.max( 1, Math.abs( x1 - x0 ) ), 1 };
	}

	private static float clamp( float v, float lo, float hi ) {
		return Math.max( lo, Math.min( hi, v ) );
	}

	//A small numbered tag: the same spots as a label, then any free spot near the box; as a last resort the box corner.
	private static Placement tag( float[] box, List<float[]> taken, float uiW, float uiH, int number ) {
		Placement p = tagSpot( box, TAG_WIDTH, taken, uiW, uiH, TAG_HEIGHT, number );
		if (p != null) return p;
		float cx = box[0] + box[2] / 2f, cy = box[1] + box[3] / 2f;
		float bestD = Float.MAX_VALUE;
		float[] best = null;
		for (float dy = -TAG_SCAN_RANGE; dy <= TAG_SCAN_RANGE; dy += TAG_SCAN_STEP) {
			for (float dx = -TAG_SCAN_RANGE; dx <= TAG_SCAN_RANGE; dx += TAG_SCAN_STEP) {
				float[] r = { cx + dx - TAG_WIDTH / 2f, cy + dy - TAG_HEIGHT / 2f, TAG_WIDTH, TAG_HEIGHT };
				float d = dx * dx + dy * dy;
				if (d < bestD && free( r, taken, uiW, uiH )) {
					bestD = d;
					best = r;
				}
			}
		}
		if (best == null) return new Placement( Kind.HIDDEN, 0, 0, 0, 0, null, number );
		return new Placement( Kind.TAG, best[0], best[1], TAG_WIDTH, TAG_HEIGHT, null, number );
	}

	private static Placement tagSpot( float[] box, float tw, List<float[]> taken, float uiW, float uiH, float th, int number ) {
		if (tw + 2 <= box[2] && th + 2 <= box[3]) {
			float[] r = { box[0] + 1, box[1] + 1, tw, th };
			if (free( r, taken, uiW, uiH )) return new Placement( Kind.TAG, r[0], r[1], tw, th, null, number );
		}
		for (int side = 0; side < 4; side++) {
			float[] r = onSide( box, tw, th, side, 0 );
			if (free( r, taken, uiW, uiH )) return new Placement( Kind.TAG, r[0], r[1], tw, th, null, number );
		}
		return null;
	}

	private static boolean free( float[] r, List<float[]> taken, float uiW, float uiH ) {
		if (r[0] < 0 || r[1] < 0 || r[0] + r[2] > uiW || r[1] + r[3] > uiH) return false;
		for (float[] t : taken) {
			if (r[0] < t[0] + t[2] && t[0] < r[0] + r[2] && r[1] < t[1] + t[3] && t[1] < r[1] + r[3]) return false;
		}
		return true;
	}
}
