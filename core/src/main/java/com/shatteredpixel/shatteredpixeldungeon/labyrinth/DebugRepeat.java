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

//The last debug action that ran, so the main page can offer "Repeat: ..." as its first row. Kept for the session only,
//never saved. Pure: no game objects, the caller hands in the label and the action.
final class DebugRepeat {

	private static String label;
	private static Runnable action;

	private DebugRepeat() {}

	//Remembers the action first, so a retry is possible even when it throws, then runs it.
	static void run( String name, Runnable what ) {
		label = name;
		action = what;
		what.run();
	}

	//Runs the remembered action again; the memory stays as it was.
	static void repeat() {
		if (action != null) action.run();
	}

	static boolean has() {
		return action != null;
	}

	static String label() {
		return label;
	}

	static void clear() {
		label = null;
		action = null;
	}
}
