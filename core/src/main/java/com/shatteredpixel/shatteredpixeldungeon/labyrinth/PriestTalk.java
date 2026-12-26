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

//What the lair priest says: his talk follows the fight (before, slain, freed) and tells it as one chained talk of short pages (WndTalkPages).
//Pure data.
final class PriestTalk {

	enum Stage { BEFORE, SLAIN, FREED }

	private static final int BEFORE_PAGES = 5;

	private PriestTalk() {}

	static Stage stage( boolean motherDown, boolean saintFreed ) {
		if (saintFreed) return Stage.FREED;
		return motherDown ? Stage.SLAIN : Stage.BEFORE;
	}

	static int pageCount( Stage stage ) {
		return stage == Stage.BEFORE ? BEFORE_PAGES : 1;
	}

	//The pages of one talk, each a list of message keys joined into one text. A talk always starts at page one
	//(it replays the whole stage); the Purity gift text joins page one.
	static List<List<String>> pages( Stage stage, boolean gift, int bladeOutcome ) {
		List<List<String>> pages = new ArrayList<>();
		for (int page = 0; page < pageCount( stage ); page++) {
			List<String> keys = new ArrayList<>();
			if (page == 0 && gift) keys.add( "line_gift" );
			keys.add( key( stage, page, bladeOutcome ) );
			pages.add( keys );
		}
		return pages;
	}

	//The message key of a page. After the freeing the line tells what the freeing did to the blade (BladeBreakRules).
	static String key( Stage stage, int page, int bladeOutcome ) {
		switch (stage) {
			case SLAIN: return "line_slain";
			case FREED:
				if (bladeOutcome == BladeBreakRules.BROKE) return "line_freed_unarmed";
				return bladeOutcome == BladeBreakRules.SPARED ? "line_freed_spared" : "line_freed";
			default: return "line_" + ( page + 1 );
		}
	}

	//The talk bubble over the priest: a bottle is owed, the stage is new, or the stage has not been heard in full yet (heardPages counts the pages of the last full hearing).
	static boolean alert( boolean gives, Stage heardStage, int heardPages, Stage stage ) {
		if (gives) return true;
		return heardStage != stage || heardPages < pageCount( stage );
	}
}
