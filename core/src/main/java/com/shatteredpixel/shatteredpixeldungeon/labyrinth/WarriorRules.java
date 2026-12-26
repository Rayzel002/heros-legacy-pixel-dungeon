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

//The Warrior's class trait and subclass paths (power-plan-v3). Pure: callers pass plain values, the numbers are
//in WarriorBalance.
public final class WarriorRules {

	//The Warrior's subclass path. NONE until the mask is worn. The hidden path will be one more value here.
	public enum WarriorPath { NONE, RAM, BARBARIAN }

	//What one landed hit of an active comes to: the damage to deal, the part of it that came from momentum, whether
	//it was perfect, the Soul Power a perfect hit gives back, and whether it staggers the enemy.
	public static final class Strike {
		public final int damage;
		public final int bonus;
		public final boolean perfect;
		public final int refund;
		public final boolean stagger;

		Strike( int damage, int bonus, boolean perfect, int refund, boolean stagger ) {
			this.damage = damage;
			this.bonus = bonus;
			this.perfect = perfect;
			this.refund = refund;
			this.stagger = stagger;
		}
	}

	private WarriorRules() {}

	//The class trait: a Warrior who has really chosen the class always builds momentum. A hero who has not chosen
	//yet (classChosen false) carries a placeholder class underneath and gets nothing.
	public static boolean classMomentum( boolean classChosen, boolean warrior ) {
		return classChosen && warrior;
	}

	//Momentum is built by the class trait or by an equipped essence that reads it.
	public static boolean buildsMomentum( boolean classTrait, boolean essencesUseIt ) {
		return classTrait || essencesUseIt;
	}

	//The damage of an active's first landed hit, counting the momentum it started with (momentum never counts past
	//its cap). Beast's Hide adds a point per momentum from 3; on the Ram path a hit at full momentum is perfect:
	//x1.5 after the bonus, and the power's cost comes back. Later hits of the same active get nothing.
	public static Strike strike( int base, int momentum, int cost, WarriorPath path, int stage, boolean firstHit ) {
		int counted = Math.min( momentum, MomentumRules.MAX );
		int bonus = firstHit && counted >= WarriorBalance.HIDE_MIN_MOMENTUM ? counted * WarriorBalance.HIDE_DMG_PER_POINT : 0;
		boolean perfect = firstHit && inPerfectWindow( path, counted, stage );
		int damage = base + bonus;
		if (perfect) damage = Math.round( damage * WarriorBalance.PERFECT_MULT );
		return new Strike( damage, bonus, perfect, perfect ? Math.max( 0, cost ) : 0, perfect && stage >= 2 );
	}

	//True while a power started now would be perfect: the Ram path with enough momentum for the stage.
	public static boolean inPerfectWindow( WarriorPath path, int momentum, int stage ) {
		int counted = Math.min( momentum, MomentumRules.MAX );
		return path == WarriorPath.RAM && counted >= perfectWindowLow( stage ) && counted <= WarriorBalance.PERFECT_MOMENTUM;
	}

	//The least momentum that makes a power perfect: full momentum, one less from the first milestone.
	public static int perfectWindowLow( int stage ) {
		return stage >= 1 ? WarriorBalance.PERFECT_WINDOW_LOW_STAGE_ONE : WarriorBalance.PERFECT_MOMENTUM;
	}

	//How far a path has grown, from the hero's level: 0 before level 10, 1 from 10, 2 from 13. Nothing is saved.
	public static int stage( int heroLevel ) {
		if (heroLevel >= WarriorBalance.MILESTONE_TWO_LEVEL) return 2;
		return heroLevel >= WarriorBalance.MILESTONE_ONE_LEVEL ? 1 : 0;
	}

	//Barbarian Hide, first milestone: a magic hit also gives Giant's Step.
	public static boolean givesGiantStep( WarriorPath path, int stage, boolean magic ) {
		return path == WarriorPath.BARBARIAN && magic && stage >= 1;
	}

	//Barbarian Hide, second milestone: the most a raw magic hit may do so that, after the hero's own resist halves
	//it, no more than a quarter of max HP lands (at least 1). No limit before that milestone, off the Barbarian
	//path, or for an immune hero.
	public static int spellLimit( WarriorPath path, int maxHp, float resist, int stage ) {
		if (path != WarriorPath.BARBARIAN || stage < 2 || resist <= 0f) return Integer.MAX_VALUE;
		int cap = Math.max( 1, maxHp * WarriorBalance.SPELL_CAP_PERCENT / 100 );
		return Math.round( cap / resist );
	}

	//Beast's Hide: a magic hit on the hero loses 10%, rounded up, so any hit of 2 or more loses at least 1.
	public static int magicTaken( int damage, boolean magic ) {
		if (!magic || damage < 2) return damage;
		int cut = ( damage * WarriorBalance.HIDE_MAGIC_CUT_PERCENT + 99 ) / 100;
		return damage - cut;
	}

	//Barbarian Hide: only a magic hit hardens the skin, and only on that path.
	public static boolean hardens( WarriorPath path, boolean magic ) {
		return path == WarriorPath.BARBARIAN && magic;
	}

	//The turns a hardened hide has after a magic hit: set back to the full time, never shortened.
	public static int hardenTurns( int turnsLeft ) {
		return Math.max( turnsLeft, WarriorBalance.HARDEN_TURNS );
	}

	//The flat armour of a hardened hide: the same however many hits hardened it.
	public static int hardenArmor( boolean hardened ) {
		return hardened ? WarriorBalance.HARDEN_ARMOR : 0;
	}

	//Giant's Step: tiles a power with this range reaches further. A power that only touches (range 1 or less) has
	//no reach to add to.
	public static int extraReach( boolean hasStep, int range ) {
		return hasStep && range > 1 ? WarriorBalance.GIANT_STEP_TILES : 0;
	}

	//The step is spent by the next active used, whatever its range, so it is never kept for later.
	public static boolean stepRemains( boolean hasStep, boolean activeUsed ) {
		return hasStep && !activeUsed;
	}

	//The path a saved subclass name stands for; NONE for anything unknown.
	public static WarriorPath pathOf( String subClassName ) {
		if ("RAM_TIMING".equals( subClassName )) return WarriorPath.RAM;
		if ("BARBARIAN_HIDE".equals( subClassName )) return WarriorPath.BARBARIAN;
		return WarriorPath.NONE;
	}
}
