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

import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;

//Which essence active is running right now. Opened when an active is paid for, closed in
//EssenceActives.finish. Not saved: a floor change closes it.
final class ActiveContext {

	private static boolean open;
	private static EssenceSlot slot;
	private static EssenceActive active;
	private static int cost;
	//The momentum the active started with (read before the verb spends it) and whether a hit has landed yet.
	private static int momentum;
	private static boolean landed;

	//The hold the hero last started, so the throw that ends it can reopen the context.
	private static EssenceSlot holdSlot;
	private static EssenceActive holdActive;
	private static int holdCost;

	private ActiveContext() {}

	//A verb that pays for itself opens the context after paying.
	private static EssenceSlot armed;

	private static int armedMomentum;

	//The slot of the power the hero just chose, and the momentum it starts with.
	static void arm( EssenceSlot from, int startMomentum ) {
		armed = from;
		armedMomentum = startMomentum;
	}

	//Opens the context for the armed slot; called by a verb right after trySpend succeeded.
	static void openArmed( EssenceActive power ) {
		open( armed, power );
	}

	static void open( EssenceSlot from, EssenceActive power ) {
		open = true;
		slot = from;
		active = power;
		cost = power.cost;
		momentum = armedMomentum;
		landed = false;
		if (power.target != EssenceActive.Target.SELF && HoldRules.holdCapable( power )) {
			holdSlot = from;
			holdActive = power;
			holdCost = power.cost;
		}
	}

	static void close() {
		open = false;
		slot = null;
		active = null;
		cost = 0;
		momentum = 0;
		landed = false;
	}

	//Closes the context when the active did not start (it was refused) and the hero can still act.
	static void closeIfIdle( Hero hero ) {
		if (hero == null || hero.ready) close();
	}

	//A new floor or a new game starts clean.
	static void reset() {
		close();
		holdSlot = null;
		holdActive = null;
	}

	//Reopens the context of the active that started the hold, for the damage of the throw that ends it.
	//True when it was reopened (the caller closes it again).
	static boolean reopenForThrow( EssenceActive origin ) {
		if (origin == null || origin != holdActive || holdSlot == null) return false;
		open = true;
		slot = holdSlot;
		active = holdActive;
		cost = holdCost;
		//a throw that ends a hold carries no momentum
		momentum = 0;
		landed = false;
		return true;
	}

	static boolean isOpen() {
		return open;
	}

	static int cost() {
		return cost;
	}

	static int momentum() {
		return momentum;
	}

	//True once per active: only the first landed hit carries the Warrior's bonus.
	static boolean takeFirstHit() {
		if (landed) return false;
		landed = true;
		return true;
	}
}
