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

//The nave's miasma: three vents on the hidden causeway breathe curse gas in a seven-tick rhythm. A tick is one turn of the
//blob that holds the gas. Per vent (its phase is the tick shifted by two per stretch):
//  0 puff (gas 2, it hurts)   1 linger (gas 1, it hurts)   2-5 clear   6 warn (bubbles; the next tick puffs)
//What is shown always predicts the next tick: gas on screen hurts next tick, bubbles mean a puff next tick. Pure data.
final class MiasmaRules {

	private MiasmaRules() {}

	static final int PERIOD = 7;
	static final int VENTS = 3;
	//what the gas takes from whoever stands in it, per tick
	static final int DAMAGE = 2;
	//the gas a puff makes on each cell of the cloud (it thins by one each tick)
	static final int GAS = 2;
	//each stretch's rhythm runs this many ticks ahead of the one before, so the three never breathe together
	static final int STRETCH_SHIFT = 2;
	//the first tick of the clear window, and the last
	static final int FIRST_CLEAR_PHASE = 2;
	//the Purity of the lair waits across the nave (false: the priest hands it over and the far shore holds none)
	static final boolean PURITY_ON_FAR_SHORE = false;

	static int phase( int tick, int stretch ) {
		return Math.floorMod( tick + STRETCH_SHIFT * stretch, PERIOD );
	}

	static boolean puffs( int phase ) {
		return phase == 0;
	}

	static boolean damages( int phase ) {
		return phase == 0 || phase == 1;
	}

	static boolean warns( int phase ) {
		return phase == PERIOD - 1;
	}

	//The gas on a cloud cell while the tick does its damage: a puff makes fresh gas, otherwise what the last tick left.
	static int gasDuring( int before, boolean puff ) {
		return puff ? GAS : before;
	}

	//What is left once the tick has done its damage.
	static int gasAfter( int during ) {
		return Math.max( 0, during - 1 );
	}

	//One vent per stretch, on the middle cell of its path (index length / 2); fewer if there is no causeway.
	static int[] pickVents( Causeway causeway ) {
		if (causeway == null) return new int[0];
		int[] vents = new int[VENTS];
		int n = 0;
		for (int k = 0; k < VENTS; k++) {
			int[] cells = causeway.stretchCells( k );
			if (cells.length > 0) vents[n++] = cells[cells.length / 2];
		}
		return java.util.Arrays.copyOf( vents, n );
	}

	//The square around a vent, kept to the nave's water: never the stone islands, the shores, the priest or the door.
	static int[] cloud( int vent ) {
		int w = SanctuaryLayout.lairWidth( 1 );
		int[] found = new int[9];
		int n = 0;
		for (int dy = -1; dy <= 1; dy++) {
			for (int dx = -1; dx <= 1; dx++) {
				int x = vent % w + dx, y = vent / w + dy;
				if (x < 0 || x >= w || y < 0) continue;
				int cell = y * w + x;
				if (SanctuaryLayout.isNaveWater( 1, cell )) found[n++] = cell;
			}
		}
		return java.util.Arrays.copyOf( found, n );
	}

	static boolean inCloud( int vent, int cell ) {
		for (int c : cloud( vent )) if (c == cell) return true;
		return false;
	}

	//The curse breathes only while she lives and the water is cursed.
	static boolean armed( boolean motherAlive, boolean purified ) {
		return motherAlive && !purified;
	}

	//Whether a hero who waits two cells before a stretch's vent and takes four steps (one per tick, the first before the tick whose
	//phase is firstMovePhase) is never in the cloud while it hurts.
	static boolean crossingFits( int[] path, int firstMovePhase ) {
		int m = path.length / 2;
		if (path.length < 5) return false;
		int vent = path[m];
		if (inCloud( vent, path[m - 2] ) || inCloud( vent, path[m + 2] )) return false;
		for (int step = 1; step <= 4; step++) {
			int phase = Math.floorMod( firstMovePhase + step - 1, PERIOD );
			if (damages( phase ) && inCloud( vent, path[m - 2 + step] )) return false;
		}
		return true;
	}
}
