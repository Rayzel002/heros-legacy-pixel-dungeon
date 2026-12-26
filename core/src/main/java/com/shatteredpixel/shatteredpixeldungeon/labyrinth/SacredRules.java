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

//Sacred items: gifts that only live inside one lair. They are plain Shattered items (the class is the mark), so a
//hero in a lair, who never has a core, holds no other copy. Leaving the lair makes them crumble. Pure data.
public class SacredRules {

	private static final String[] QUARRY = { "PotionOfHealing", "ScrollOfRage" };
	private static final String[] MOTHER = { "PotionOfPurity", "ScrollOfRemoveCurse" };
	private static final String[] DEER = { "PotionOfLiquidFlame" };
	private static final String[] NONE = {};

	//Shattered's Scroll of Rage makes Amok last this long (ScrollOfRage.java); in the quarry the sacred one lasts
	//longer, so the beetles have time to ram each other.
	public static final int SHATTERED_AMOK_TURNS = 5;
	public static final int SACRED_AMOK_TURNS = 15;

	//How much longer Amok lasts on a monster in this lair (a buff lasts duration times the target's resistance).
	public static float amokFactor( int lair ) {
		return lair == 0 ? (float) SACRED_AMOK_TURNS / SHATTERED_AMOK_TURNS : 1f;
	}

	//The StartItems keys of the item classes that are sacred in this lair.
	public static String[] itemKeys( int lair ) {
		return ( lair == 0 ? QUARRY : lair == 1 ? MOTHER : lair == DeerRules.LAIR ? DEER : NONE ).clone();
	}

	public static boolean hasSacred( int lair ) {
		return itemKeys( lair ).length > 0;
	}

	//The hero held sacred items of lair held (-1 for none) and now stands in lair here (-1 for anywhere else).
	public static boolean purges( int held, int here ) {
		return held >= 0 && held != here;
	}

	//What the hero holds after arriving in lair here: its sacred items, or nothing.
	public static int heldAfter( int here ) {
		return hasSacred( here ) ? here : -1;
	}
}
