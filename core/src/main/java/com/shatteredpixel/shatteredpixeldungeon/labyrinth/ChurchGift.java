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

import java.util.List;

//The town church priest hands over one weapon per character once the saint has been freed. Pure data.
final class ChurchGift {

	//the one place to swap in a holy mace later
	static final String ITEM = "Cudgel";

	private ChurchGift() {}

	static boolean gives( boolean saintFreedOnce, boolean cudgelGiven ) {
		return saintFreedOnce && !cudgelGiven;
	}

	//The town priest's talk as one sequence of message keys: the gift page then the well page, or the well page, or the closed doors.
	static List<String> townPages( boolean saintFreedOnce, boolean gifting ) {
		if (gifting) return List.of( "line_gift", "line_after" );
		return List.of( saintFreedOnce ? "line_after" : "line" );
	}

	//The talk bubble over the town priest: only while the gift is owed.
	static boolean alert( boolean saintFreedOnce, boolean cudgelGiven ) {
		return gives( saintFreedOnce, cudgelGiven );
	}
}
