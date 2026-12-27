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

//UI inspector: "capture all settings". Walks the interface settings that change the HUD (interface size, flipped tags, flipped
//toolbar), asks for a dump of each, and then puts the player's own settings back. This file is the pure part: the list of
//combinations and a small state machine that says what to do next (apply, dump, restore); the driver does the doing.
//The machine starts with a restore pending and only clears it when the driver says the restore really happened, so a failure
//or a cancel can never leave the player's settings changed.
final class UiCapture {

	private UiCapture() {}

	enum Kind { NONE, APPLY, DUMP, RESTORE }

	static final class Combo {
		final int size;
		final boolean flipTags, flipToolbar;

		Combo( int size, boolean flipTags, boolean flipToolbar ) {
			this.size = size;
			this.flipTags = flipTags;
			this.flipToolbar = flipToolbar;
		}

		@Override
		public boolean equals( Object o ) {
			return o instanceof Combo && ( (Combo)o ).size == size && ( (Combo)o ).flipTags == flipTags
					&& ( (Combo)o ).flipToolbar == flipToolbar;
		}

		@Override
		public int hashCode() {
			return size * 4 + ( flipTags ? 2 : 0 ) + ( flipToolbar ? 1 : 0 );
		}

		@Override
		public String toString() {
			return "size " + size + " flipTags " + flipTags + " flipToolbar " + flipToolbar;
		}
	}

	static final class Action {
		final Kind kind;
		final Combo combo;

		Action( Kind kind, Combo combo ) {
			this.kind = kind;
			this.combo = combo;
		}
	}

	private static final Action NOTHING = new Action( Kind.NONE, null );

	//Interface size 0 with every tag and toolbar flip; the bigger interfaces (only on screens that can run them) with tag
	//flips only, because the toolbar flip is ignored there: they keep the player's own toolbar flip.
	static List<Combo> combos( boolean bigInterfaceAvailable, boolean originalFlipToolbar ) {
		List<Combo> out = new ArrayList<>();
		for (boolean tags : new boolean[]{ false, true }) {
			for (boolean toolbar : new boolean[]{ false, true }) out.add( new Combo( 0, tags, toolbar ) );
		}
		if (bigInterfaceAvailable) {
			for (int size = 1; size <= 2; size++) {
				for (boolean tags : new boolean[]{ false, true }) out.add( new Combo( size, tags, originalFlipToolbar ) );
			}
		}
		return out;
	}

	//A capture may start only when the player's settings are all back (never take half-changed settings as "the original")
	//and no window is open (rebuilding the scene would close it).
	static boolean mayStart( Machine existing, boolean windowShowing ) {
		return !windowShowing && ( existing == null || !existing.restorePending() );
	}

	private enum State { APPLY_NEXT, WAITING, RESTORE_NEXT, DONE }

	static final class Machine {
		private final List<Combo> combos;
		private final Combo original;
		private final int waitRefreshes;
		private State state = State.APPLY_NEXT;
		private int index;
		private int waiting;
		private boolean restorePending = true;

		Machine( List<Combo> combos, Combo original, int waitRefreshes ) {
			this.combos = combos;
			this.original = original;
			this.waitRefreshes = waitRefreshes;
		}

		//Called once per inspector refresh. Apply a combination, give the screen `waitRefreshes` refreshes to settle, dump.
		Action tick() {
			switch (state) {
				case APPLY_NEXT:
					state = State.WAITING;
					waiting = waitRefreshes;
					return new Action( Kind.APPLY, combos.get( index ) );
				case WAITING:
					if (--waiting > 0) return NOTHING;
					index++;
					state = index < combos.size() ? State.APPLY_NEXT : State.RESTORE_NEXT;
					return new Action( Kind.DUMP, combos.get( index - 1 ) );
				case RESTORE_NEXT:
					state = State.DONE;
					return new Action( Kind.RESTORE, original );
				default:
					return NOTHING;
			}
		}

		//Stop now: restore the player's settings at once (the driver confirms with restored()).
		Action cancel() {
			if (!restorePending) return NOTHING;
			state = State.DONE;
			return new Action( Kind.RESTORE, original );
		}

		//A restore that failed is asked for again (from a later reinstall) until the driver confirms it.
		Action retryRestore() {
			return restorePending ? new Action( Kind.RESTORE, original ) : NOTHING;
		}

		void restored() {
			restorePending = false;
			state = State.DONE;
		}

		boolean running() {
			return state != State.DONE;
		}

		boolean restorePending() {
			return restorePending;
		}

		//"cap 3/8": the combination being captured
		String progress() {
			return "cap " + Math.min( combos.size(), index + 1 ) + "/" + combos.size();
		}
	}

	// ---- the restore file (written before the first change, removed once restored) ----

	static String serialize( Combo c ) {
		return "size=" + c.size + "\nflipTags=" + c.flipTags + "\nflipToolbar=" + c.flipToolbar + "\n";
	}

	//null for anything that is not a complete, sensible restore file
	static Combo parse( String text ) {
		Integer size = null;
		Boolean tags = null, toolbar = null;
		for (String line : text.split( "\n" )) {
			String[] kv = line.trim().split( "=", 2 );
			if (kv.length != 2) continue;
			try {
				if (kv[0].equals( "size" )) size = Integer.valueOf( kv[1].trim() );
				else if (kv[0].equals( "flipTags" )) tags = bool( kv[1] );
				else if (kv[0].equals( "flipToolbar" )) toolbar = bool( kv[1] );
			} catch (NumberFormatException e) {
				return null;
			}
		}
		if (size == null || tags == null || toolbar == null || size < 0 || size > 2) return null;
		return new Combo( size, tags, toolbar );
	}

	private static Boolean bool( String s ) {
		String t = s.trim();
		if (!t.equals( "true" ) && !t.equals( "false" )) throw new NumberFormatException( t );
		return Boolean.valueOf( t );
	}
}
