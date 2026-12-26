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

import com.watabou.utils.Bundlable;
import com.watabou.utils.Bundle;

//What this character has done at the start of the game: picked a class or not, and how far
//through the Sanctuary they are. Saved under KEY. The fields are read and set by Labyrinth,
//StartKit and (later) the Sanctuary code.
public class StartState implements Bundlable {

	public static final String KEY = "lab_start";

	private static final String CLASS_CHOSEN = "class_chosen";
	private static final String SANCTUARY_DONE = "sanctuary_done";
	private static final String KILLED_BEAST = "killed_beast";
	private static final String CORE_BEAST = "core_beast";
	private static final String CORE_ASPECT = "core_aspect";
	private static final String LAST_LAIR = "last_lair";
	private static final String INTRO_SHOWN = "intro_shown";
	private static final String SACRED_LAIR = "sacred_lair";
	private static final String KIT_GRANTED = "kit_granted";
	private static final String TOME_GIVEN = "tome_given";
	private static final String SP_UNLOCKED = "sp_unlocked";
	private static final String SAINT_FREED = "saint_freed";
	private static final String SAINT_FREED_ONCE = "saint_freed_once";
	private static final String CUDGEL_GIVEN = "cudgel_given";
	private static final String BLADE_OUTCOME = "blade_outcome";
	private static final String CLASS_GRANT_LEVEL = "class_grant_level";

	//false while the character has no class yet
	public boolean classChosen = true;
	//true once the character has a core and the town gate leads to the regions
	public boolean sanctuaryDone = false;
	//the beast killed in the Sanctuary (0..5), -1 for none
	public int killedBeast = -1;
	//the beast and aspect the core came from, -1 and "" for none
	public int coreBeast = -1;
	public String coreAspect = "";
	//the lair the hero last went into, so they come back out at its hub gate; -1 for none
	public int lastLair = -1;
	//the short town story was shown; a new character has not seen it, a save without the flag has
	public boolean introShown = false;
	//the lair whose sacred items the hero may hold (they crumble on leaving it), -1 for none
	public int sacredLair = -1;
	//the class kit was given at the absorb; it comes only once and a Sanctuary reset keeps it
	public boolean kitGranted = false;
	//the Holy Tome was placed in the niche chest: once per character, a Sanctuary reset keeps it
	public boolean tomeGiven = false;
	//the first sacred beast died: the soul power bar shows in the status pane from now on
	public boolean spUnlocked = false;
	//the Remove Curse was read over the Drowned Mother's remains and the saint is free (a reset undoes it with the lair)
	public boolean saintFreed = false;
	//the saint was freed at least once: the curse has taken (or spared) the blade and the town church owes its gift.
	//Once per character; a Sanctuary reset keeps it
	public boolean saintFreedOnce = false;
	//the town church priest gave the Cudgel: once per character, a Sanctuary reset keeps it
	public boolean cudgelGiven = false;
	//what the first freeing did to the blade (BladeBreakRules.NONE, BROKE or SPARED); the priest's words follow it
	public int bladeOutcome = BladeBreakRules.NONE;
	//the hero level when the class was inherited, 0 for none (classless, or a save from before the class level)
	public int classGrantLevel = 0;

	//A beast died: only its lair stays open.
	public void recordKill( int lair ) {
		killedBeast = lair;
		spUnlocked = true;
	}

	//The kill's essence was absorbed as the core: the Sanctuary is done.
	public void recordCore( int beast, String aspect ) {
		coreBeast = beast;
		coreAspect = aspect;
		sanctuaryDone = true;
	}

	//Back to a fresh Sanctuary (a death before any core): every lair open, nothing killed. The class stays as it is.
	//spUnlocked stays: the bar, once shown, is never taken away.
	public void resetSanctuary() {
		killedBeast = -1;
		lastLair = -1;
		coreBeast = -1;
		coreAspect = "";
		sanctuaryDone = false;
		saintFreed = false;
	}

	//Reads the saved state. A save from before the Sanctuary has no key: its character has a class,
	//and the Sanctuary counts as done when it already has a core.
	public static StartState load( Bundle parent, boolean hasCore ) {
		StartState state = new StartState();
		if (parent.contains( KEY )) {
			state.restoreFromBundle( parent.getBundle( KEY ) );
		} else {
			state.sanctuaryDone = hasCore;
			state.spUnlocked = hasCore;
			state.introShown = true;
		}
		return state;
	}

	@Override
	public void storeInBundle( Bundle bundle ) {
		bundle.put( CLASS_CHOSEN, classChosen );
		bundle.put( SANCTUARY_DONE, sanctuaryDone );
		bundle.put( KILLED_BEAST, killedBeast );
		bundle.put( CORE_BEAST, coreBeast );
		bundle.put( CORE_ASPECT, coreAspect );
		bundle.put( LAST_LAIR, lastLair );
		bundle.put( INTRO_SHOWN, introShown );
		bundle.put( SACRED_LAIR, sacredLair );
		bundle.put( KIT_GRANTED, kitGranted );
		bundle.put( TOME_GIVEN, tomeGiven );
		bundle.put( SP_UNLOCKED, spUnlocked );
		bundle.put( SAINT_FREED, saintFreed );
		bundle.put( SAINT_FREED_ONCE, saintFreedOnce );
		bundle.put( CUDGEL_GIVEN, cudgelGiven );
		bundle.put( BLADE_OUTCOME, bladeOutcome );
		bundle.put( CLASS_GRANT_LEVEL, classGrantLevel );
	}

	@Override
	public void restoreFromBundle( Bundle bundle ) {
		classChosen = !bundle.contains( CLASS_CHOSEN ) || bundle.getBoolean( CLASS_CHOSEN );
		sanctuaryDone = bundle.getBoolean( SANCTUARY_DONE );
		killedBeast = bundle.contains( KILLED_BEAST ) ? bundle.getInt( KILLED_BEAST ) : -1;
		coreBeast = bundle.contains( CORE_BEAST ) ? bundle.getInt( CORE_BEAST ) : -1;
		coreAspect = bundle.contains( CORE_ASPECT ) ? bundle.getString( CORE_ASPECT ) : "";
		lastLair = bundle.contains( LAST_LAIR ) ? bundle.getInt( LAST_LAIR ) : -1;
		introShown = !bundle.contains( INTRO_SHOWN ) || bundle.getBoolean( INTRO_SHOWN );
		sacredLair = bundle.contains( SACRED_LAIR ) ? bundle.getInt( SACRED_LAIR ) : -1;
		kitGranted = bundle.contains( KIT_GRANTED ) && bundle.getBoolean( KIT_GRANTED );
		tomeGiven = bundle.contains( TOME_GIVEN ) && bundle.getBoolean( TOME_GIVEN );
		saintFreed = bundle.contains( SAINT_FREED ) && bundle.getBoolean( SAINT_FREED );
		//a save from before the flag: a freed saint was freed once
		saintFreedOnce = bundle.contains( SAINT_FREED_ONCE ) ? bundle.getBoolean( SAINT_FREED_ONCE ) : saintFreed;
		cudgelGiven = bundle.contains( CUDGEL_GIVEN ) && bundle.getBoolean( CUDGEL_GIVEN );
		bladeOutcome = bundle.contains( BLADE_OUTCOME ) ? bundle.getInt( BLADE_OUTCOME ) : BladeBreakRules.NONE;
		classGrantLevel = bundle.contains( CLASS_GRANT_LEVEL ) ? bundle.getInt( CLASS_GRANT_LEVEL ) : 0;
		//a state saved before the bar existed: unlocked when it already got that far
		spUnlocked = bundle.contains( SP_UNLOCKED ) ? bundle.getBoolean( SP_UNLOCKED )
				: sanctuaryDone || coreBeast >= 0 || killedBeast >= 0;
	}
}
