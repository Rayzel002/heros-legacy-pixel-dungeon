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

//UI inspector: the pure rules (box maths, colours, filtering, layer stepping, strip layout). No engine objects, so tests
//run without a window.
final class UiInspectRules {

	private UiInspectRules() {}

	// ---- bounds ----

	//Axis box {x, y, width, height} of a Visual in its own camera's space. Mirrors Visual.updateMatrix: translate(x + origin),
	//rotate, scale, translate(-origin). Negative scale and rotation come out as a normal positive box.
	static float[] bounds( float x, float y, float w, float h, float originX, float originY,
			float scaleX, float scaleY, float angleDegrees ) {
		double a = Math.toRadians( angleDegrees );
		float cos = (float)Math.cos( a );
		float sin = (float)Math.sin( a );
		float[] px = { 0, w, 0, w };
		float[] py = { 0, 0, h, h };
		float minX = Float.MAX_VALUE, minY = Float.MAX_VALUE, maxX = -Float.MAX_VALUE, maxY = -Float.MAX_VALUE;
		for (int i = 0; i < 4; i++) {
			float lx = ( px[i] - originX ) * scaleX;
			float ly = ( py[i] - originY ) * scaleY;
			float cx = lx * cos - ly * sin + x + originX;
			float cy = lx * sin + ly * cos + y + originY;
			minX = Math.min( minX, cx );
			maxX = Math.max( maxX, cx );
			minY = Math.min( minY, cy );
			maxY = Math.max( maxY, cy );
		}
		return new float[]{ minX, minY, maxX - minX, maxY - minY };
	}

	// ---- colours ----

	static final int HIT_COLOUR = 0xFF00FF;
	static final int SELECTED_COLOUR = 0xFFFFFF;
	private static final int[] PALETTE = { 0xFF4040, 0x40FF40, 0x4080FF, 0xFFD040, 0x40FFFF, 0xFF8040,
			0xA060FF, 0x80FF80, 0xFF60A0, 0x60C0FF, 0xC0FF40, 0xFFA0A0 };

	//RGB (no alpha) of an element's border: one colour per layer, magenta for hit areas.
	static int layerColour( int layer, UiRecord.Kind kind ) {
		if (kind == UiRecord.Kind.HIT) return HIT_COLOUR;
		return PALETTE[( ( layer % PALETTE.length ) + PALETTE.length ) % PALETTE.length];
	}

	// ---- filter ----

	enum Mode {
		UI, WORLD, BOTH;

		Mode next() {
			return values()[( ordinal() + 1 ) % values().length];
		}
	}

	//The records worth drawing: one layer (or all with -1), ui and/or world, on screen. Hidden elements are dropped
	//unless showHidden is set, except hit areas: invisible blockers steal taps, so they are always listed.
	static List<UiRecord> filter( List<UiRecord> records, int layer, Mode mode, boolean showHidden ) {
		List<UiRecord> out = new ArrayList<>();
		for (UiRecord r : records) {
			if (layer >= 0 && r.layer != layer) continue;
			if (mode == Mode.UI && r.world) continue;
			if (mode == Mode.WORLD && !r.world) continue;
			if (!r.onScreen()) continue;
			if (!showHidden && !r.effVisible && r.kind != UiRecord.Kind.HIT) continue;
			out.add( r );
		}
		return out;
	}

	//How many drawable records each layer has under the current filter.
	static int[] layerCounts( List<UiRecord> records, int layerCount, Mode mode, boolean showHidden ) {
		int[] counts = new int[layerCount];
		for (UiRecord r : filter( records, -1, mode, showHidden )) {
			if (r.layer >= 0 && r.layer < layerCount) counts[r.layer]++;
		}
		return counts;
	}

	//Steps through -1 (all), 0 .. n-1 and back to all, skipping layers with nothing to draw. dir is +1 or -1.
	static int nextLayer( int[] counts, int current, int dir ) {
		int positions = counts.length + 1;
		int p = current + 1;
		for (int k = 1; k <= positions; k++) {
			int candidate = ( ( ( p + dir * k ) % positions ) + positions ) % positions - 1;
			if (candidate == -1 || counts[candidate] > 0) return candidate;
		}
		return -1;
	}

	// ---- names ----

	//Simple class name; anonymous classes show their parent type with a tilde ("RedButton~").
	static String className( Class<?> c ) {
		String simple = c.getSimpleName();
		if (!simple.isEmpty()) return simple;
		Class<?> parent = c.getSuperclass();
		if (parent == null || ( parent == Object.class && c.getInterfaces().length > 0 )) {
			if (c.getInterfaces().length > 0) parent = c.getInterfaces()[0];
		}
		return ( parent == null ? "?" : className( parent ) ) + "~";
	}

	// ---- strip ----

	static final float ROW_HEIGHT = 14f;
	static final float GAP = 1f;
	static final float TAB_WIDTH = 20f;
	//below this width the buttons wrap onto two full-width rows (portrait phone: about 160); at or above it, one row
	static final float ONE_ROW_WIDTH = 230f;

	static final String TAB = "tab", UP = "up", EXP = "exp", LABEL = "label", INFO = "info", VIEW = "view", COPY = "copy",
			HIT = "hit", MEASURE = "measure", FLASH = "flash", PROBLEMS = "problems", FREE = "free", PRESET = "preset",
			REM = "rem", FORGET = "forget", ALLREM = "allrem", DUMP = "dump", CAPTURE = "capture", PAGER = "pager",
			MODE = "mode", PICK = "pick", MOVE = "move", COLLAPSE = "collapse", CLOSE = "close", MORE = "more",
			HID = "hid", PX = "px", FRZ = "frz";

	//Buttons that need features not built yet (the Tree-less rest) are simply not here.
	//Row 1: the selection and the way out. Row 2: what you do most. "+" opens a third row of options, one page at a time.
	private static final String[] ROW_ONE = { UP, EXP, LABEL, INFO, PROBLEMS, CLOSE };
	private static final String[] ROW_TWO = { VIEW, FREE, PICK, COPY, DUMP, MORE, COLLAPSE };
	static final String[] OPTIONS = { MODE, HID, PX, FRZ, MOVE, HIT, MEASURE, FLASH, PRESET, REM, FORGET, ALLREM, CAPTURE };

	//the buttons that give way, in this order, when row two would have to shrink under its minimum sizes
	private static final String[] GIVE_WAY = { COLLAPSE, FREE, PICK };

	//Row two as it fits this width: the buttons in GIVE_WAY move to the front of the options until the rest fit.
	private static List<String> rowTwo( float uiW ) {
		List<String> row = new ArrayList<>( java.util.Arrays.asList( ROW_TWO ) );
		for (String out : GIVE_WAY) {
			float need = ( row.size() - 1 ) * GAP;
			for (String id : row) need += minWidth( id );
			if (need <= uiW) break;
			row.remove( out );
		}
		return row;
	}

	private static List<String> options( float uiW ) {
		List<String> row = rowTwo( uiW );
		List<String> all = new ArrayList<>();
		for (String id : GIVE_WAY) {
			if (!row.contains( id )) all.add( id );
		}
		all.addAll( java.util.Arrays.asList( OPTIONS ) );
		return all;
	}

	//Least width of a button: 16 ui px (about 6 mm on a phone) or more for longer words.
	private static float minWidth( String id ) {
		switch (id) {
			case LABEL: return 44;
			case EXP: case HID: case FRZ: case HIT: case FREE: case REM: return 20;
			case MODE: case MOVE: case PX: case MEASURE: case FLASH: return 18;
			case PICK: case INFO: case VIEW: case COPY: case PROBLEMS: case ALLREM: case DUMP: case PAGER: return 24;
			case PRESET: return 30;
			case FORGET: return 28;
			case CAPTURE: return 32;
			default:    return 16;
		}
	}

	//The strip docks to the top or the bottom edge of the screen.
	enum Edge {
		TOP, BOTTOM;

		Edge other() {
			return this == TOP ? BOTTOM : TOP;
		}
	}

	static final class Cell {
		final String id;
		final float x, y, w, h;

		Cell( String id, float x, float y, float w, float h ) {
			this.id = id;
			this.x = x;
			this.y = y;
			this.w = w;
			this.h = h;
		}
	}

	static final class Strip {
		final List<Cell> cells;
		final float x, y, w, h;

		Strip( List<Cell> cells, float x, float y, float w, float h ) {
			this.cells = cells;
			this.x = x;
			this.y = y;
			this.w = w;
			this.h = h;
		}

		//The id of the cell under a point (ui pixels), or null.
		String cellAt( float px, float py ) {
			for (Cell c : cells) {
				if (px >= c.x && px < c.x + c.w && py >= c.y && py < c.y + c.h) return c.id;
			}
			return null;
		}
	}

	//The option buttons that fit on each page of the options row (a pager button takes the first place on every page when there
	//is more than one page). A wide screen holds them all on one.
	static int optionPageCount( float uiW ) {
		return pages( uiW ).size();
	}

	static List<String> optionPage( float uiW, int page ) {
		List<List<String>> pages = pages( uiW );
		return pages.get( Math.max( 0, Math.min( page, pages.size() - 1 ) ) );
	}

	private static List<List<String>> pages( float uiW ) {
		List<List<String>> out = new ArrayList<>();
		List<String> all = options( uiW );
		List<List<String>> one = new ArrayList<>();
		wrap( all, uiW, one );
		if (one.size() == 1) {
			out.add( one.get( 0 ) );
			return out;
		}
		//several pages: each starts with the pager, which is not one of the options
		float room = uiW - minWidth( PAGER ) - GAP;
		List<String> page = new ArrayList<>();
		float used = 0;
		for (String id : all) {
			float need = minWidth( id ) + ( page.isEmpty() ? 0 : GAP );
			if (!page.isEmpty() && used + need > room) {
				out.add( page );
				page = new ArrayList<>();
				need = minWidth( id );
				used = 0;
			}
			page.add( id );
			used += need;
		}
		if (!page.isEmpty()) out.add( page );
		return out;
	}

	static Strip stripLayout( Edge edge, float uiW, float uiH, boolean collapsed, boolean extrasOpen ) {
		return stripLayout( edge, uiW, uiH, collapsed, extrasOpen, 0 );
	}

	//Opened: full-width rows of 14 px on the chosen edge. Row 1 = Up Exp name Tab ! X, row 2 = View Free Pick Copy Dmp + _
	//(one row on a wide screen). "+" adds a third row: one page of the options, with a pager when there are several pages.
	//Collapsed: one 20x14 "UI" tab in the bottom-left (or top-left) corner.
	static Strip stripLayout( Edge edge, float uiW, float uiH, boolean collapsed, boolean extrasOpen, int optionsPage ) {
		List<Cell> cells = new ArrayList<>();
		if (collapsed) {
			float y = edge == Edge.TOP ? 0 : uiH - ROW_HEIGHT;
			cells.add( new Cell( TAB, 0, y, TAB_WIDTH, ROW_HEIGHT ) );
			return new Strip( cells, 0, y, TAB_WIDTH, ROW_HEIGHT );
		}
		List<List<String>> rows = new ArrayList<>();
		if (uiW >= ONE_ROW_WIDTH) {
			List<String> all = new ArrayList<>( java.util.Arrays.asList( ROW_ONE ) );
			all.addAll( rowTwo( uiW ) );
			wrap( all, uiW, rows );
		} else {
			rows.add( java.util.Arrays.asList( ROW_ONE ) );
			rows.add( rowTwo( uiW ) );
		}
		if (extrasOpen) {
			List<String> options = new ArrayList<>();
			if (optionPageCount( uiW ) > 1) options.add( PAGER );
			options.addAll( optionPage( uiW, optionsPage ) );
			rows.add( options );
		}
		float blockH = rows.size() * ROW_HEIGHT + ( rows.size() - 1 ) * GAP;
		float by = edge == Edge.TOP ? 0 : uiH - blockH;
		for (int r = 0; r < rows.size(); r++) {
			List<String> ids = rows.get( r );
			float used = ( ids.size() - 1 ) * GAP;
			for (String id : ids) used += minWidth( id );
			float spare = uiW - used;
			boolean hasLabel = ids.contains( LABEL );
			float each = hasLabel ? 0 : spare / ids.size();
			float x = 0;
			float y = by + r * ( ROW_HEIGHT + GAP );
			for (String id : ids) {
				float w = minWidth( id ) + ( hasLabel ? ( id.equals( LABEL ) ? spare : 0 ) : each );
				cells.add( new Cell( id, x, y, w, ROW_HEIGHT ) );
				x += w + GAP;
			}
		}
		return new Strip( cells, 0, by, uiW, blockH );
	}

	//Packs buttons into rows no wider than the screen, in order.
	private static void wrap( List<String> ids, float uiW, List<List<String>> rows ) {
		List<String> row = new ArrayList<>();
		float used = 0;
		for (String id : ids) {
			float need = minWidth( id ) + ( row.isEmpty() ? 0 : GAP );
			if (!row.isEmpty() && used + need > uiW) {
				rows.add( row );
				row = new ArrayList<>();
				need = minWidth( id );
				used = 0;
			}
			row.add( id );
			used += need;
		}
		if (!row.isEmpty()) rows.add( row );
	}

	// ---- panel placement ----

	static final float PANEL_MARGIN = 2f;
	private static final float LANDSCAPE_PANEL_WIDTH = 200f;

	//Where the info panel goes: the edge away from the selection (the side with more room when the selection is taller
	//than half the screen), stacked beside the strip when the strip is on the same edge, never over the selection.
	//Portrait = full width; landscape = at most 200 wide, in the horizontal half opposite the selection.
	//sel = {x, y, w, h} in ui px; stripH = height of the strip block on stripEdge. Returns {x, y, w, h}.
	static float[] panelPlace( float[] sel, float uiW, float uiH, Edge stripEdge, float stripH, float panelH ) {
		boolean narrow = uiW < ONE_ROW_WIDTH;
		float w = narrow ? uiW - 2 * PANEL_MARGIN : Math.min( LANDSCAPE_PANEL_WIDTH, uiW - 2 * PANEL_MARGIN );
		float x = narrow || sel[0] + sel[2] / 2f >= uiW / 2f ? PANEL_MARGIN : uiW - w - PANEL_MARGIN;
		float above = sel[1];
		float below = uiH - ( sel[1] + sel[3] );
		Edge want;
		if (sel[3] > uiH / 2f) want = above > below ? Edge.TOP : Edge.BOTTOM;
		else want = sel[1] + sel[3] / 2f < uiH / 2f ? Edge.BOTTOM : Edge.TOP;
		float[] first = panelAt( want, x, w, uiH, stripEdge, stripH, panelH );
		if (!overlap( first, sel )) return first;
		float[] second = panelAt( want.other(), x, w, uiH, stripEdge, stripH, panelH );
		//both spots cover part of a tall selection: take the one that covers less
		return overlapArea( second, sel ) < overlapArea( first, sel ) ? second : first;
	}

	private static float[] panelAt( Edge edge, float x, float w, float uiH, Edge stripEdge, float stripH, float panelH ) {
		float stack = edge == stripEdge ? stripH + GAP : 0;
		float y = edge == Edge.TOP ? stack : uiH - stack - panelH;
		return new float[]{ x, y, w, panelH };
	}

	private static float overlapArea( float[] a, float[] b ) {
		float w = Math.min( a[0] + a[2], b[0] + b[2] ) - Math.max( a[0], b[0] );
		float h = Math.min( a[1] + a[3], b[1] + b[3] ) - Math.max( a[1], b[1] );
		return w > 0 && h > 0 ? w * h : 0;
	}

	private static boolean overlap( float[] a, float[] b ) {
		return a[0] < b[0] + b[2] && b[0] < a[0] + a[2] && a[1] < b[1] + b[3] && b[1] < a[1] + a[3];
	}
}
