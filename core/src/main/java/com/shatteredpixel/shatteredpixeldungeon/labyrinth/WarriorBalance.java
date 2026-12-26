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

//Every number of the Warrior's abilities (power-plan-v3). Placeholders, tuned in play.
final class WarriorBalance {

	private WarriorBalance() {}

	//Beast's Hide: a power that starts with at least this much momentum hits harder.
	static final int HIDE_MIN_MOMENTUM = 3;
	//Extra damage per point of momentum, counted from the first point (3 momentum gives 3).
	static final int HIDE_DMG_PER_POINT = 1;
	//Beast's Hide: percent of a magic hit taken off, rounded up. A hit of 1 is left alone.
	static final int HIDE_MAGIC_CUT_PERCENT = 10;

	//Ram's Timing: a power that starts with exactly this much momentum is perfect (momentum's cap).
	static final int PERFECT_MOMENTUM = MomentumRules.MAX;
	//A perfect hit multiplies the damage, rounded half up.
	static final float PERFECT_MULT = 1.5f;

	//Barbarian Hide: a magic hit gives this much flat armour for this many turns. Hit again, the time is set back
	//and the armour does not add up.
	static final int HARDEN_ARMOR = 2;
	static final int HARDEN_TURNS = 3;

	//Giant's Step: the next ranged active reaches this many tiles further; it is gone after this many turns.
	static final int GIANT_STEP_TILES = 1;
	static final int GIANT_STEP_TURNS = 5;

	//Milestones: the hero level of the first and the second growth of a path.
	static final int MILESTONE_ONE_LEVEL = 10;
	static final int MILESTONE_TWO_LEVEL = 13;
	//Ram's Timing, first milestone: a power started with this much momentum or more is perfect.
	static final int PERFECT_WINDOW_LOW_STAGE_ONE = 4;
	//Ram's Timing, second milestone: a perfect hit also staggers the enemy for this many turns.
	static final int STAGGER_TURNS = 1;
	//Barbarian Hide, second milestone: one spell cannot take more than this percent of max HP.
	static final int SPELL_CAP_PERCENT = 25;
}
