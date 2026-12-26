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

//Rules for the Warrior debug entries (set level, Tengu's mask, magic caster and bolt). Pure logic, no engine calls.
final class DebugWarriorRules {

	//Tiles between the hero and a spawned caster: far enough that it casts instead of hitting with its staff.
	static final int SPAWN_STEPS = 3;

	private static final int[] LEVEL_TARGETS = { 10, 13, 20 };
	private static final int BOLT_PERCENT = 60;

	private DebugWarriorRules() {}

	//Levels to gain to reach the target: never negative, never past the max level.
	static int levelsToGain( int current, int target, int max ) {
		return Math.max( 0, Math.min( target, max ) - current );
	}

	//A fresh copy: the two Warrior milestones, then a late level.
	static int[] levelTargets() {
		return LEVEL_TARGETS.clone();
	}

	//Message key suffix explaining why the mask is refused, or null when it may be given.
	static String maskRefusal( boolean warrior, boolean holdsMask ) {
		if (!warrior) return "mask_classless";
		return holdsMask ? "mask_held" : null;
	}

	//A magic bolt big enough to fire the level 13 cap, small enough never to kill from full HP.
	static int boltDamage( int maxHp ) {
		return Math.max( 1, maxHp * BOLT_PERCENT / 100 );
	}
}
