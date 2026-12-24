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

//How a beast's core leads to a class: the kit given at the absorb and the class the guild offers after the Goo.
//Only the routes that are built are offered. Pure rules, so they are unit-tested.
public class ClassPathRules {

	//The HeroClass names whose road is built.
	public static final String[] BUILT_ROUTES = { "WARRIOR" };

	public enum Seal { AFFIX, LOOSE }

	//The kit comes once, from a Hornfather core, when the Sanctuary is done (a save from before has the core
	//but no kit, and gets it on its next arrival).
	public static boolean grantsKit( boolean kitGranted, boolean sanctuaryDone, int coreBeast ) {
		return !kitGranted && sanctuaryDone && coreBeast == BeastKind.HORNFATHER.lair();
	}

	//The class the shrine keeper teaches once the core is set (null before it, or when the road is not built).
	public static String classTalk( boolean sanctuaryDone, int coreBeast ) {
		return sanctuaryDone ? offeredClass( false, true, coreBeast ) : null;
	}

	//The throwing stones spill from the dying Hornfather, once per character (the kit is given after the core).
	public static boolean dropsStones( boolean kitGranted, int lair ) {
		return !kitGranted && lair == BeastKind.HORNFATHER.lair();
	}

	//The StartItems keys of the Warrior's kit; the sword stays as it is.
	public static String[] kitKeys() {
		return new String[]{ "ThrowingStone", "BrokenSeal" };
	}

	//The things the kit makes known without being found.
	public static String[] knownKeys() {
		return new String[]{ "PotionOfHealing", "ScrollOfRage" };
	}

	//The seal wakes on worn armour that has none; otherwise it is kept loose.
	public static Seal sealPlacement( boolean hasArmor, boolean armorHasSeal ) {
		return hasArmor && !armorHasSeal ? Seal.AFFIX : Seal.LOOSE;
	}

	//The class the guild offers: the route of the core beast, once the Goo is beaten, while the hero has no class.
	//Null when nothing is offered (including a beast whose road is not built).
	public static String offeredClass( boolean classChosen, boolean gooEverBeaten, int coreBeast ) {
		if (classChosen || !gooEverBeaten || coreBeast < 0 || coreBeast >= SanctuaryRules.LAIRS) return null;
		String route = BeastKind.ofLair( coreBeast ).route();
		for (String built : BUILT_ROUTES) {
			if (built.equals( route )) return route;
		}
		return null;
	}
}
