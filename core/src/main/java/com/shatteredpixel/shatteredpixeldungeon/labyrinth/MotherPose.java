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

import com.shatteredpixel.shatteredpixeldungeon.sprites.CharSprite;

//The decisions behind the Drowned Mother's drawing, kept free of graphics so they can be tested. She is either shown
//open or sunk; a request to change waits while a one-shot animation is playing so nothing is cut mid-frame.
final class MotherPose {

	//Her waterline lands on row 11 of the 16 pixel cell, so only 4 pixels of her stand in the cell above.
	static final float PERSPECTIVE_RAISE = 3 / 16f;

	enum Busy { NONE, ATTACK, TRANSITION, BEAM, DYING }

	enum Beam { NONE, RISE, LOOP, FIRE, RECOVER }

	enum Action { NONE, SINK, SURFACE, SURFACE_INSTANT }

	private MotherPose() {}

	//What to do right now. NONE while busy means the request stays pending until the animation ends and is asked again.
	static Action decide( boolean wantSunk, boolean shownSunk, Busy busy ) {
		if (busy == Busy.DYING || wantSunk == shownSunk) return Action.NONE;
		if (wantSunk) return busy == Busy.NONE ? Action.SINK : Action.NONE;
		switch (busy) {
			case NONE: return Action.SURFACE;
			//the bite is drawn open anyway, so the pose changes under it with no rising animation after it
			case ATTACK: return Action.SURFACE_INSTANT;
			default: return Action.NONE;
		}
	}

	//Only a bite or her death may cut a sinking or rising; walking and idling wait for it.
	static boolean mayInterruptTransition( boolean attack, boolean die ) {
		return attack || die;
	}

	//She is drawn fully solid while sunk: the fade that Invisibility gives other sprites would show half of her.
	static boolean refusesState( CharSprite.State state ) {
		return state == CharSprite.State.INVISIBLE;
	}

	//The beam animation: rear up while it is told, hold while it stays told, the shot, then settle. Told or shot while
	//sunk it stays on the light particles only (she does not surface for it). Cancelled tells settle without a shot.
	static Beam stepBeam( Beam now, boolean animDone, boolean charging, boolean firing, boolean sunk ) {
		switch (now) {
			case NONE:
				if (sunk) return Beam.NONE;
				if (firing) return Beam.FIRE;
				return charging ? Beam.RISE : Beam.NONE;
			case RISE:
				if (!animDone) return Beam.RISE;
				if (firing) return Beam.FIRE;
				return charging ? Beam.LOOP : Beam.RECOVER;
			case LOOP:
				if (firing) return Beam.FIRE;
				return charging ? Beam.LOOP : Beam.RECOVER;
			case FIRE:
				return animDone ? Beam.RECOVER : Beam.FIRE;
			default:
				return animDone ? Beam.NONE : Beam.RECOVER;
		}
	}

	//A shot told to an idle sprite that does not start it this step (she is sunk, or a bite is playing) is over: it
	//must not wait and show later with no beam. Shots meant for a rise already under way are kept until they fire.
	static boolean dropsShot( Beam now, Beam next, boolean firing ) {
		return firing && now == Beam.NONE && next == Beam.NONE;
	}
}
