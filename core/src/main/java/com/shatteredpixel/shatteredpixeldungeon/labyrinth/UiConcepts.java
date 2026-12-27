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

import com.shatteredpixel.shatteredpixeldungeon.ui.Window;
import com.watabou.noosa.Gizmo;
import com.watabou.noosa.PointerArea;
import com.watabou.noosa.SkinnedBlock;
import com.watabou.noosa.ui.Component;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.WeakHashMap;

//UI inspector (debug only): the concept dictionary and the rules that give every element a name a person can read.
//The table itself is UiConceptTable (one entry per field of the HUD classes, with a purpose and a source anchor). A new
//upstream field fails UiConceptsTest until it has an entry, so the dictionary cannot drift quietly.
//
//Lookup order, first hit wins: tag registry, dictionary by field ("GameScene.toolbar"), dictionary by class
//(nearest superclass first), two rules for unnamed top-level blockers, window names, an auto-name from the field
//("Journal button~", the tilde meaning "not curated yet"). Anything else is "part of <nearest named ancestor>", which
//the tree walker fills in.
final class UiConcepts {

	private UiConcepts() {}

	//what a UI element's position or size depends on (shown to the coder in a later slice)
	static final int SIZE = 1, FLIP_TAGS = 2, FLIP_TOOLBAR = 4, TOOLBAR_MODE = 8, PORTRAIT = 16, BOSS = 32, SOUL = 64,
			TRANSIENT = 128,
			//drawn over a neighbour on purpose (a toast over the log, the tags): not an overlap problem
			LAYERED = 256,
			//small tap targets are fine here (a thin bar, a row of small icons)
			SMALL_OK = 512;

	static final class Entry {
		//"Owner.field", "Owner.field[]", "class:Name", "tag:id" or "rule:name"
		final String key, name, purpose;
		//file under com/shatteredpixel/shatteredpixeldungeon/ and a text that occurs exactly once in it
		final String srcFile, srcFind;
		final int moves;

		Entry( String key, String name, String purpose, String srcFile, String srcFind, int moves ) {
			this.key = key;
			this.name = name;
			this.purpose = purpose;
			this.srcFile = srcFile;
			this.srcFind = srcFind;
			this.moves = moves;
		}
	}

	private static Map<String, Entry> index;

	static List<Entry> entries() {
		return Arrays.asList( UiConceptTable.ENTRIES );
	}

	static synchronized Entry find( String key ) {
		if (index == null) {
			index = new HashMap<>();
			for (Entry e : UiConceptTable.ENTRIES) index.put( e.key, e );
		}
		return index.get( key );
	}

	// ---- tag registry ----

	private static final Map<Gizmo, String> TAGS = Collections.synchronizedMap( new WeakHashMap<Gizmo, String>() );

	//Names something that is added to the scene without being held in a field (the DEBUG button). id matches "tag:<id>".
	static void tag( Gizmo g, String id ) {
		TAGS.put( g, id );
	}

	// ---- naming ----

	static UiTreeWalker.Naming resolve( Gizmo g, UiFieldNames.Ref ref, String path, boolean topLevel ) {
		String tagId = TAGS.get( g );
		if (tagId != null) {
			Entry e = find( "tag:" + tagId );
			if (e != null) return new UiTreeWalker.Naming( e.name, e.key, path, true, false );
		}
		if (ref != null) {
			Entry e = find( ref.key() );
			if (e != null) return curated( e, ref.index, path );
		}
		Entry byClass = classEntry( g.getClass() );
		if (byClass != null) return curated( byClass, -1, path );
		if (topLevel && ref == null) {
			if (g instanceof PointerArea) return curated( find( "rule:input_blocker" ), -1, path );
			if (g instanceof SkinnedBlock) return curated( find( "rule:inset_bar" ), -1, path );
		}
		if (g instanceof Window) {
			return new UiTreeWalker.Naming( windowName( g.getClass().getSimpleName() ), "", path, true, false );
		}
		if (ref != null) {
			return new UiTreeWalker.Naming( autoName( ref.field, ref.index ) + "~", "", path, g instanceof Component, true );
		}
		return null;
	}

	private static final Map<Class<?>, Entry> CLASS_ENTRIES = new HashMap<>();

	//the dictionary entry for a class or its nearest superclass; remembered per class (a miss too)
	private static synchronized Entry classEntry( Class<?> type ) {
		if (CLASS_ENTRIES.containsKey( type )) return CLASS_ENTRIES.get( type );
		Entry found = null;
		for (Class<?> c = type; c != null && c != Object.class && found == null; c = c.getSuperclass()) {
			found = find( "class:" + c.getSimpleName() );
		}
		CLASS_ENTRIES.put( type, found );
		return found;
	}

	private static UiTreeWalker.Naming curated( Entry e, int index, String path ) {
		String name = e.name.replace( "{n}", String.valueOf( index + 1 ) );
		return new UiTreeWalker.Naming( name, e.key, path, true, false );
	}

	//"Window: Game menu" from the dictionary, else made from the class name ("WndTradeItem" -> "Window: Trade item").
	static String windowName( String simpleName ) {
		Entry e = find( "class:" + simpleName );
		if (e != null) return e.name;
		String words = simpleName.startsWith( "Wnd" ) ? simpleName.substring( 3 ) : simpleName;
		return "Window: " + sentence( split( words ), false );
	}

	//"btnJournal" -> "Journal button", "hpText" -> "HP text", "btnQuick" index 2 -> "Quick button 3".
	static String autoName( String field, int index ) {
		List<String> words = split( field );
		boolean button = !words.isEmpty() && words.get( 0 ).equals( "btn" );
		if (button) words.remove( 0 );
		String name = sentence( words, false );
		if (button) name = name.isEmpty() ? "Button" : name + " button";
		if (index >= 0) name += " " + ( index + 1 );
		return name;
	}

	private static final String[] ACRONYMS = { "hp", "xp", "ui", "sp" };

	private static String sentence( List<String> words, boolean unused ) {
		StringBuilder out = new StringBuilder();
		for (String w : words) {
			if (out.length() > 0) out.append( ' ' );
			String lower = w.toLowerCase( Locale.ENGLISH );
			boolean acronym = Arrays.asList( ACRONYMS ).contains( lower );
			if (lower.equals( "bg" )) lower = "background";
			out.append( acronym ? lower.toUpperCase( Locale.ENGLISH ) : lower );
		}
		if (out.length() > 0 && Character.isLowerCase( out.charAt( 0 ) )) {
			out.setCharAt( 0, Character.toUpperCase( out.charAt( 0 ) ) );
		}
		return out.toString();
	}

	//camelCase into words, keeping runs of capitals together ("shieldHP" -> shield, HP; "HPBar" -> HP, Bar)
	private static List<String> split( String s ) {
		List<String> words = new ArrayList<>();
		int start = 0;
		for (int i = 1; i < s.length(); i++) {
			char prev = s.charAt( i - 1 );
			char cur = s.charAt( i );
			boolean next = i + 1 < s.length() && Character.isLowerCase( s.charAt( i + 1 ) );
			boolean boundary = ( Character.isLowerCase( prev ) && Character.isUpperCase( cur ) )
					|| ( Character.isUpperCase( prev ) && Character.isUpperCase( cur ) && next )
					|| ( Character.isDigit( cur ) != Character.isDigit( prev ) );
			if (boundary) {
				words.add( s.substring( start, i ) );
				start = i;
			}
		}
		if (start < s.length()) words.add( s.substring( start ) );
		return words;
	}

	private static final String[] MOVE_NAMES = { "size", "flipTags", "flipToolbar", "toolbarMode", "portrait", "boss", "soul",
			"transient", "layered", "smallOk" };

	//"size, flipToolbar" for a moves mask, "" for none
	static String movesText( int moves ) {
		StringBuilder out = new StringBuilder();
		for (int i = 0; i < MOVE_NAMES.length; i++) {
			if (( moves & ( 1 << i ) ) == 0) continue;
			if (out.length() > 0) out.append( ", " );
			out.append( MOVE_NAMES[i] );
		}
		return out.toString();
	}

	static String cut( String s, int maxChars ) {
		if (s.length() <= maxChars) return s;
		return s.substring( 0, Math.max( 0, maxChars - 2 ) ) + "..";
	}
}
