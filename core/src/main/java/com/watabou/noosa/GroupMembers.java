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
package com.watabou.noosa;

import java.util.ArrayList;

//Debug-tool helper (Labyrinth PD): a copy of a Group's member slots, taken under the group's own lock, so the UI inspector
//can read it while the actor thread adds and removes members. Lives in this package only to reach Group.members, which is
//protected; Group itself is untouched. Null slots (left by Group.erase) are kept, so the slot number stays true.
public final class GroupMembers {

	private GroupMembers() {}

	public static ArrayList<Gizmo> snapshot( Group group ) {
		synchronized (group) {
			if (group.members == null) return new ArrayList<>();
			return new ArrayList<>( group.members );
		}
	}
}
