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

import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.watabou.utils.Bundle;

//What makes one sacred beast fight differently from another. SacredBeast asks its behaviour at each
//turn and hit; PlainMelee changes nothing. Slice 3 plugs in one behaviour per beast.
public interface BeastBehaviour {

	//Runs at the start of the beast's turn. True when the behaviour spent the turn itself.
	boolean act( SacredBeast beast );

	//Called after the beast's hit lands; returns the damage to deal.
	int attackProc( SacredBeast beast, Char enemy, int damage );

	//Called when the beast is hit; returns the damage to take.
	int defenseProc( SacredBeast beast, Char enemy, int damage );

	//Runs on every blow the beast is about to take, whatever its source; returns the damage it takes.
	default int adjustDamage( SacredBeast beast, int damage, Object source ) {
		return damage;
	}

	//Runs after the beast has taken a blow; hpBefore is its health before it.
	default void afterDamage( SacredBeast beast, int hpBefore, Object source ) {
	}

	//Runs first on each of the beast's hunting turns, before the ordinary walk-or-attack. True when the behaviour
	//spent the turn itself. enemy is null when the beast has none; enemyInFOV says whether it sees it.
	default boolean hunt( SacredBeast beast, Char enemy, boolean enemyInFOV ) {
		return false;
	}

	//True while the beast is enraged: its boss bar bleeds. Plain beasts never rage.
	default boolean enraged( SacredBeast beast ) {
		return false;
	}

	//The cells the beast may walk when it steps toward or away from something; null for the ordinary rules.
	default boolean[] walkMask( SacredBeast beast ) {
		return null;
	}

	//The beast's walking speed, given the ordinary one.
	default float speed( SacredBeast beast, float base ) {
		return base;
	}

	//False while the beast cannot strike (for instance while it holds someone).
	default boolean canAttack( SacredBeast beast ) {
		return true;
	}

	//Runs just before the beast starts a blow.
	default void beforeAttack( SacredBeast beast ) {
	}

	//True when the beast's attack is only a latch (the Drowned Mother): no hit text, sound or blood.
	default boolean latchesOnly( SacredBeast beast ) {
		return false;
	}

	//True while nothing can touch the beast.
	default boolean untouchable( SacredBeast beast ) {
		return false;
	}

	//True while the beast cannot be allowed to die (the Drowned Mother before the last brazier is lit): it is left at 1 HP.
	default boolean cannotDie( SacredBeast beast ) {
		return false;
	}

	//What the behaviour must remember across a save; nothing by default.
	default void storeInBundle( Bundle bundle ) {
	}

	default void restoreFromBundle( Bundle bundle ) {
	}

	//Called when the beast's sprite is rebuilt (a level reload), so a held pose can be shown again.
	default void updateSprite( SacredBeast beast ) {
	}
}
