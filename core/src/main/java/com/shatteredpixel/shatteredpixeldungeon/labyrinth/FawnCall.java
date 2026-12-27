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

import com.watabou.utils.Bundle;

//The deer's call for new fawns, a clock in the DwarfKing Summoning idiom. While fewer than MAX_FAWNS fawns are alive it counts deer
//turns; at FAWN_CALL_TURNS it warns one wall-edge cell (it glows for FAWN_WARN_TURNS turns), and a fawn steps out of it. A hero standing
//on the glowing cell blocks the call: the clock stays full and the next turn he warns another cell. The choice of cell is a pure pick by
//index (the behaviour supplies the random number). A reload drops a call in flight and calls again next turn, so a fawn never steps out
//of a cell nobody saw glow. Pure data plus a Bundle, so it is unit-tested.
public class FawnCall {

	private static final String CLOCK = "deer_fawn_clock";
	private static final String PENDING = "deer_fawn_pending";

	public enum Kind { NONE, WARN, SPAWN, BLOCKED }

	//What one deer turn of the call did: a cell is warned, a fawn steps out of it, or the call was blocked by a body on it.
	static class Outcome {
		final Kind kind;
		final int cell;

		Outcome( Kind kind, int cell ) {
			this.kind = kind;
			this.cell = cell;
		}
	}

	private static final Outcome NOTHING = new Outcome( Kind.NONE, -1 );

	private int clock;
	private int pendingCell = -1;
	private int pendingLeft;
	//The cell that was blocked last turn: not chosen on the next try
	private int blockedCell = -1;

	int clock() {
		return clock;
	}

	boolean pending() {
		return pendingCell >= 0;
	}

	int pendingCell() {
		return pendingCell;
	}

	//Debug: the clock is full, so he calls at his next turn.
	void full() {
		clock = DeerRules.FAWN_CALL_TURNS;
	}

	//Every cell a fawn may step out of: open floor of his room next to a wall, far enough from him, off the door lane, with no character,
	//mirror or heap on it (occupied). In cell order.
	static int[] candidates( GazeArena arena, boolean[] occupied ) {
		int w = arena.width;
		int[] found = new int[w * arena.height];
		int n = 0;
		for (int c = 0; c < found.length; c++) {
			if (!arena.inRoom[c] || arena.solid[c] || arena.doorLane[c] || occupied[c]) continue;
			if (arena.deerDistance( c ) < DeerRules.FAWN_CALL_MIN_DEER_DIST) continue;
			boolean wall = c % w > 0 && arena.solid[c - 1] || c % w < w - 1 && arena.solid[c + 1]
					|| c / w > 0 && arena.solid[c - w] || c / w < arena.height - 1 && arena.solid[c + w];
			if (wall) found[n++] = c;
		}
		return java.util.Arrays.copyOf( found, n );
	}

	//One deer turn. fawnsAlive: fawns on the level now. pendingOccupied: a body stands on the warned cell. candidates: the cells a call
	//may use now; pick: any non-negative number that chooses among them.
	Outcome turn( int fawnsAlive, boolean pendingOccupied, int[] candidates, int pick ) {
		return turn( fawnsAlive, pendingOccupied, candidates, pick, DeerRules.FAWN_CALL_TURNS );
	}

	//The same with the call clock's length given (phase two calls sooner).
	Outcome turn( int fawnsAlive, boolean pendingOccupied, int[] candidates, int pick, int callTurns ) {
		if (pending()) return pendingTurn( pendingOccupied );
		if (fawnsAlive >= DeerRules.MAX_FAWNS) return NOTHING;
		clock = Math.min( callTurns, clock + 1 );
		if (clock < callTurns) return NOTHING;
		int[] usable = without( candidates, blockedCell );
		blockedCell = -1;
		if (usable.length == 0) return NOTHING;
		pendingCell = usable[pick % usable.length];
		pendingLeft = DeerRules.FAWN_WARN_TURNS;
		return new Outcome( Kind.WARN, pendingCell );
	}

	private Outcome pendingTurn( boolean occupied ) {
		if (--pendingLeft > 0) return NOTHING;
		int cell = pendingCell;
		pendingCell = -1;
		if (occupied) {
			blockedCell = cell;
			return new Outcome( Kind.BLOCKED, cell );
		}
		clock = 0;
		return new Outcome( Kind.SPAWN, cell );
	}

	private static int[] without( int[] cells, int cell ) {
		int[] kept = new int[cells.length];
		int n = 0;
		for (int c : cells) if (c != cell) kept[n++] = c;
		return java.util.Arrays.copyOf( kept, n );
	}

	void storeInBundle( Bundle bundle ) {
		bundle.put( CLOCK, clock );
		bundle.put( PENDING, pending() );
	}

	//A call in flight is dropped and the clock is full, so he calls again next turn; missing keys give a fresh clock.
	void restoreFromBundle( Bundle bundle ) {
		pendingCell = -1;
		pendingLeft = 0;
		blockedCell = -1;
		clock = bundle.contains( CLOCK ) ? Math.max( 0, Math.min( DeerRules.FAWN_CALL_TURNS, bundle.getInt( CLOCK ) ) ) : 0;
		if (bundle.contains( PENDING ) && bundle.getBoolean( PENDING )) full();
	}
}
