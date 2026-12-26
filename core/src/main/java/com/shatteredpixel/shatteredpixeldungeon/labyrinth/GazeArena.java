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

//What the deer's light plays on: his cell, the map, the walls (solid), the cells his light may reach (inRoom) and the door lane, where
//no mirror is born and no fawn is called. Built once per level. Pure data, so it is unit-tested with the rules that use it.
public class GazeArena {

	final int deer;
	final int width;
	final int height;
	final boolean[] solid;
	final boolean[] inRoom;
	final boolean[] doorLane;

	public GazeArena( int deer, int width, int height, boolean[] solid, boolean[] inRoom, int[] doorLane ) {
		this.deer = deer;
		this.width = width;
		this.height = height;
		this.solid = solid.clone();
		this.inRoom = inRoom.clone();
		this.doorLane = new boolean[width * height];
		for (int cell : doorLane) this.doorLane[cell] = true;
	}

	boolean inBounds( int cell ) {
		return cell >= 0 && cell < width * height;
	}

	//The distance in king's moves from his cell.
	int deerDistance( int cell ) {
		return Math.max( Math.abs( cell % width - deer % width ), Math.abs( cell / width - deer / width ) );
	}
}
