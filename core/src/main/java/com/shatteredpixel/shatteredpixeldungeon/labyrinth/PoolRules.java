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

//Pure rules for the Drowned Mother's pool: when the water shows its curse and grips, where the hidden curse tiles fall,
//the pointer's line, when a Remove Curse must be given again and the patch of water a cleanse covers. Cells are
//indices into a row-major map; no engine imports, so they are unit-tested.
public class PoolRules {

	//First guesses, tuned after play.
	//Turns the grip roots the hero, and the damage range it drains (inclusive).
	public static final int GRIP_ROOT_TURNS = 2;
	public static final int GRIP_DRAIN_MIN = 1;
	public static final int GRIP_DRAIN_MAX = 2;
	//What a hidden curse tile of her room drains (the nave water keeps the range above).
	public static final int PUDDLE_DRAIN = 1;
	//The hidden curse: the share of the arena's stone each set covers (the first set, then after each blow), and the turns its
	//tiles show before they vanish.
	private static final float[] CURSE_FILL = { 0.50f, 0.65f, 0.80f };
	public static final int CURSE_FLASH_TURNS = 2;
	//The first set shows longer: the hero must learn that the patches exist and memorise them.
	public static final int FIRST_CURSE_FLASH_TURNS = 4;
	//The first set waits until the hero is this many cells (Chebyshev) from the door cell.
	private static final int FIRST_CURSE_DEPTH = 2;
	//Each hundred failed layouts the fill drops by this much; after CURSE_TRIES a straight safe lane is cut instead.
	private static final float CURSE_RELIEF = 0.01f;
	private static final int CURSE_TRIES = 3000;
	//As Tengu's traps bound the distance from the hero (7 * fill to 4 + 4 * fill), the shortest safe route may be no shorter
	//than the straight way plus ROUTE_MIN_EXTRA and no longer than it plus ROUTE_MAX_EXTRA (the bare floor's own detour counts as
	//the straight way when it is longer).
	public static final int ROUTE_MIN_EXTRA = 2;
	public static final int ROUTE_MAX_EXTRA = 5;
	//The curse falls only on stone between the hero and the stand: cells a route through which costs at most this many extra steps.
	public static final int ZONE_SLACK = 4;

	//How many turns the nth set shows before it hides: longer for the first.
	public static int flashTurns( int set ) {
		return set <= 0 ? FIRST_CURSE_FLASH_TURNS : CURSE_FLASH_TURNS;
	}

	//Whether the hero stands far enough inside her room for the first set to be laid: two steps from the door cell.
	public static boolean firstCurseReady( int hero, int door, int width ) {
		if (hero < 0 || door < 0) return false;
		return Math.max( Math.abs( hero % width - door % width ), Math.abs( hero / width - door / width ) ) >= FIRST_CURSE_DEPTH;
	}

	//The share of stone the nth set covers (0 for the first), the last share for any later one.
	public static float curseFill( int set ) {
		return CURSE_FILL[Math.max( 0, Math.min( set, CURSE_FILL.length - 1 ) )];
	}

	//Seconds between curse wisps on one cell: thick in her arena, slower in the nave's water.
	public static final float WISP_INTERVAL_ARENA = 0.35f;
	public static final float WISP_INTERVAL_NAVE = 1.2f;
	//Wisp kinds by a roll of 0-9: 6 wisps, 3 shadow wisps, 1 bubble.
	public static final int WISP_CURSE = 0, WISP_SHADOW = 1, WISP_BUBBLE = 2;
	//The slow pulse of the cursed water's overlay (alpha = base +- amplitude), puddles drawn denser.
	public static final float PULSE_PERIOD = 2.4f;
	public static final float WATER_BASE = 0.55f, WATER_AMP = 0.15f;
	//The cursed stone is drawn solid; it reads by a slow violet glow (a tint towards the curse's glint) instead of by alpha.
	public static final float PUDDLE_BASE = 1f;
	public static final int CURSE_GLOW_COLOR = 0x7D3AA8;
	public static final float CURSE_GLOW_MIN = 0.1f, CURSE_GLOW_MAX = 0.25f, CURSE_GLOW_PERIOD = 1.8f;

	//The cursed stone's violet tint strength at time t: a sine between CURSE_GLOW_MIN and CURSE_GLOW_MAX.
	public static float curseGlow( float t ) {
		float wave = 0.5f + 0.5f * (float) Math.sin( 2 * Math.PI * t / CURSE_GLOW_PERIOD );
		return CURSE_GLOW_MIN + ( CURSE_GLOW_MAX - CURSE_GLOW_MIN ) * wave;
	}

	//The overlay's alpha at time t: base plus a sine of amplitude amp and the given period, kept in 0..1. No period, no pulse.
	public static float pulseAlpha( float t, float base, float amp, float period ) {
		float wave = period > 0f ? amp * (float) Math.sin( 2 * Math.PI * t / period ) : 0f;
		return Math.max( 0f, Math.min( 1f, base + wave ) );
	}

	public static float wispInterval( boolean inArena ) {
		return inArena ? WISP_INTERVAL_ARENA : WISP_INTERVAL_NAVE;
	}

	//Which particle a roll of 0-9 gives: six wisps, three shadow wisps, one bubble.
	public static int wispKind( int roll ) {
		return roll < 6 ? WISP_CURSE : roll < 9 ? WISP_SHADOW : WISP_BUBBLE;
	}

	//Cursed water gives off curse wisps, but only where the hero can see it (cleansed water is quiet).
	public static boolean curseEmits( boolean isWater, boolean cursed, boolean inView ) {
		return isWater && cursed && inView;
	}

	//Remove Curse scrolls the lair offers for the Mother's ending: exactly one (the words are taught on arrival, and
	//reading it over her body identifies it anyway).
	public static final int SCROLLS_OWED = 1;

	//The altar is bare when the lair is made: the scroll is made by the ending ritual when she falls (DrownedShrine.onMotherDeath).
	public static final int ALTAR_SCROLLS_AT_START = 0;

	//Scrolls the ritual makes at her death: none when it already ran (the recovery path owns a lost scroll after that), else
	//whatever of the one owed is not already held or lying there.
	public static int ritualScrolls( boolean ritualDone, int held ) {
		return ritualDone ? 0 : scrollsMissing( held );
	}

	//How many more scrolls must be given when held of them are already in the bag or on the floor.
	public static int scrollsMissing( int held ) {
		return Math.max( 0, SCROLLS_OWED - Math.max( 0, held ) );
	}

	//The remains wait and nothing can free the saint: a Remove Curse must lie by the altar again.
	public static boolean needsSpareScroll( boolean remainsPresent, boolean saintFreed, boolean holdsScroll ) {
		return remainsPresent && !saintFreed && !holdsScroll;
	}

	//The niche behind the altar opens once, when the saint is freed and its sealed cell is still wall.
	public static boolean opensNiche( boolean purified, boolean sealedIsWall ) {
		return purified && sealedIsWall;
	}

	//The open cells within radius (a square, Chebyshev distance) of center, lowest first.
	public static int[] patch( int center, int width, int height, boolean[] open, int radius ) {
		if (center < 0 || center >= width * height) return new int[0];
		int cx = center % width, cy = center / width;
		int[] found = new int[( 2 * radius + 1 ) * ( 2 * radius + 1 )];
		int n = 0;
		for (int y = Math.max( 0, cy - radius ); y <= Math.min( height - 1, cy + radius ); y++) {
			for (int x = Math.max( 0, cx - radius ); x <= Math.min( width - 1, cx + radius ); x++) {
				if (open[y * width + x]) found[n++] = y * width + x;
			}
		}
		return java.util.Arrays.copyOf( found, n );
	}

	//Black water of her room grips whoever wades in, while she lives and her curse has not been lifted.
	public static boolean grips( boolean inBeastRoom, boolean isWater, boolean cursed, boolean motherAlive ) {
		return inBeastRoom && isWater && cursed && motherAlive;
	}

	//A random set of hidden curse tiles, as Tengu lays his traps: each stone cell of the zone between the hero (from) and the lit
	//stand (to) is cursed by chance fill, uncorrelated. A set is kept only when the shortest eight-way route over the floor and off
	//the curse is neither shorter than the straight way plus ROUTE_MIN_EXTRA nor longer than it plus ROUTE_MAX_EXTRA; each
	//hundred failures lower the fill a little, and the last resort is a set with a straight lane cut through it. No route over
	//the bare floor means no curse. The same seed gives the same set; the arrays passed in are not changed.
	public static boolean[] curseTiles( boolean[] floor, boolean[] candidates, int width, int from, int to, float fill, long seed ) {
		int length = floor.length;
		boolean[] open = new boolean[length];
		for (int c = 0; c < length; c++) open[c] = floor[c] || c == from || c == to;
		int[] lane = route( open, width, from, to );
		if (lane == null) return new boolean[length];
		int straight = Math.max( Math.abs( from % width - to % width ), Math.abs( from / width - to / width ) );
		straight = Math.max( straight, lane.length );
		boolean[] zone = curseZone( floor, candidates, width, from, to );
		java.util.Random random = new java.util.Random( seed );
		for (int tries = 0; tries < CURSE_TRIES; tries++) {
			float now = fill - CURSE_RELIEF * ( tries / 100 );
			if (now <= 0f) break;
			boolean[] curse = scatter( zone, now, random );
			boolean[] walk = open.clone();
			for (int c = 0; c < length; c++) if (curse[c]) walk[c] = false;
			int[] way = route( walk, width, from, to );
			if (way != null && way.length >= straight + ROUTE_MIN_EXTRA && way.length <= straight + ROUTE_MAX_EXTRA) return curse;
		}
		boolean[] curse = scatter( zone, fill, random );
		for (int c : lane) curse[c] = false;
		return curse;
	}

	private static boolean[] scatter( boolean[] zone, float fill, java.util.Random random ) {
		boolean[] curse = new boolean[zone.length];
		for (int c = 0; c < curse.length; c++) curse[c] = zone[c] && random.nextFloat() < fill;
		return curse;
	}

	//The cells the curse may fall on: candidates (never from or to) that lie on a route from from to to costing at most ZONE_SLACK
	//steps more than the shortest one over the bare floor. Empty when no route joins them.
	public static boolean[] curseZone( boolean[] floor, boolean[] candidates, int width, int from, int to ) {
		int length = floor.length;
		boolean[] open = new boolean[length];
		for (int c = 0; c < length; c++) open[c] = floor[c] || c == from || c == to;
		boolean[] zone = new boolean[length];
		if (from < 0 || to < 0 || from >= length || to >= length || !open[from] || !open[to]) return zone;
		int[] fromHere = distances( open, width, from ), toThere = distances( open, width, to );
		int base = fromHere[to];
		if (base < 0) return zone;
		for (int c = 0; c < length; c++) {
			zone[c] = candidates[c] && c != from && c != to && fromHere[c] >= 0 && toThere[c] >= 0
					&& fromHere[c] + toThere[c] <= base + ZONE_SLACK;
		}
		return zone;
	}

	//Eight-way steps from src to every walkable cell (-1 where none).
	private static int[] distances( boolean[] walkable, int width, int src ) {
		int length = walkable.length;
		int[] dist = new int[length];
		java.util.Arrays.fill( dist, -1 );
		java.util.ArrayDeque<Integer> queue = new java.util.ArrayDeque<>();
		queue.add( src );
		dist[src] = 0;
		while (!queue.isEmpty()) {
			int c = queue.poll();
			for (int dy = -1; dy <= 1; dy++) {
				for (int dx = -1; dx <= 1; dx++) {
					int nx = c % width + dx, ny = c / width + dy;
					if (nx < 0 || nx >= width || ny < 0) continue;
					int n = ny * width + nx;
					if (n >= length || dist[n] >= 0 || !walkable[n]) continue;
					dist[n] = dist[c] + 1;
					queue.add( n );
				}
			}
		}
		return dist;
	}

	//The cells of a shortest eight-way route from from to to over walkable cells (not from, to last), or null for none.
	static int[] route( boolean[] walkable, int width, int from, int to ) {
		int length = walkable.length;
		if (from < 0 || to < 0 || from >= length || to >= length || !walkable[from] || !walkable[to]) return null;
		int[] parent = new int[length];
		java.util.Arrays.fill( parent, -2 );
		java.util.ArrayDeque<Integer> queue = new java.util.ArrayDeque<>();
		queue.add( from );
		parent[from] = -1;
		while (!queue.isEmpty() && parent[to] == -2) {
			int c = queue.poll();
			for (int dy = -1; dy <= 1; dy++) {
				for (int dx = -1; dx <= 1; dx++) {
					int nx = c % width + dx, ny = c / width + dy;
					if (nx < 0 || nx >= width || ny < 0) continue;
					int n = ny * width + nx;
					if (n >= length || parent[n] != -2 || !walkable[n]) continue;
					parent[n] = c;
					queue.add( n );
				}
			}
		}
		if (parent[to] == -2) return null;
		int steps = 0;
		for (int c = to; c != from; c = parent[c]) steps++;
		int[] cells = new int[steps];
		for (int c = to, i = steps - 1; c != from; c = parent[c], i--) cells[i] = c;
		return cells;
	}

	//The first cells of the straight line (Bresenham) from the hero toward the target, at most count of them and never the
	//hero's own: the motes that point the way. The target itself ends the line.
	public static int[] pointer( int hero, int target, int width, int count ) {
		if (hero < 0 || target < 0 || hero == target || count <= 0) return new int[0];
		int x = hero % width, y = hero / width, x1 = target % width, y1 = target / width;
		int dx = Math.abs( x1 - x ), dy = -Math.abs( y1 - y );
		int sx = x < x1 ? 1 : -1, sy = y < y1 ? 1 : -1;
		int err = dx + dy;
		int[] cells = new int[count];
		int n = 0;
		while (n < count && !( x == x1 && y == y1 )) {
			int e2 = 2 * err;
			if (e2 >= dy) {
				err += dy;
				x += sx;
			}
			if (e2 <= dx) {
				err += dx;
				y += sy;
			}
			cells[n++] = y * width + x;
		}
		return java.util.Arrays.copyOf( cells, n );
	}

	//Whether eight-way steps over walkable cells join from to to (both must be walkable themselves).
	public static boolean dryRoute( boolean[] walkable, int width, int from, int to ) {
		if (from < 0 || to < 0 || from >= walkable.length || to >= walkable.length || !walkable[from] || !walkable[to]) {
			return false;
		}
		boolean[] seen = new boolean[walkable.length];
		java.util.ArrayDeque<Integer> queue = new java.util.ArrayDeque<>();
		queue.add( from );
		seen[from] = true;
		while (!queue.isEmpty()) {
			int c = queue.poll();
			if (c == to) return true;
			int x = c % width, y = c / width;
			for (int dy = -1; dy <= 1; dy++) {
				for (int dx = -1; dx <= 1; dx++) {
					int nx = x + dx, ny = y + dy;
					if (nx < 0 || nx >= width || ny < 0) continue;
					int n = ny * width + nx;
					if (n >= walkable.length || seen[n] || !walkable[n]) continue;
					seen[n] = true;
					queue.add( n );
				}
			}
		}
		return false;
	}
}
