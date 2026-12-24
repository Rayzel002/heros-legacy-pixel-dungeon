package com.shatteredpixel.shatteredpixeldungeon.labyrinth;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class NpcAlertRulesTest {

	@Test
	void theBarbarianCallsUntilHeHasGiven() {
		assertTrue( NpcAlertRules.barbarian( false ) );
		assertFalse( NpcAlertRules.barbarian( true ) );
	}

	@Test
	void theKeeperCallsOnTheFirstVisit() {
		assertTrue( NpcAlertRules.keeper( false, false, false ) );
	}

	@Test
	void theKeeperIsQuietAfterTheFirstTalkWhileThereIsNoCore() {
		assertFalse( NpcAlertRules.keeper( true, false, false ) );
	}

	@Test
	void theKeeperCallsWhenTheCoreIsSetAndTheClassIsNotTaught() {
		assertTrue( NpcAlertRules.keeper( true, true, false ) );
	}

	@Test
	void theKeeperIsQuietOnceTheClassIsTaught() {
		assertFalse( NpcAlertRules.keeper( true, true, true ) );
	}

	@Test
	void theMentorCallsForAStepHeHasNotTold() {
		assertTrue( NpcAlertRules.mentor( 0, -1 ) );
		assertTrue( NpcAlertRules.mentor( 3, 2 ) );
		assertTrue( NpcAlertRules.mentor( 5, 1 ) );
	}

	@Test
	void theMentorIsQuietForAStepHeHasTold() {
		assertFalse( NpcAlertRules.mentor( 3, 3 ) );
		assertFalse( NpcAlertRules.mentor( GuideRules.DONE, GuideRules.DONE ) );
	}

	@Test
	void theMentorIgnoresAToldStepAheadOfTheCurrentOne() {
		assertFalse( NpcAlertRules.mentor( 2, 4 ) );
	}

	@Test
	void theClerkCallsOnlyWhenHeOffersAClass() {
		assertTrue( NpcAlertRules.clerk( true ) );
		assertFalse( NpcAlertRules.clerk( false ) );
	}
}
