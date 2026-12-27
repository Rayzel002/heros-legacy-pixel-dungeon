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

import com.badlogic.gdx.files.FileHandle;
import com.watabou.utils.FileUtils;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

//UI inspector: problems the developer has marked "Ok" (lint-style suppression). A problem is kept by its key (the rule and
//the concepts' dictionary keys, no coordinates), one per line in the debug file ui-dumps/ignored.txt, so it stays ignored
//across runs and layouts. The badge counts only the others; the Problems tab says how many are hidden. File trouble is
//swallowed: the set then lives for this run only.
final class UiIgnored {

	private UiIgnored() {}

	private static final String FILE = "ui-dumps/ignored.txt";
	private static final Set<String> KEYS = new HashSet<>();
	private static boolean loaded;

	static synchronized boolean contains( String key ) {
		ensureLoaded();
		return KEYS.contains( key );
	}

	static synchronized void add( String key ) {
		ensureLoaded();
		if (KEYS.add( key )) save();
	}

	static synchronized void unignoreAll() {
		ensureLoaded();
		KEYS.clear();
		save();
	}

	//tests: an empty set, no file
	static synchronized void clearForTest() {
		KEYS.clear();
		loaded = true;
	}

	static List<UiProblems.Problem> real( List<UiProblems.Problem> all, List<UiRecord> records ) {
		List<UiProblems.Problem> out = new ArrayList<>();
		for (UiProblems.Problem p : all) {
			if (!contains( p.key( records ) )) out.add( p );
		}
		return out;
	}

	static int ignoredCount( List<UiProblems.Problem> all, List<UiRecord> records ) {
		return all.size() - real( all, records ).size();
	}

	// ---- file format ----

	static String serialize( Set<String> keys ) {
		List<String> sorted = new ArrayList<>( keys );
		java.util.Collections.sort( sorted );
		StringBuilder out = new StringBuilder();
		for (String k : sorted) out.append( k ).append( '\n' );
		return out.toString();
	}

	static Set<String> parse( String text ) {
		Set<String> keys = new HashSet<>();
		for (String line : text.split( "\n" )) {
			String k = line.trim();
			if (!k.isEmpty()) keys.add( k );
		}
		return keys;
	}

	private static void ensureLoaded() {
		if (loaded) return;
		loaded = true;
		try {
			FileHandle f = FileUtils.getFileHandle( FILE );
			if (f.exists()) KEYS.addAll( parse( f.readString() ) );
		} catch (Exception | LinkageError e) {
			//no file system here (or unreadable): start empty
		}
	}

	private static void save() {
		try {
			FileUtils.getFileHandle( FILE ).writeString( serialize( KEYS ), false );
		} catch (Exception | LinkageError e) {
			//not saved: ignored for this run only
		}
	}
}
