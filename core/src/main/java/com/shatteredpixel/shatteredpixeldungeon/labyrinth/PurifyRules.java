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

//Pure rules for phase two of the Drowned Mother, "the purification": the three holy braziers on the old seal stands, the
//prayer that lights them, the stun that follows and where it puts her. Cells are indices into a row-major map; the lit
//braziers are a bit mask (bit i = brazier i, on stand i). No engine imports, so they are unit-tested. First guesses.
public class PurifyRules {

	//Braziers (one on each stand of the holy light), turns of prayer beside one, the radius of the patch it cleanses for good,
	//and the turns she lies stunned when one is lit.
	public static final int BRAZIER_COUNT = 3;
	public static final int PRAYER_TURNS = 2;
	public static final int CLEANSE_RADIUS = 2;
	public static final int STUN_TURNS = 3;
	//The last brazier leaves her stunned for good: she lies helpless at the pond's edge until she dies.
	public static final int FINAL_STUN_TURNS = 1000;

	public static int stunTurns( boolean lastBrazier ) {
		return lastBrazier ? FINAL_STUN_TURNS : STUN_TURNS;
	}

	private static int chebyshev( int a, int b, int width ) {
		return Math.max( Math.abs( a % width - b % width ), Math.abs( a / width - b / width ) );
	}

	private static int squared( int a, int b, int width ) {
		int dx = a % width - b % width, dy = a / width - b / width;
		return dx * dx + dy * dy;
	}

	private static boolean lit( int mask, int index ) {
		return index >= 0 && index < 31 && ( mask >> index & 1 ) == 1;
	}

	//The unlit brazier the hero stands beside (any of the eight cells round its stand), or -1.
	public static int prayerTarget( int hero, int[] stands, int litMask, int width ) {
		for (int i = 0; i < stands.length; i++) {
			if (!lit( litMask, i ) && chebyshev( hero, stands[i], width ) == 1) return i;
		}
		return -1;
	}

	//The nearest unlit brazier (Chebyshev, the lowest index on a tie), or -1 when all are lit: where the pointer motes lead.
	public static int nextBrazier( int hero, int[] stands, int litMask, int width ) {
		int best = -1;
		for (int i = 0; i < stands.length; i++) {
			if (lit( litMask, i )) continue;
			if (best < 0 || chebyshev( hero, stands[i], width ) < chebyshev( hero, stands[best], width )) best = i;
		}
		return best;
	}

	//One turn of prayer: the new progress. Stepping away from the brazier resets it; being held or paralysed, or her being
	//stunned, only pauses it; damage plays no part at all.
	public static int prayer( int progress, boolean besideUnlit, boolean heroHeld, boolean heroParalysed, boolean herStunned ) {
		if (!besideUnlit) return 0;
		if (heroHeld || heroParalysed || herStunned) return progress;
		return progress + 1;
	}

	//The brazier lights.
	public static boolean lights( int progress ) {
		return progress >= PRAYER_TURNS;
	}

	//All the braziers are lit.
	public static boolean allLit( int litMask ) {
		return litMask == ( 1 << BRAZIER_COUNT ) - 1;
	}

	//Where the light hauls her when a brazier is lit: the free pond cell beside the stand nearest the hero, else the free pond
	//cell nearest the hero (Chebyshev, then straight distance, then the lowest cell). -1 when the pond has none.
	public static int stunCell( boolean[] pond, int stand, int hero, boolean[] occupied, int width ) {
		int beside = nearest( pond, occupied, stand, hero, width, true );
		return beside >= 0 ? beside : nearest( pond, occupied, stand, hero, width, false );
	}

	private static int nearest( boolean[] pond, boolean[] occupied, int stand, int hero, int width, boolean besideStand ) {
		int best = -1;
		for (int c = 0; c < pond.length; c++) {
			if (!pond[c] || occupied[c] || besideStand && chebyshev( c, stand, width ) != 1) continue;
			if (best < 0 || chebyshev( c, hero, width ) < chebyshev( best, hero, width )
					|| chebyshev( c, hero, width ) == chebyshev( best, hero, width ) && squared( c, hero, width ) < squared( best, hero, width )) {
				best = c;
			}
		}
		return best;
	}

	//The braziers to put down now: the missing ones whose stand nobody stands on. The Ticker asks every turn, so a brazier that was
	//blocked by the hero appears the moment they step off.
	public static int[] braziersToPlace( boolean phaseTwo, boolean alive, boolean[] present, boolean[] standBlocked ) {
		int[] missing = missingBraziers( phaseTwo, alive, present );
		int[] free = new int[missing.length];
		int n = 0;
		for (int index : missing) {
			if (index >= standBlocked.length || !standBlocked[index]) free[n++] = index;
		}
		return java.util.Arrays.copyOf( free, n );
	}

	//The braziers that are not on the level: all of them once she is awake and alive (a save from before they existed), none
	//in phase one or after her death.
	public static int[] missingBraziers( boolean phaseTwo, boolean alive, boolean[] present ) {
		if (!phaseTwo || !alive) return new int[0];
		int[] missing = new int[BRAZIER_COUNT];
		int n = 0;
		for (int i = 0; i < BRAZIER_COUNT; i++) {
			if (i >= present.length || !present[i]) missing[n++] = i;
		}
		return java.util.Arrays.copyOf( missing, n );
	}
}
