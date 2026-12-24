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

import com.watabou.utils.Bundlable;
import com.watabou.utils.Bundle;

//How far the corruption has climbed: one saved step on the fixed track. Which floors that covers is
//worked out from the deepest floor (CorruptionRules), so nothing else is stored.
public class CorruptionState implements Bundlable {

	public static final String KEY = "lab_corruption";

	private static final String STEP = "step";

	private int step = 0;

	public int step() {
		return step;
	}

	public void set( int value ) {
		step = Math.max( 0, Math.min( CorruptionRules.STEPS, value ) );
	}

	public void onDeath() {
		step = CorruptionRules.afterDeath( step );
	}

	public void onCorruptedBossKill() {
		step = CorruptionRules.afterCorruptedBossKill( step );
	}

	public static CorruptionState load( Bundle parent ) {
		CorruptionState state = new CorruptionState();
		if (parent.contains( KEY )) {
			state.restoreFromBundle( parent.getBundle( KEY ) );
		}
		return state;
	}

	@Override
	public void storeInBundle( Bundle bundle ) {
		bundle.put( STEP, step );
	}

	@Override
	public void restoreFromBundle( Bundle bundle ) {
		set( bundle.contains( STEP ) ? bundle.getInt( STEP ) : 0 );
	}
}
