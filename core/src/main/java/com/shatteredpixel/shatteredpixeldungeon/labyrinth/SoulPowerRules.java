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

//The numbers behind the soul power bar in the status pane. Pure, tested without the game.
public final class SoulPowerRules {

	//Small pane: the buffs drop this far to make room for the strip under HP.
	public static final float SMALL_SHIFT = 6f;
	//Large pane: the whole pane lifts this far to make room for the strip under EXP.
	public static final float LARGE_LIFT = 9f;

	//Width of each end cap of the trough, drawn outside the fill.
	public static final int CAP = 2;
	//Small pane only: the HP bar art is slanted, its bottom row (y 43 in status_pane.png) is 47 of 50 px wide,
	//so the bottom edge ends this far before the bar's right end. The SP strip's right end lines up with it.
	public static final int HP_BOTTOM_INSET = 3;
	//Ray's visual choice after seeing it on the phone: the small strip stops this much further left.
	public static final int SMALL_EXTRA_INSET = 4;

	private SoulPowerRules() {
	}

	//The fill width for an HP bar this wide. Small pane: fill + right cap end where the HP bar's bottom edge ends.
	//Large pane: the full HP width, as before.
	public static float spWidth( float hpWidth, boolean large ) {
		if (large) return hpWidth;
		return Math.max( 0f, hpWidth - HP_BOTTOM_INSET - SMALL_EXTRA_INSET - CAP );
	}

	//How full the bar is, 0..1; no maximum means empty.
	public static float fraction( int points, int max ) {
		if (max <= 0) return 0f;
		return Math.max( 0f, Math.min( 1f, points / (float) max ) );
	}

	public static float buffShift( boolean large, boolean unlocked ) {
		return !large && unlocked ? SMALL_SHIFT : 0f;
	}

	public static float paneLift( boolean large, boolean unlocked ) {
		return large && unlocked ? LARGE_LIFT : 0f;
	}

	//The one-time card shows once the bar is unlocked, the card is unseen, the hero can act and nothing is open.
	public static boolean cardDue( boolean unlocked, boolean seen, boolean heroReady, boolean windowOpen ) {
		return unlocked && !seen && heroReady && !windowOpen;
	}
}
