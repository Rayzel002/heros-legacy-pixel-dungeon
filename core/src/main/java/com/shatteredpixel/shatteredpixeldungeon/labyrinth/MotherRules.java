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

//Pure numbers and rules for the Drowned Mother herself (first guesses, tuned after play). The water's own rules are
//in PoolRules and CurseWater; the braziers and the prayer are in PurifyRules; the seals and her beam in CageRules.
public class MotherRules {

	public static final int HP = 70;
	//What her latch drains each turn on the stone, and in the water (a dragged hero is deeper in her ground), and the turns
	//before she can latch again once let go: long enough for a hero to wade one step out and limp two crippled turns.
	public static final int DRAIN = 1;
	public static final int DRAIN_WATER = 2;
	public static final int LATCH_COOLDOWN = 4;

	//Phase one ends when she is struck down to this much health: she wakes.
	public static int phaseTwoHp( int ht ) {
		return ht / 2;
	}

	//Phase one takes this many blows to wake her: each costs her the same chunk of health, whatever the weapon.
	public static final int PHASE_ONE_BLOWS = 3;

	//One blow's worth of health in phase one: the way down to the half that wakes her, in three equal parts (rounded up, so
	//the last blow is the smallest: 70 -> 58 -> 46 -> 35).
	public static int phaseOneChunk( int ht ) {
		return (int) Math.ceil( ( ht - phaseTwoHp( ht ) ) / (double) PHASE_ONE_BLOWS );
	}

	//What a blow of dmg costs her while she is caged (a seal's lash): one chunk (the last one stops at the half that wakes her), nothing for a
	//blow that drew no blood, and never more than she has above that half.
	public static int phaseOneDamage( int dmg, int hp, int ht ) {
		if (dmg <= 0) return 0;
		return Math.max( 0, Math.min( phaseOneChunk( ht ), hp - phaseTwoHp( ht ) ) );
	}

	//Until the last brazier is lit she cannot die: a blow that would kill her leaves her at 1 HP.
	public static int floorDamage( int dmg, int hp, boolean allLit ) {
		int dealt = Math.max( 0, dmg );
		return allLit ? dealt : Math.min( dealt, Math.max( 0, hp - 1 ) );
	}

	//Phase two, before the last brazier is lit: she cannot die, whatever multiplies a blow after the damage was clamped (Doom,
	//Death Mark). SacredBeast.die checks this.
	public static boolean deathBlocked( boolean phaseTwo, boolean allLit ) {
		return phaseTwo && !allLit;
	}

	//The hero's view distance in her room, as in Tengu's arena: far enough that every cell of the room is redrawn.
	public static final int ARENA_VIEW = 12;

	//No fog in her room: a sighted, living hero standing in the arena sees all of it.
	public static boolean revealsArena( boolean heroInArena, boolean blinded, boolean heroAlive ) {
		return heroInArena && !blinded && heroAlive;
	}

	//How many turns the warning shows: as long as the hero's last action takes, at least one, so one step is always possible.
	public static int warnTurns( float heroCooldown ) {
		return Math.max( 1, (int) Math.ceil( heroCooldown ) );
	}

	//A sacred Purity was drunk between two looks: one bottle fewer and the immunity it gives is new or has been prolonged.
	//A bottle dropped or thrown leaves the bag without giving the immunity.
	public static boolean drankPurity( int before, int now, boolean immuneBefore, float cooldownBefore, boolean immuneNow,
			float cooldownNow ) {
		return now < before && immuneNow && ( !immuneBefore || cooldownNow > cooldownBefore );
	}

	//Half her maximum health, but never enough to kill her: she keeps 1 HP.
	public static int purityDamage( int hp, int ht ) {
		return Math.max( 0, Math.min( ht / 2, hp - 1 ) );
	}

	// ---- phase two: the pond ----

	//Neighbour order for ties: N, E, S, W, NE, SE, SW, NW.
	private static final int[][] AROUND = { { 0, -1 }, { 1, 0 }, { 0, 1 }, { -1, 0 }, { 1, -1 }, { 1, 1 }, { -1, 1 }, { -1, -1 } };

	private static int chebyshev( int a, int b, int width ) {
		return Math.max( Math.abs( a % width - b % width ), Math.abs( a / width - b / width ) );
	}

	private static int squared( int a, int b, int width ) {
		int dx = a % width - b % width, dy = a / width - b / width;
		return dx * dx + dy * dy;
	}

	//The pond cell nearest the hero (Chebyshev, then straight distance, then the lowest cell), or -1 when there is no pond.
	public static int nearestPondCell( boolean[] pond, int width, int hero ) {
		int best = -1;
		for (int c = 0; c < pond.length; c++) {
			if (!pond[c]) continue;
			if (best < 0) {
				best = c;
				continue;
			}
			int cb = chebyshev( c, hero, width ), bb = chebyshev( best, hero, width );
			if (cb < bb || cb == bb && squared( c, hero, width ) < squared( best, hero, width )) best = c;
		}
		return best;
	}

	//Where she goes back to when something threw her out of the pond (a blast wave, an elastic blow): the free pond cell
	//nearest to where she lies (Chebyshev, then straight distance, then the lowest cell), or -1 when there is none.
	public static int nearestFreePondCell( boolean[] pond, int width, int from, boolean[] occupied ) {
		boolean[] free = new boolean[pond.length];
		for (int c = 0; c < free.length; c++) free[c] = pond[c] && !occupied[c];
		return nearestPondCell( free, width, from );
	}

	//Dry stone touching the pond: the only ground she can grip from.
	public static boolean edgeStone( boolean[] pond, int width, int cell ) {
		if (cell < 0 || cell >= pond.length || pond[cell]) return false;
		for (int[] d : AROUND) {
			int nx = cell % width + d[0], ny = cell / width + d[1];
			if (nx < 0 || nx >= width || ny < 0) continue;
			int n = ny * width + nx;
			if (n < pond.length && pond[n]) return true;
		}
		return false;
	}

	//Where she steps to drag a hero she holds on the stone beside her: a free pond cell next to her and not next to the hero
	//(so the hero is pulled into her old cell), the farthest from the hero. -1 when the hero is in the water, she is not beside
	//the hero, or no such cell is free (then she just holds).
	public static int dragStep( boolean[] pond, int width, int her, int hero, boolean[] occupied ) {
		if (her < 0 || hero < 0 || hero >= pond.length || her >= pond.length || pond[hero] || chebyshev( her, hero, width ) != 1) return -1;
		int best = -1;
		for (int[] d : AROUND) {
			int nx = her % width + d[0], ny = her / width + d[1];
			if (nx < 0 || nx >= width || ny < 0) continue;
			int n = ny * width + nx;
			if (n >= pond.length || !pond[n] || occupied[n] || chebyshev( n, hero, width ) < 2) continue;
			if (best < 0 || squared( n, hero, width ) > squared( best, hero, width )
					|| squared( n, hero, width ) == squared( best, hero, width ) && n < best) {
				best = n;
			}
		}
		return best;
	}

	//She may grip: the hero stands on edge stone, her latch is ready, the hero is not paralysed or already held, she is not busy
	//(stunned, eating, stranded) and no beam is charging.
	public static boolean canGrip( boolean heroOnEdgeStone, boolean latchReady, boolean heroParalysed, boolean heroHeld,
			boolean herBusy, boolean beamPending ) {
		return heroOnEdgeStone && latchReady && !heroParalysed && !heroHeld && !herBusy && !beamPending;
	}

	//What her hold drains each turn: more once the hero has been dragged into the water.
	public static int drainFor( boolean heroInWater ) {
		return heroInWater ? DRAIN_WATER : DRAIN;
	}

	//She lies hidden in the black pond unless she holds someone, is stunned, or is about to grip.
	//Once the last brazier is lit she never hides again.
	public static boolean hiddenInPhaseTwo( boolean holding, boolean stunned, boolean readyBesideEdgeHero, boolean allLit ) {
		return !allLit && !holding && !stunned && !readyBesideEdgeHero;
	}

	//Nothing but a seal's lash strikes her caged, and nothing strikes her while she hides; after the last brazier she is never shielded.
	public static boolean untouchable( boolean phaseTwo, boolean lashing, boolean submerged, boolean allLit ) {
		if (allLit) return false;
		return !phaseTwo && !lashing || submerged;
	}
}
