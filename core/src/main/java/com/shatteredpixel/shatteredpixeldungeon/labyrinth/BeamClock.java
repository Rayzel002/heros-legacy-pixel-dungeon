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

//The one clock behind every use of the Drowned Mother's corrupted beam: the quiet turns after one, and the beam that has been
//told (its warning shown) but has not yet landed. Owned and saved by MotherState. Pure data, so it is unit-tested.
//Its guarantees (never a beam without a warning first, never two at once, a quiet spell after each) are what keep the hero from
//being locked down.
public class BeamClock {

	private static final String COOLDOWN = "dm_beam_cd";
	private static final String USE = "dm_beam_use";
	private static final String CELLS = "dm_beam_cells";
	private static final String LAND = "dm_beam_land";

	//Whole turns still to wait before the next beam may be told.
	int cooldown = 0;
	//The beam in the air: how it is used, the cells it will cover (stored at the warning) and when it lands.
	CageRules.Use use = CageRules.Use.NONE;
	int[] cells = new int[0];
	float landAt = -1f;

	boolean pending() {
		return use != CageRules.Use.NONE;
	}

	//A beam may be told: nothing in the air and the cooldown spent.
	boolean ready() {
		return !pending() && cooldown <= 0;
	}

	//One whole turn passes. The quiet turns count only while no beam is in the air.
	void tick() {
		if (pending()) return;
		cooldown = Math.max( 0, cooldown - 1 );
	}

	//Starts a warning that lands warnTurns turns from now (at least one: a tell never lands in the turn it is told). Refused
	//(false) while a beam is in the air or the clock is cooling, or for no use.
	boolean tell( CageRules.Use how, int[] path, float now, int warnTurns ) {
		if (how == CageRules.Use.NONE || !ready()) return false;
		use = how;
		cells = path.clone();
		landAt = now + Math.max( 1, warnTurns );
		return true;
	}

	//The told beam's time has come.
	boolean dueToLand( float now ) {
		return pending() && now >= landAt;
	}

	//The beam lands (or is spent): the pending beam is cleared and the quiet turns begin.
	void fire() {
		clear();
		cooldown = CageRules.BEAM_COOLDOWN;
	}

	//A seal broke: whatever was told is cancelled and the hero has a quiet spell while the new curse set flashes.
	void afterBreak() {
		clear();
		cooldown = Math.max( cooldown, CageRules.BREAK_GRACE );
	}

	//The first set of hidden curse tiles has been laid: no beam until its flash is over.
	void afterFirstCurse() {
		cooldown = Math.max( cooldown, CageRules.FIRST_BEAM_DELAY );
	}

	//Actor.fixTime pulled the game clock back (every save does): a told beam's landing moves with it, or it would land that many
	//turns late while the marks (TargetedCell) were already pulled back.
	void shiftTime( float decrement ) {
		if (pending()) landAt -= decrement;
	}

	//The level was reloaded: a told beam is dropped, never fired unseen, and the next one waits a breath.
	void restored() {
		clear();
		MotherView.clearBeam();
		cooldown = 1;
	}

	private void clear() {
		use = CageRules.Use.NONE;
		cells = new int[0];
		landAt = -1f;
	}

	void storeInBundle( Bundle bundle ) {
		bundle.put( COOLDOWN, cooldown );
		bundle.put( USE, use == CageRules.Use.NONE ? -1 : use.ordinal() );
		bundle.put( CELLS, cells );
		bundle.put( LAND, landAt );
	}

	//Missing keys (an older save) leave a fresh clock.
	void restoreFromBundle( Bundle bundle ) {
		cooldown = bundle.contains( COOLDOWN ) ? Math.max( 0, bundle.getInt( COOLDOWN ) ) : 0;
		int saved = bundle.contains( USE ) ? bundle.getInt( USE ) : -1;
		CageRules.Use[] uses = CageRules.Use.values();
		use = saved > 0 && saved < uses.length ? uses[saved] : CageRules.Use.NONE;
		cells = use != CageRules.Use.NONE && bundle.contains( CELLS ) ? bundle.getIntArray( CELLS ) : new int[0];
		landAt = use != CageRules.Use.NONE && bundle.contains( LAND ) ? bundle.getFloat( LAND ) : -1f;
	}
}
