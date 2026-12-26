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

//The priest of the nave hands over the lair's one Purity (it no longer lies across the water): once per arrival, only while the
//Mother lives, and never to a hero who already carries a bottle. Pure data.
final class PurityGift {

	private PurityGift() {}

	static boolean gives( boolean motherAlive, boolean giftedThisArrival, boolean heroHolds ) {
		return motherAlive && !giftedThisArrival && !heroHolds;
	}

	//The talk bubble over the priest: he has not been heard yet, or he has a bottle to give.
	static boolean alert( boolean talked, boolean gives ) {
		return !talked || gives;
	}

	//A bottle in the pack or lying on the lair's floor is still the arrival's bottle (the floor keeps it when the hero leaves).
	static boolean held( int inPack, int onFloor ) {
		return inPack + onFloor > 0;
	}
}
