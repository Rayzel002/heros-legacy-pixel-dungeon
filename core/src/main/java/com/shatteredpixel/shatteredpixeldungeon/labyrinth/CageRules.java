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

//Pure rules for phase one of the Drowned Mother, "the caged mother": the three seals on the stands, the cage bars, and the
//corrupted beam (when she may use it, and the line it takes). Cells are indices into a row-major map; no engine imports, so
//they are unit-tested. First guesses, tuned after play.
public class CageRules {

	//Blows a seal takes, and how many seals there are (one on each of the holy light's stands).
	public static final int SEAL_BLOWS = 3;
	public static final int SEAL_COUNT = 3;

	//The corrupted beam: damage, turns of blindness, and the quiet turns after one lands (one clock shared by every use).
	public static final int BEAM_DAMAGE = 3;
	public static final int BEAM_BLIND_TURNS = 1;
	public static final int BEAM_COOLDOWN = 4;
	//The seal defence's patch: how far (Chebyshev) from the hero it reaches.
	public static final int AREA_RADIUS = 3;
	//The longest warning any beam shows, in turns.
	public static final int MAX_WARN_TURNS = 3;
	//Quiet turns after a seal breaks (the new curse set flashes meanwhile), and before the first beam after the first set is laid.
	public static final int BREAK_GRACE = BEAM_COOLDOWN;
	public static final int FIRST_BEAM_DELAY = PoolRules.FIRST_CURSE_FLASH_TURNS;

	//One blow on a seal counts one of its blows, whatever the weapon; none that drew no blood.
	public static int sealDamage( int dmg ) {
		return dmg > 0 ? 1 : 0;
	}

	//Only the lit seal can be struck, and none once she is free.
	public static boolean sealActive( int index, int lightIndex, boolean phaseTwo ) {
		return !phaseTwo && index == lightIndex && index >= 0 && index < SEAL_COUNT;
	}

	//The seals still standing: the lit one and every one after it, in phase one while she lives; none otherwise.
	public static int[] sealsStanding( int lightIndex, boolean phaseTwo, boolean motherAlive ) {
		if (phaseTwo || !motherAlive) return new int[0];
		int first = Math.max( 0, lightIndex );
		int[] standing = new int[Math.max( 0, SEAL_COUNT - first )];
		for (int i = 0; i < standing.length; i++) standing[i] = first + i;
		return standing;
	}

	//The standing seals that are not on the level (an older save, made before seals existed): they are put back.
	public static int[] missingSeals( int lightIndex, boolean phaseTwo, boolean motherAlive, boolean[] present ) {
		int[] standing = sealsStanding( lightIndex, phaseTwo, motherAlive );
		int[] missing = new int[standing.length];
		int n = 0;
		for (int index : standing) {
			if (index >= present.length || !present[index]) missing[n++] = index;
		}
		return java.util.Arrays.copyOf( missing, n );
	}

	//How many seals have lashed her, read from her health (70 -> 58 -> 46 -> 35): a seal that broke can never come back, even
	//when a save was made before the light index moved on.
	public static int lashesTaken( int hp, int ht ) {
		int simulated = ht, lashes = 0;
		while (lashes < SEAL_COUNT && simulated > hp) {
			int chunk = MotherRules.phaseOneDamage( 1, simulated, ht );
			if (chunk <= 0) break;
			simulated -= chunk;
			lashes++;
		}
		return lashes;
	}

	//The stands whose seals still stand and are not the target: the hero cannot walk through them.
	public static int[] blockingStands( int[] spots, int lightIndex ) {
		int first = Math.max( 0, lightIndex + 1 );
		if (first >= spots.length) return new int[0];
		return java.util.Arrays.copyOfRange( spots, first, spots.length );
	}

	//The cage bar that holds her toward a seal: the cell beside her in that seal's direction.
	public static int barCell( int her, int seal, int width ) {
		int dx = Integer.signum( seal % width - her % width );
		int dy = Integer.signum( seal / width - her / width );
		return her + dy * width + dx;
	}

	//Which way the corrupted beam is used. HELD: at a hero rooted by a hidden curse tile. BLOCK: across the cell in front of a
	//hero walking to the lit seal. AREA: over a patch around a hero working at the lit seal, but for one safe tile.
	public enum Use { NONE, HELD, BLOCK, AREA }

	//What her beam does now. Only when its clock is ready, in phase one, at a sighted hero in her arena. A hero rooted on a
	//curse tile is HELD (before anything else). A rooted, paralysed or held hero is otherwise left alone, so no two punishments
	//ever chain. Beside the lit seal: AREA when a clean safe tile exists; never BLOCK there. Elsewhere: BLOCK when a front
	//cell is clear of the hero.
	public static Use chooseUse( boolean heroInArena, boolean heroRootedOnCurse, boolean heroHelpless, boolean heroBlind,
			boolean phaseTwo, boolean nearSeal, boolean frontBeam, boolean areaBeam, boolean ready ) {
		if (!ready || phaseTwo || !heroInArena || heroBlind) return Use.NONE;
		if (heroRootedOnCurse) return Use.HELD;
		if (heroHelpless) return Use.NONE;
		if (nearSeal) return areaBeam ? Use.AREA : Use.NONE;
		return frontBeam ? Use.BLOCK : Use.NONE;
	}

	private static final int[][] AROUND = { { 0, -1 }, { 1, 0 }, { 0, 1 }, { -1, 0 }, { 1, -1 }, { 1, 1 }, { -1, 1 }, { -1, -1 } };

	//The cells the hero may be about to step on, nearest the seal first: the hero's floor neighbours that are no farther from the
	//seal than the hero is, by the shortest eight-way route over the BARE floor handed in (hidden curse tiles are never part of
	//it, so the safe path cannot leak). Equally near cells come in random order. Empty beside the seal or when it cannot be
	//reached.
	public static int[] frontCandidates( int hero, int seal, boolean[] floor, int width, java.util.Random random ) {
		int length = floor.length, height = width <= 0 ? 0 : length / width;
		if (hero < 0 || seal < 0 || hero >= length || seal >= length || !floor[seal]) return new int[0];
		int[] distance = new int[length];
		java.util.Arrays.fill( distance, -1 );
		java.util.ArrayDeque<Integer> queue = new java.util.ArrayDeque<>();
		queue.add( seal );
		distance[seal] = 0;
		while (!queue.isEmpty()) {
			int c = queue.poll();
			for (int[] d : AROUND) {
				int nx = c % width + d[0], ny = c / width + d[1];
				if (nx < 0 || nx >= width || ny < 0 || ny >= height) continue;
				int n = ny * width + nx;
				if (!floor[n] || distance[n] >= 0) continue;
				distance[n] = distance[c] + 1;
				queue.add( n );
			}
		}
		if (distance[hero] <= 1) return new int[0];
		java.util.ArrayList<Integer> fronts = new java.util.ArrayList<>();
		for (int[] d : AROUND) {
			int nx = hero % width + d[0], ny = hero / width + d[1];
			if (nx < 0 || nx >= width || ny < 0 || ny >= height) continue;
			int n = ny * width + nx;
			if (floor[n] && distance[n] >= 0 && distance[n] <= distance[hero]) fronts.add( n );
		}
		java.util.Collections.shuffle( fronts, random );
		fronts.sort( ( a, b ) -> Integer.compare( distance[a], distance[b] ) );
		int[] found = new int[fronts.size()];
		for (int i = 0; i < found.length; i++) found[i] = fronts.get( i );
		return found;
	}

	//The blocking beam's line: the ray from her through the first front cell whose line misses the hero's own tile (and does
	//reach that cell). Empty when every line would hit the hero: then there is no beam and the clock stays ready.
	public static int[] blockPath( int her, int hero, int[] fronts, int width, int height, boolean[] stops ) {
		for (int front : fronts) {
			int[] path = ray( her, front, width, height, stops );
			boolean reaches = false, hits = false;
			for (int c : path) {
				reaches |= c == front;
				hits |= c == hero;
			}
			if (reaches && !hits) return path;
		}
		return new int[0];
	}

	//Whether a hero whose step takes this long can still get off the area beam: the warning is never longer than MAX_WARN_TURNS.
	public static boolean warningFits( float heroCooldown ) {
		return MotherRules.warnTurns( heroCooldown ) <= MAX_WARN_TURNS;
	}

	//The one tile the area beam spares: a random eight-way neighbour of the hero that is stone, not a curse tile (hidden or
	//shown), nobody stands on it and it is neither her cell nor the seal's. -1 when there is none (then no area beam).
	public static int safeTile( int hero, boolean[] stone, boolean[] cursed, boolean[] occupied, int her, int seal, int width, int height,
			java.util.Random random ) {
		java.util.ArrayList<Integer> tiles = new java.util.ArrayList<>();
		for (int[] d : AROUND) {
			int nx = hero % width + d[0], ny = hero / width + d[1];
			if (nx < 0 || nx >= width || ny < 0 || ny >= height) continue;
			int n = ny * width + nx;
			if (stone[n] && !cursed[n] && !occupied[n] && n != her && n != seal) tiles.add( n );
		}
		return tiles.isEmpty() ? -1 : tiles.get( random.nextInt( tiles.size() ) );
	}

	//The patch of the seal defence (as the DM-300's falling rocks, DM300.dropRocks): within radius of the hero, every open
	//cell but the safe one is covered with a chance of 1 in its distance, so the hero's tile and its neighbours always are.
	public static int[] area( int center, int safe, boolean[] open, int width, int height, int radius, java.util.Random random ) {
		java.util.ArrayList<Integer> covered = new java.util.ArrayList<>();
		for (int dy = -radius; dy <= radius; dy++) {
			for (int dx = -radius; dx <= radius; dx++) {
				int x = center % width + dx, y = center / width + dy;
				if (x < 0 || x >= width || y < 0 || y >= height) continue;
				int c = y * width + x;
				if (c == safe || c != center && !open[c]) continue;
				if (random.nextInt( Math.max( 1, Math.max( Math.abs( dx ), Math.abs( dy ) ) ) ) == 0) covered.add( c );
			}
		}
		int[] cells = new int[covered.size()];
		for (int i = 0; i < cells.length; i++) cells[i] = covered.get( i );
		return cells;
	}

	//The cells of a straight line (Bresenham) from from through through and on, up to the map's edge or the first stop cell (not
	//lit itself); never from's own cell. The warning and the hit both use this stored line, so they always agree.
	public static int[] ray( int from, int through, int width, int height, boolean[] stops ) {
		if (from < 0 || through < 0 || from == through || width <= 0) return new int[0];
		int x = from % width, y = from / width, x1 = through % width, y1 = through / width;
		int dx = Math.abs( x1 - x ), dy = -Math.abs( y1 - y );
		int sx = x < x1 ? 1 : -1, sy = y < y1 ? 1 : -1;
		int err = dx + dy;
		int[] cells = new int[Math.max( width, height )];
		int n = 0;
		while (n < cells.length) {
			int e2 = 2 * err;
			if (e2 >= dy) {
				err += dy;
				x += sx;
			}
			if (e2 <= dx) {
				err += dx;
				y += sy;
			}
			if (x < 0 || x >= width || y < 0 || y >= height) break;
			int cell = y * width + x;
			if (cell < stops.length && stops[cell]) break;
			cells[n++] = cell;
		}
		return java.util.Arrays.copyOf( cells, n );
	}
}
