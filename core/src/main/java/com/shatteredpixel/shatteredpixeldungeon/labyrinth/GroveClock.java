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

//The deer's phase two clocks, in the GazeClock and FawnCall style: the shift at half health (Goo's half-HP enrage), the rings of grass
//that grow from the antler, the altar's relight and the one-time notice that the sacred flame is Liquid Flame. Pure data plus a Bundle,
//so it is unit-tested. It never reads the level: DeerGrove tells it what the level shows and does what it answers.
public class GroveClock {

	private static final String SHIFTED = "deer_grove_shifted";
	private static final String WAIT = "deer_grove_wait";
	private static final String ALTAR_CLOCK = "deer_altar_clock";
	private static final String HEALED = "deer_grove_healed";
	private static final String ALTAR_LIT = "deer_altar_lit";
	private static final String KNOWN = "deer_grove_known";

	private boolean shifted;
	private int wait;
	private int altarClock;
	//He has been healed by the grove at least once
	private boolean healed;
	//The altar has lit at least once
	private boolean altarLit;
	//The notice that the flame is Liquid Flame has been told
	private boolean known;
	//The potion was seen unknown after the shift (not saved: a notice told on a flip needs a turn that saw it unknown)
	private boolean sawUnknown;
	//Turns that would heal since the last heal (not saved)
	private int healTicks;

	boolean shifted() {
		return shifted;
	}

	//He shifts once, at half his health or less (Goo: HP*2 <= HT), alive.
	boolean shouldShift( int hp, int ht ) {
		return !shifted && hp > 0 && hp * 2 <= ht;
	}

	//The shift: the antler takes root at once (ring 0) and the next ring waits GROVE_GROW_TURNS.
	int shift() {
		shifted = true;
		wait = DeerRules.GROVE_GROW_TURNS;
		return 0;
	}

	//One grove turn after the shift. fireInGrove: Fire burns anywhere in the grove; grown: the largest fully living ring (-1 for none).
	//Returns the ring to grow now, or -1. Fire halts growth and sets the wait to GROVE_REGROW_DELAY; growth then waits it out and
	//grows back from ring 0.
	int growTurn( boolean fireInGrove, int grown ) {
		if (!shifted) return -1;
		if (fireInGrove) {
			wait = DeerRules.GROVE_REGROW_DELAY;
			return -1;
		}
		if (grown >= DeerRules.GROVE_RADIUS) return -1;
		if (--wait > 0) return -1;
		wait = DeerRules.GROVE_GROW_TURNS;
		return grown + 1;
	}

	//The heal of one turn: amount (from GrassRules.heal) is given out on every GROVE_HEAL_EVERY-th turn that would heal, else 0.
	int healTurn( int amount ) {
		if (amount <= 0) return 0;
		if (++healTicks < DeerRules.GROVE_HEAL_EVERY) return 0;
		healTicks = 0;
		return amount;
	}

	//Scorched window: fire burns anywhere in the grove, or his own cell is not living grass yet (grown < 0). He cannot thrust or push.
	boolean scorched( boolean fireInGrove, int grown ) {
		return shifted && ( fireInGrove || grown < 0 );
	}

	//The grove healed him this turn: the altar may light, ALTAR_FIRST_DELAY turns later.
	void noteHeal() {
		healed = true;
	}

	//Debug: the altar lights at the next turn that no flame exists.
	void refill() {
		healed = true;
		altarClock = DeerRules.ALTAR_RELIGHT_TURNS;
	}

	//One deer turn of the altar. flamesInLair: sacred flames anywhere in the lair (the bag, the floor, the altar). The clock counts only
	//while there are none (Ray: from the throw) and starts again from nothing whenever one exists. True when the altar lights now.
	boolean altarTurn( int flamesInLair ) {
		if (!shifted) return false;
		if (flamesInLair > 0) {
			altarClock = 0;
			return false;
		}
		if (!healed) return false;
		int needed = altarLit ? DeerRules.ALTAR_RELIGHT_TURNS : DeerRules.ALTAR_FIRST_DELAY;
		altarClock = Math.min( needed, altarClock + 1 );
		if (altarClock < needed) return false;
		altarLit = true;
		altarClock = 0;
		return true;
	}

	//True while the altar is counting down to a relight (embers show on it).
	boolean relighting() {
		return altarClock > 0;
	}

	//True once, when the potion goes from unknown to known after the shift (the first throw named it).
	boolean noticeKnown( boolean knownNow ) {
		if (!shifted || known) return false;
		if (!knownNow) {
			sawUnknown = true;
			return false;
		}
		known = true;
		return sawUnknown;
	}

	void storeInBundle( Bundle bundle ) {
		bundle.put( SHIFTED, shifted );
		bundle.put( WAIT, wait );
		bundle.put( ALTAR_CLOCK, altarClock );
		bundle.put( HEALED, healed );
		bundle.put( ALTAR_LIT, altarLit );
		bundle.put( KNOWN, known );
	}

	//Missing keys give phase one (the deer shifts on his first turn when he is at half health already); ints are clamped.
	void restoreFromBundle( Bundle bundle ) {
		shifted = bundle.contains( SHIFTED ) && bundle.getBoolean( SHIFTED );
		wait = bundle.contains( WAIT ) ? clamp( bundle.getInt( WAIT ), DeerRules.GROVE_REGROW_DELAY ) : 0;
		altarClock = bundle.contains( ALTAR_CLOCK ) ? clamp( bundle.getInt( ALTAR_CLOCK ), DeerRules.ALTAR_RELIGHT_TURNS ) : 0;
		healed = bundle.contains( HEALED ) && bundle.getBoolean( HEALED );
		altarLit = bundle.contains( ALTAR_LIT ) && bundle.getBoolean( ALTAR_LIT );
		known = bundle.contains( KNOWN ) && bundle.getBoolean( KNOWN );
		sawUnknown = false;
	}

	private static int clamp( int value, int max ) {
		return Math.max( 0, Math.min( max, value ) );
	}
}
