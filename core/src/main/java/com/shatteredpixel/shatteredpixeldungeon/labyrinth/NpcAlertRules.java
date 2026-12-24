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

//Pure rules for when a townsperson shows the "!" over their head: the hero is expected to talk to them now.
//Shops never call (they are closed); the smith and trader have no rule.
public class NpcAlertRules {

	private NpcAlertRules() {}

	//the dying barbarian calls until he has given his gift
	public static boolean barbarian( boolean given ) {
		return !given;
	}

	//The shrine keeper calls on the first visit (his plaque explanation), and once the core is set and the road
	//built (sanctuaryDone, the same fact that makes his talk teach the class) until the class is taught.
	public static boolean keeper( boolean talkedClerk, boolean sanctuaryDone, boolean taughtClass ) {
		return !talkedClerk || ( sanctuaryDone && !taughtClass );
	}

	//the mentor calls when the guide is on a step he has not yet told the hero about
	public static boolean mentor( int step, int toldStep ) {
		return step > toldStep;
	}

	//the clerk calls when his talk offers the hero a class
	public static boolean clerk( boolean offersClass ) {
		return offersClass;
	}
}
