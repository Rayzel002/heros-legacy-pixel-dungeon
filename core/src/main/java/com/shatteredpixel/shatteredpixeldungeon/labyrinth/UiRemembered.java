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

import java.util.ArrayList;
import java.util.List;

//UI inspector: remembered layouts. "Rem" stores what took up room on the screen right now (with the screen size and a note
//about the settings and whether a boss was up), up to 8, in statics so they survive the inspector being reinstalled in a
//new scene. Free space on "all remembered" is what is free in every layout of the same screen size. Pure.
final class UiRemembered {

	private UiRemembered() {}

	static final int MAX = 8;

	static final class Layout {
		final int w, h;
		final String tag;
		final boolean boss;
		final List<float[]> obstacles;

		Layout( int w, int h, String tag, boolean boss, List<float[]> obstacles ) {
			this.w = w;
			this.h = h;
			this.tag = tag;
			this.boss = boss;
			this.obstacles = obstacles;
		}
	}

	private static final List<Layout> ALL = new ArrayList<>();

	static synchronized void add( int w, int h, String tag, boolean boss, List<float[]> obstacles ) {
		List<float[]> copy = new ArrayList<>();
		for (float[] o : obstacles) copy.add( o.clone() );
		ALL.add( new Layout( w, h, tag, boss, copy ) );
		while (ALL.size() > MAX) ALL.remove( 0 );
	}

	static synchronized void clear() {
		ALL.clear();
	}

	static synchronized int count() {
		return ALL.size();
	}

	static synchronized List<Layout> sameSize( int w, int h ) {
		List<Layout> out = new ArrayList<>();
		for (Layout l : ALL) {
			if (l.w == w && l.h == h) out.add( l );
		}
		return out;
	}

	//how many remembered layouts are for another screen size (they are skipped: use the dump script for those)
	static synchronized int otherSizes( int w, int h ) {
		return ALL.size() - sameSize( w, h ).size();
	}

	//every obstacle of every same-size layout: what is free in this list is free in all of them
	static List<float[]> joined( int w, int h ) {
		List<float[]> out = new ArrayList<>();
		for (Layout l : sameSize( w, h )) out.addAll( l.obstacles );
		return out;
	}
}
