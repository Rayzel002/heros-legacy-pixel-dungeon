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
import java.util.Arrays;
import java.util.List;

//One turn of the deer's light, as rules: warning the next octant with the mirrors as they are, and landing the warned one on the cells that
//are still reached. The deer's behaviour calls these and only adds the damage and the pictures, so the proofs that standing still never
//works (GazePlanTest) run the very same code. An octant's reach is the wedge his light lights (a mirror blocks it and is seen,
//the cells behind it are shadow) plus, for each mirror the light reaches, the cells between it and him and his own cell: the light
//goes back along the ray, and the mirror shatters. A mirror in another's shadow waits for a later pass. Pure, so it is unit-tested.
public class GazeRules {

	//What one landing did: the cells hit (never his own), the mirrors that sent his light back (they are gone from the field), and how many
	//of those reflections hit him (all of them).
	static class Result {
		final int[] hit;
		final int[] shattered;
		final int deerHits;

		Result( int[] hit, int[] shattered, int deerHits ) {
			this.hit = hit;
			this.shattered = shattered;
			this.deerHits = deerHits;
		}
	}

	private static final Result NOTHING = new Result( new int[0], new int[0], 0 );

	//What blocks his light now: the walls only. A mirror does not block the way ShadowCaster sees (a one-cell blocker gives a thin, ragged
	//wedge); its shadow is mirrorShadow.
	static boolean[] blocking( GazeArena arena, MirrorField mirrors ) {
		return arena.solid.clone();
	}

	//The cells behind the mirrors: each mirror shades a cone from the deer through the four corners of its cell, so a cell farther out whose
	//centre lies inside that angle is in the dark.
	static boolean[] mirrorShadow( GazeArena arena, MirrorField mirrors ) {
		boolean[] dark = new boolean[arena.width * arena.height];
		for (int mirror : mirrors.cells()) {
			double[] cone = MirrorPlan.cone( arena.deer, mirror, arena.width );
			for (int c = 0; c < dark.length; c++) {
				if (!dark[c] && arena.inRoom[c] && c != arena.deer && MirrorPlan.inCone( cone, arena.deer, c, arena.width )) dark[c] = true;
			}
		}
		return dark;
	}

	//The cells of this octant his light reaches: seen past the walls, and not in a mirror's dark.
	private static int[] lit( GazeArena arena, MirrorField mirrors, int octant ) {
		int[] seen = GazePlan.lit( arena.deer, octant, arena.width, arena.height, blocking( arena, mirrors ), arena.inRoom );
		boolean[] dark = mirrorShadow( arena, mirrors );
		int[] found = new int[seen.length];
		int n = 0;
		for (int c : seen) if (!dark[c]) found[n++] = c;
		return Arrays.copyOf( found, n );
	}

	private static boolean contains( int[] cells, int cell ) {
		for (int c : cells) if (c == cell) return true;
		return false;
	}

	//The mirrors his light reaches in this octant now, in cell order: the ones that will send it back.
	static int[] reflecting( GazeArena arena, MirrorField mirrors, int octant ) {
		int[] lit = lit( arena, mirrors, octant );
		int[] found = new int[mirrors.count()];
		int n = 0;
		for (int cell : mirrors.cells()) if (contains( lit, cell )) found[n++] = cell;
		int[] result = Arrays.copyOf( found, n );
		Arrays.sort( result );
		return result;
	}

	//Every cell the light of this octant touches now, in cell order; his own cell is in it when a mirror is lit.
	static int[] reach( GazeArena arena, MirrorField mirrors, int octant ) {
		List<Integer> cells = new ArrayList<>();
		for (int c : lit( arena, mirrors, octant )) cells.add( c );
		for (int mirror : reflecting( arena, mirrors, octant )) {
			for (int c : MirrorPlan.between( arena.deer, mirror, arena.width )) if (!cells.contains( c )) cells.add( c );
			if (!cells.contains( arena.deer )) cells.add( arena.deer );
		}
		java.util.Collections.sort( cells );
		int[] found = new int[cells.size()];
		for (int i = 0; i < found.length; i++) found[i] = cells.get( i );
		return found;
	}

	//The cells in shadow now: behind a wall, or behind a mirror (never a wall cell itself).
	static int[] shadowCells( GazeArena arena, MirrorField mirrors ) {
		boolean[] dark = mirrorShadow( arena, mirrors );
		for (int c : GazePlan.shadowCells( arena.deer, arena.width, arena.height, blocking( arena, mirrors ), arena.inRoom )) dark[c] = true;
		int[] found = new int[dark.length];
		int n = 0;
		for (int c = 0; c < dark.length; c++) if (dark[c] && arena.inRoom[c] && !arena.solid[c] && c != arena.deer) found[n++] = c;
		return Arrays.copyOf( found, n );
	}

	//A mirror his light will reach (not inside another mirror's shadow): the one that will work.
	static boolean facingLit( GazeArena arena, MirrorField mirrors, int cell ) {
		return mirrors.has( cell ) && !contains( shadowCells( arena, mirrors ), cell );
	}

	//Warns the clock's next octant: its cells are what the light reaches NOW, and the facing mirrors that will reflect are recorded.
	//False when the clock has not started or holds a warning.
	static boolean warn( GazeClock clock, MirrorField mirrors, GazeArena arena, float now ) {
		if (!clock.started() || clock.pending()) return false;
		return clock.warn( reach( arena, mirrors, clock.next ), reflecting( arena, mirrors, clock.next ), now );
	}

	//Lands the warned octant: a cell is hit when it was warned and the light still reaches it (a mirror shattered in between only takes
	//cells away, and nothing unwarned is ever hit). A mirror sends the light back only when it was warned to and is still lit; it shatters,
	//and he takes REFLECT_DAMAGE (a body on a cell between takes the gaze but does not stop it). In the grace circle the
	//octant lands and the light moves on, but nothing is hit and nothing shatters.
	static Result land( GazeClock clock, MirrorField mirrors, GazeArena arena, boolean grace ) {
		int octant = clock.warnedOctant;
		int[] warned = clock.cells;
		int[] warnedMirrors = clock.mirrors;
		clock.land();
		if (octant < 0 || grace) return NOTHING;
		boolean[] reached = new boolean[arena.width * arena.height];
		for (int c : reach( arena, mirrors, octant )) reached[c] = true;
		List<Integer> hit = new ArrayList<>();
		for (int c : warned) if (c != arena.deer && reached[c]) hit.add( c );
		int[] lit = reflecting( arena, mirrors, octant );
		List<Integer> shattered = new ArrayList<>();
		int deerHits = 0;
		for (int mirror : warnedMirrors) {
			if (!contains( lit, mirror )) continue;
			deerHits++;
			mirrors.shatter( mirror );
			shattered.add( mirror );
		}
		return new Result( toArray( hit ), toArray( shattered ), deerHits );
	}

	private static int[] toArray( List<Integer> list ) {
		int[] found = new int[list.size()];
		for (int i = 0; i < found.length; i++) found[i] = list.get( i );
		return found;
	}
}
