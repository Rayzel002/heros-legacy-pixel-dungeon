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

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;

//Debug-only helpers for the Sacred Deer fight (hero page of the debug menu). The deer is only ever touched on the actor thread:
//these set requests that his own turn takes (DeerBehaviour).
class DebugDeer {

	//Stops his light (no warning, no landing) or lets it go on; not saved.
	static void toggleFreeze() {
		GLog.i( Messages.get( DebugDeer.class, DeerBehaviour.toggleFreeze() ? "freeze_on" : "freeze_off" ) );
	}

	//The light skips to the next octant at his next turn.
	static void skipOctant() {
		DeerBehaviour.requestSkip();
		GLog.i( Messages.get( DebugDeer.class, "skipped" ) );
	}

	//There are no crystals in phase one (the entry stays so the menu keeps its shape).
	static void chargeAll() {
		GLog.i( Messages.get( DebugDeer.class, "no_crystals" ) );
	}

	//A fawn steps out of a wall cell at his next turn, with no warning.
	static void spawnFawn() {
		DeerBehaviour.requestFawn();
		GLog.i( Messages.get( DebugDeer.class, "fawn_spawned" ) );
	}

	//A mirror stands beside the hero at his next turn (the behaviour says if there is no room).
	static void mirrorHere() {
		DeerBehaviour.requestMirror();
	}

	//He calls a fawn at his next turn: the call clock is full.
	static void callNow() {
		DeerBehaviour.requestCallNow();
		GLog.i( Messages.get( DebugDeer.class, "call_now" ) );
	}

	//He shifts to phase two at his next turn (his health drops to half if it is higher).
	static void phaseTwo() {
		DeerBehaviour.requestPhaseTwo();
		GLog.i( Messages.get( DebugDeer.class, "phase_two" ) );
	}

	//Fire starts on his cell at his next turn.
	static void burnGrove() {
		DeerBehaviour.requestBurnGrove();
		GLog.i( Messages.get( DebugDeer.class, "burned" ) );
	}

	//The altar lights at his next turn when no flame exists.
	static void refillAltar() {
		DeerBehaviour.requestRefillAltar();
		GLog.i( Messages.get( DebugDeer.class, "refilled" ) );
	}

	//A sacred Liquid Flame (unidentified: the first throw names it), into the bag (or onto the floor when the bag is full).
	static void giveFlame() {
		Item flame = StartItems.make( "PotionOfLiquidFlame" );
		if (!flame.collect()) Dungeon.level.drop( flame, Dungeon.hero.pos );
		GLog.p( Messages.get( DebugDeer.class, "flame_given" ) );
	}
}
