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

//The Sacred Deer's numbers (the lighthouse fight, plan docs/labyrinth/deer-fight-plan.md revision 4). Pure constants, so they are
//unit-tested and tuned in one place. Every value marked DEFAULT is a guess for Ray to confirm in play.
public class DeerRules {

	//The deer's lair (BeastKind.SACRED_DEER.lair())
	public static final int LAIR = 4;

	//DEFAULT: the hero is level 1 with about 20 HP and a Worn Shortsword
	public static final int HP = 42;
	//DEFAULT: the antler thrust, his melee when the hero stands beside him
	public static final int THRUST_MIN = 1;
	public static final int THRUST_MAX = 4;
	//He thrusts a hero beside him every this many turns (thrust, wait, thrust)
	public static final int THRUST_EVERY = 2;
	//The thrust pushes the hero this many tiles away from him
	public static final int THRUST_PUSH = 1;

	//DEFAULT: what his light does to every character on a lit cell of the octant that lands
	public static final int GAZE_DAMAGE = 4;
	//DEFAULT: the lightning between two charged crystals
	public static final int ARC_DAMAGE = 3;
	//An octant is warned this many deer turns before it lands, the first warning included
	public static final int GAZE_LEAD = 1;
	//The arc lands this many turns after its warning ("next turn")
	public static final int ARC_DELAY = 1;
	//Slow heroes get a longer warning, never more than this: see CageRules.warningFits
	public static final int MAX_WARN_TURNS = CageRules.MAX_WARN_TURNS;
	//DEFAULT: deer turns a crystal stays lit after his light reaches it (must stay above one circle of 8 turns)
	public static final int CRYSTAL_CHARGE_TURNS = 10;
	//Crystals this far apart (Chebyshev) or nearer can arc: the four sides of the box round him, never the diagonals
	public static final int ARC_MAX_RANGE = 6;
	//His own cell stops an arc line, or the diagonals would link through him
	public static final boolean DEER_BLOCKS_LINKS = true;
	//The arcs spare the deer
	public static final boolean DEER_IMMUNE_TO_ARCS = true;
	//DEFAULT: what his own light does to him when a mirror turns it back (seven reflections kill from full health)
	public static final int REFLECT_DAMAGE = 6;
	//Unwired since revision 6 (kept so old saves load): what one discharge did to him; five kill him from full health
	public static final int DISCHARGE_DAMAGE = 8;
	//Deer turns both crystals of a discharge stay spent (must stay above one circle of 8 turns)
	public static final int SPENT_TURNS = 10;
	//The first this many landings after he wakes are drawn but deal no damage and light nothing
	public static final int GAZE_GRACE_TURNS = 8;

	//DEFAULT: the crystal fawns (revision 7). Weak melee, Ram Beetle tier accuracy and evasion; the numbers are one place to tune
	public static final int FAWN_HP = 6;
	public static final int FAWN_DAMAGE_MIN = 1;
	public static final int FAWN_DAMAGE_MAX = 2;
	//Revision 7.2: they dodge much less (defense 2, was 6) and miss more (attack 8, was 12)
	public static final int FAWN_ATTACK = 8;
	public static final int FAWN_DEFENSE = 2;
	//The fight starts with this many fawns; he never has more than MAX_FAWNS alive (or called)
	public static final int FAWN_START = 2;
	public static final int MAX_FAWNS = 2;
	//Deer turns the call clock counts (only while fewer than MAX_FAWNS are alive) before he calls a new fawn
	public static final int FAWN_CALL_TURNS = 10;
	//The called cell glows this many deer turns before the fawn steps out
	public static final int FAWN_WARN_TURNS = 2;
	//A call cell is at least this far (Chebyshev) from him
	public static final int FAWN_CALL_MIN_DEER_DIST = 3;
	//Mirrors alive at once; a fawn that dies past the cap leaves nothing
	public static final int MAX_MIRRORS = 2;
	//A mirror is born at least this far (Chebyshev) from him
	public static final int MIRROR_MIN_DEER_DIST = 2;
	//The glow of the cell he calls a fawn from
	public static final int FAWN_CALL_COLOR = 0xBFE8FF;

	//Phase two, the antler grove (plan section 22.5). He shifts at half health, as Goo enrages (Goo.act: HP*2 <= HT)
	public static final int PHASE_TWO_HP = HP / 2;
	//DEFAULT: what the grove heals him each turn while living grass touches him, and the health above which it heals nothing (Ray:
	//never back into phase one)
	public static final int GROVE_HEAL = 1;
	public static final int GROVE_HEAL_CAP = PHASE_TWO_HP;
	//Phase two tuning (Ray could not finish): he heals one point every this many turns, and calls crystals this often (DwarfKing-style
	//escalation; MAX_FAWNS stays)
	public static final int GROVE_HEAL_EVERY = 2;
	public static final int FAWN_CALL_TURNS_P2 = 4;

	//DEFAULT: deer turns between rings of grass, the rings grown (0 is his own cell), and the wait after fire before it grows back
	public static final int GROVE_GROW_TURNS = 3;
	public static final int GROVE_RADIUS = 3;
	public static final int GROVE_REGROW_DELAY = 10;
	//DEFAULT: turns after the throw (no flame anywhere in the lair) before the altar lights a new flame (Ray: from the throw)
	public static final int ALTAR_RELIGHT_TURNS = 10;
	//Sacred flames in the lair at once (the bag, the floor and the altar together)
	public static final int MAX_FLAMES = 1;
	//Turns after his first heal before the altar first lights
	public static final int ALTAR_FIRST_DELAY = 2;

	//The warning on the floor (pale light) and the arc's warning (pale yellow)
	public static final int GAZE_COLOR = 0xFFF6D0;
	public static final int ARC_COLOR = 0xFFF080;
	//How dark the shadow behind a dark crystal is drawn
	public static final float SHADOW_ALPHA = 0.35f;

	//As MotherRules.ARENA_VIEW: from the door (row 14) to the far wall (row 1) is farther than the default view, and a
	//warning only draws on cells the hero sees.
	public static final int ARENA_VIEW = 13;

	//What the deer does with a turn he has not spent on his light. There is no walking turn: he holds his stand for the whole fight.
	public enum Turn { THRUST, STAND }

	//As above, but never a thrust while he is scorched (his grove burns or is not regrown yet).
	public static Turn choose( boolean heroVisible, boolean heroAdjacent, int turnsSinceThrust, boolean scorched ) {
		return scorched ? Turn.STAND : choose( heroVisible, heroAdjacent, turnsSinceThrust );
	}

	//A hero he sees beside him is thrust when enough turns have passed since the last thrust; otherwise he stands. Never a step.
	public static Turn choose( boolean heroVisible, boolean heroAdjacent, int turnsSinceThrust ) {
		return heroVisible && heroAdjacent && turnsSinceThrust >= THRUST_EVERY ? Turn.THRUST : Turn.STAND;
	}

	//The turns-since-thrust counter after a turn: a thrust turn counts as one turn gone, every other turn adds one (capped).
	public static int nextWait( boolean thrust, int wait ) {
		return thrust ? 1 : Math.min( THRUST_EVERY, wait + 1 );
	}

	//How many turns a warning shows: as long as the hero's last action takes, at least one, at most MAX_WARN_TURNS.
	public static int warn( float heroCooldown ) {
		return Math.min( MAX_WARN_TURNS, MotherRules.warnTurns( heroCooldown ) );
	}

	//Teaching order (revision 7.1): his light comes first. While the grace circle runs the fawns sleep and the call clock stands still.
	public static boolean fawnsHeld( int graceLeft, boolean deerAwake ) {
		return deerAwake && graceLeft > 0;
	}

	//Deer turns the call clock counts: fewer once he has shifted.
	public static int callTurns( boolean shifted ) {
		return shifted ? FAWN_CALL_TURNS_P2 : FAWN_CALL_TURNS;
	}

	public static boolean callTicks( int graceLeft ) {
		return graceLeft <= 0;
	}

	//The fawns wake on the landing that uses up the last grace turn.
	public static boolean fawnsWake( boolean graceLanding, int graceLeftAfter ) {
		return graceLanding && graceLeftAfter <= 0;
	}

	//A walk mask that allows no cell, so the ordinary hunting and wandering code can find no step for him.
	public static boolean[] frozenMask( int length ) {
		return new boolean[length];
	}
}
