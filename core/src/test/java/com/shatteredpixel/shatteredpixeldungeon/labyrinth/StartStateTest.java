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

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.watabou.utils.Bundle;

import org.junit.jupiter.api.Test;

class StartStateTest {

	@Test
	void freshStateIsAnOrdinaryCharacter() {
		StartState state = new StartState();

		assertTrue( state.classChosen );
		assertFalse( state.sanctuaryDone );
		assertEquals( -1, state.killedBeast );
		assertEquals( -1, state.coreBeast );
		assertEquals( "", state.coreAspect );
		assertEquals( -1, state.lastLair );
		assertFalse( state.introShown );
	}

	@Test
	void theIntroFlagSurvivesABundle() {
		StartState state = new StartState();
		state.introShown = true;
		Bundle bundle = new Bundle();
		bundle.put( StartState.KEY, state );

		assertTrue( StartState.load( bundle, false ).introShown );
	}

	@Test
	void aSaveWithoutTheIntroFlagCountsAsAlreadyShown() {
		StartState old = new StartState();
		Bundle bundle = new Bundle();
		old.storeInBundle( bundle );
		bundle.remove( "intro_shown" );
		Bundle parent = new Bundle();
		parent.put( StartState.KEY, bundle );

		assertTrue( StartState.load( parent, false ).introShown );
	}

	@Test
	void aSaveWithNoStartStateAtAllNeverSeesTheIntro() {
		assertTrue( StartState.load( new Bundle(), false ).introShown );
		assertTrue( StartState.load( new Bundle(), true ).introShown );
	}

	@Test
	void everyFieldSurvivesABundle() {
		StartState state = new StartState();
		state.classChosen = false;
		state.sanctuaryDone = true;
		state.killedBeast = 4;
		state.coreBeast = 2;
		state.coreAspect = "charging";
		state.lastLair = 5;
		Bundle bundle = new Bundle();
		bundle.put( StartState.KEY, state );

		StartState loaded = StartState.load( bundle, false );

		assertFalse( loaded.classChosen );
		assertTrue( loaded.sanctuaryDone );
		assertEquals( 4, loaded.killedBeast );
		assertEquals( 2, loaded.coreBeast );
		assertEquals( "charging", loaded.coreAspect );
		assertEquals( 5, loaded.lastLair );
	}

	@Test
	void missingKeyMeansAnOldSaveWithAClass() {
		StartState loaded = StartState.load( new Bundle(), false );

		assertTrue( loaded.classChosen );
		assertFalse( loaded.sanctuaryDone );
		assertEquals( -1, loaded.coreBeast );
	}

	@Test
	void missingKeyWithACoreMeansTheSanctuaryIsDone() {
		StartState loaded = StartState.load( new Bundle(), true );

		assertTrue( loaded.classChosen );
		assertTrue( loaded.sanctuaryDone );
	}

	@Test
	void aSavedStateIgnoresTheCoreArgument() {
		StartState state = new StartState();
		state.sanctuaryDone = false;
		Bundle bundle = new Bundle();
		bundle.put( StartState.KEY, state );

		assertFalse( StartState.load( bundle, true ).sanctuaryDone );
	}

	@Test
	void recordingAKillClosesTheOtherLairsForGood() {
		StartState state = new StartState();

		state.recordKill( 3 );

		assertEquals( 3, state.killedBeast );
		assertFalse( state.sanctuaryDone );
	}

	@Test
	void recordingTheCoreFinishesTheSanctuary() {
		StartState state = new StartState();
		state.recordKill( 3 );

		state.recordCore( 3, "SERPENT_SWAP" );

		assertEquals( 3, state.coreBeast );
		assertEquals( "SERPENT_SWAP", state.coreAspect );
		assertTrue( state.sanctuaryDone );
	}

	@Test
	void resettingTheSanctuaryOpensEveryLairAgain() {
		StartState state = new StartState();
		state.classChosen = false;
		state.recordKill( 2 );
		state.lastLair = 2;

		state.resetSanctuary();

		assertEquals( -1, state.killedBeast );
		assertEquals( -1, state.lastLair );
		assertEquals( -1, state.coreBeast );
		assertFalse( state.sanctuaryDone );
		assertFalse( state.classChosen );
	}

	@Test
	void sacredLairAndKitGrantedSurviveABundleAndStartAtNoneAndFalse() {
		StartState fresh = new StartState();
		assertEquals( -1, fresh.sacredLair );
		assertFalse( fresh.kitGranted );
		fresh.sacredLair = 0;
		fresh.kitGranted = true;
		Bundle bundle = new Bundle();
		bundle.put( StartState.KEY, fresh );

		StartState loaded = StartState.load( bundle, false );

		assertEquals( 0, loaded.sacredLair );
		assertTrue( loaded.kitGranted );
	}

	@Test
	void anOldBundleHasNoSacredLairAndNoKit() {
		StartState old = new StartState();
		old.sacredLair = 0;
		old.kitGranted = true;
		Bundle bundle = new Bundle();
		old.storeInBundle( bundle );
		bundle.remove( "sacred_lair" );
		bundle.remove( "kit_granted" );
		Bundle parent = new Bundle();
		parent.put( StartState.KEY, bundle );

		StartState loaded = StartState.load( parent, false );

		assertEquals( -1, loaded.sacredLair );
		assertFalse( loaded.kitGranted );
	}

	@Test
	void theTomeFlagSurvivesABundleAndAResetAndAnOldBundleHasNone() {
		StartState state = new StartState();
		assertFalse( state.tomeGiven );
		state.tomeGiven = true;
		state.resetSanctuary();
		assertTrue( state.tomeGiven, "a reset must not give the Tome twice" );
		Bundle parent = new Bundle();
		parent.put( StartState.KEY, state );
		assertTrue( StartState.load( parent, false ).tomeGiven );
		Bundle bundle = new Bundle();
		state.storeInBundle( bundle );
		bundle.remove( "tome_given" );
		Bundle old = new Bundle();
		old.put( StartState.KEY, bundle );
		assertFalse( StartState.load( old, false ).tomeGiven );
	}

	@Test
	void resettingTheSanctuaryKeepsTheKitAndTheClass() {
		StartState state = new StartState();
		state.classChosen = false;
		state.kitGranted = true;

		state.resetSanctuary();

		assertTrue( state.kitGranted );
		assertFalse( state.classChosen );
	}

	@Test
	void recordKillUnlocksSoulPower() {
		StartState state = new StartState();
		assertFalse( state.spUnlocked );

		state.recordKill( 2 );

		assertTrue( state.spUnlocked );
	}

	@Test
	void sanctuaryResetKeepsSoulPowerUnlocked() {
		StartState state = new StartState();
		state.recordKill( 0 );

		state.resetSanctuary();

		assertTrue( state.spUnlocked );
	}

	@Test
	void soulPowerUnlockSurvivesSaveAndLoad() {
		StartState state = new StartState();
		state.spUnlocked = true;
		Bundle parent = new Bundle();
		parent.put( StartState.KEY, state );

		assertTrue( StartState.load( parent, false ).spUnlocked );

		state.spUnlocked = false;
		Bundle other = new Bundle();
		other.put( StartState.KEY, state );
		assertFalse( StartState.load( other, true ).spUnlocked );
	}

	@Test
	void oldBundleWithCoreOrKillLoadsUnlocked() {
		assertTrue( loadOld( true, -1, -1 ).spUnlocked );
		assertTrue( loadOld( false, 1, -1 ).spUnlocked );
		assertTrue( loadOld( false, -1, 3 ).spUnlocked );
	}

	@Test
	void oldBundleWithoutProgressStaysLocked() {
		assertFalse( loadOld( false, -1, -1 ).spUnlocked );
	}

	@Test
	void loadWithoutKeyUnlocksOnlyWithCore() {
		assertTrue( StartState.load( new Bundle(), true ).spUnlocked );
		assertFalse( StartState.load( new Bundle(), false ).spUnlocked );
	}

	//A saved state from before soul power had a bar: the key is gone from its bundle.
	private static StartState loadOld( boolean done, int core, int killed ) {
		StartState state = new StartState();
		state.sanctuaryDone = done;
		state.coreBeast = core;
		state.killedBeast = killed;
		Bundle bundle = new Bundle();
		state.storeInBundle( bundle );
		bundle.remove( "sp_unlocked" );
		Bundle parent = new Bundle();
		parent.put( StartState.KEY, bundle );
		return StartState.load( parent, false );
	}

	@Test
	void theSaintBeingFreedSurvivesABundleAndAResetFreesNobody() {
		StartState state = new StartState();
		assertFalse( state.saintFreed );
		state.saintFreed = true;
		Bundle bundle = new Bundle();
		bundle.put( StartState.KEY, state );

		assertTrue( StartState.load( bundle, false ).saintFreed );
		assertFalse( StartState.load( new Bundle(), false ).saintFreed );

		state.resetSanctuary();
		assertFalse( state.saintFreed );
	}

	@Test
	void saintFreedOnceAndCudgelGivenSurviveABundle() {
		StartState state = new StartState();
		assertFalse( state.saintFreedOnce );
		assertFalse( state.cudgelGiven );
		state.saintFreedOnce = true;
		state.cudgelGiven = true;
		Bundle bundle = new Bundle();
		bundle.put( StartState.KEY, state );

		StartState loaded = StartState.load( bundle, false );
		assertTrue( loaded.saintFreedOnce );
		assertTrue( loaded.cudgelGiven );
	}

	@Test
	void aSanctuaryResetKeepsSaintFreedOnceAndCudgelGiven() {
		StartState state = new StartState();
		state.saintFreedOnce = true;
		state.cudgelGiven = true;
		state.saintFreed = true;

		state.resetSanctuary();

		assertFalse( state.saintFreed );
		assertTrue( state.saintFreedOnce );
		assertTrue( state.cudgelGiven );
	}

	@Test
	void anOldSaveThatFreedTheSaintCountsAsFreedOnce() {
		Bundle old = new Bundle();
		StartState state = new StartState();
		state.saintFreed = true;
		old.put( StartState.KEY, state );
		old.getBundle( StartState.KEY ).remove( "saint_freed_once" );

		assertTrue( StartState.load( old, false ).saintFreedOnce );
	}

	@Test
	void theBladeOutcomeSurvivesABundleAndAnOldSaveHasNone() {
		StartState state = new StartState();
		assertEquals( BladeBreakRules.NONE, state.bladeOutcome );
		state.bladeOutcome = BladeBreakRules.BROKE;
		Bundle bundle = new Bundle();
		bundle.put( StartState.KEY, state );

		assertEquals( BladeBreakRules.BROKE, StartState.load( bundle, false ).bladeOutcome );
		assertEquals( BladeBreakRules.NONE, StartState.load( new Bundle(), false ).bladeOutcome );
		state.resetSanctuary();
		assertEquals( BladeBreakRules.BROKE, state.bladeOutcome );
	}

	@Test
	void anOldSaveHasNeitherFlag() {
		StartState loaded = StartState.load( new Bundle(), false );
		assertFalse( loaded.saintFreedOnce );
		assertFalse( loaded.cudgelGiven );
	}

	@Test
	void grantLevelSurvivesBundle() {
		StartState state = new StartState();
		assertEquals( 0, state.classGrantLevel, "no grant yet means no offset" );
		state.classGrantLevel = 6;
		Bundle bundle = new Bundle();
		bundle.put( StartState.KEY, state );

		assertEquals( 6, StartState.load( bundle, true ).classGrantLevel );
		assertEquals( 0, StartState.load( new Bundle(), true ).classGrantLevel, "an old save has no offset" );

		state.resetSanctuary();
		assertEquals( 6, state.classGrantLevel, "a Sanctuary reset keeps the class and its level" );
	}
}
