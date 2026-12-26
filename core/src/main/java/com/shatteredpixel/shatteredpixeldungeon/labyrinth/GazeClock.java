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

import com.watabou.utils.Bundle;

//The clock behind the deer's scanning light: which octant is warned next, and the octant that has been warned (its cells shown) but
//has not yet landed. A warning lands one turn after it is shown, the first one included. Pure data plus a Bundle, so it is
//unit-tested. A reload keeps which octant comes next but never a warning: nothing is fired unseen.
public class GazeClock {

	private static final String NEXT = "deer_gaze_next";
	private static final String WARNED = "deer_gaze_warned";
	private static final String GRACE = "deer_gaze_grace";

	//The octant the next warning is for, or -1 before the light has started
	int next = -1;
	//Landings still to go in the grace circle: drawn, but no damage and no crystal lit
	int graceLeft = DeerRules.GAZE_GRACE_TURNS;
	//The warned octant (-1 for none), its cells (fixed at the warning) and when it lands
	int warnedOctant = -1;
	int[] cells = new int[0];
	//The facing mirrors that will send the warned octant's light back to him (cells; fixed at the warning, not saved)
	int[] mirrors = new int[0];
	float landAt = -1f;

	boolean started() {
		return next >= 0;
	}

	boolean pending() {
		return warnedOctant >= 0;
	}

	void start( int octant ) {
		next = octant;
	}

	//Warns the next octant with these cells; it lands GAZE_LEAD turns from now. Refused before the start or while one is pending.
	boolean warn( int[] warnedCells, float now ) {
		return warn( warnedCells, new int[0], now );
	}

	//As above, also recording the facing mirrors that will reflect.
	boolean warn( int[] warnedCells, int[] reflecting, float now ) {
		if (!started() || pending()) return false;
		warnedOctant = next;
		cells = warnedCells.clone();
		mirrors = reflecting.clone();
		landAt = now + DeerRules.GAZE_LEAD;
		return true;
	}

	//One landing is about to happen: true while it is a grace landing (and one of the grace turns is used up).
	boolean takeGrace() {
		if (graceLeft <= 0) return false;
		graceLeft--;
		return true;
	}

	boolean dueToLand( float now ) {
		return pending() && now >= landAt;
	}

	//The warned octant lands: it is cleared and the light moves one octant clockwise. Returns the octant that landed.
	int land() {
		int landed = warnedOctant;
		clear();
		if (landed >= 0) next = GazePlan.next( landed );
		return landed;
	}

	//Stunned, or a reload: the warning is dropped and the same octant is warned again.
	void cancel() {
		if (pending()) next = warnedOctant;
		clear();
	}

	//Debug: the light moves on one octant without landing.
	void skip() {
		if (!started()) return;
		if (pending()) next = warnedOctant;
		clear();
		next = GazePlan.next( next );
	}

	//Actor.fixTime pulled the game clock back (every save does): a warned octant's landing moves with it.
	void shiftTime( float decrement ) {
		if (pending()) landAt -= decrement;
	}

	void restored() {
		cancel();
	}

	private void clear() {
		warnedOctant = -1;
		cells = new int[0];
		mirrors = new int[0];
		landAt = -1f;
	}

	void storeInBundle( Bundle bundle ) {
		bundle.put( NEXT, next );
		bundle.put( WARNED, warnedOctant );
		bundle.put( GRACE, graceLeft );
	}

	//The warned octant is dropped but its index kept; missing keys leave a clock that has not started.
	void restoreFromBundle( Bundle bundle ) {
		clear();
		int saved = bundle.contains( NEXT ) ? bundle.getInt( NEXT ) : -1;
		int warned = bundle.contains( WARNED ) ? bundle.getInt( WARNED ) : -1;
		//a save from before the grace circle is a fight already on, unless the light never started (the deer still asleep)
		boolean neverStarted = warned < 0 && saved < 0;
		graceLeft = bundle.contains( GRACE ) ? Math.max( 0, Math.min( DeerRules.GAZE_GRACE_TURNS, bundle.getInt( GRACE ) ) )
				: neverStarted ? DeerRules.GAZE_GRACE_TURNS : 0;
		next = warned >= 0 && warned < GazePlan.OCTANTS ? warned : saved >= 0 && saved < GazePlan.OCTANTS ? saved : -1;
	}
}
