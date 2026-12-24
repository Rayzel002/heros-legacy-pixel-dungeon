package com.shatteredpixel.shatteredpixeldungeon.labyrinth;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

public class DyingBarbarianRulesTest {

	@Test
	public void firstTalkGivesAndDies() {
		assertEquals( DyingBarbarianRules.Reply.LAST_WORDS, DyingBarbarianRules.reply( false ) );
		assertTrue( DyingBarbarianRules.givesPotion( false ) );
		assertTrue( DyingBarbarianRules.diesAfter( false ) );
	}

	@Test
	public void afterGivingHeIsOnlyABody() {
		assertEquals( DyingBarbarianRules.Reply.BODY, DyingBarbarianRules.reply( true ) );
		assertFalse( DyingBarbarianRules.givesPotion( true ) );
		assertFalse( DyingBarbarianRules.diesAfter( true ) );
	}

	@Test
	public void bodyCountsAsPresentSoTheQuarryDoesNotTopHimUpAgain() {
		//the body stays in the mob list, so the top-up sees him present
		assertFalse( SanctuaryRules.needsBarbarian( 0, true ) );
	}
}
