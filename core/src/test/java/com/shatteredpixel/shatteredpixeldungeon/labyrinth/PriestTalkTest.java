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

import com.shatteredpixel.shatteredpixeldungeon.labyrinth.PriestTalk.Stage;

import org.junit.jupiter.api.Test;

import java.util.List;

//What the lair priest says follows the fight (before, slain, freed), one short page per talk.
class PriestTalkTest {

	@Test
	void theStageFollowsTheFight() {
		assertEquals( Stage.BEFORE, PriestTalk.stage( false, false ) );
		assertEquals( Stage.SLAIN, PriestTalk.stage( true, false ) );
		assertEquals( Stage.FREED, PriestTalk.stage( true, true ) );
		assertEquals( Stage.FREED, PriestTalk.stage( false, true ) );
	}

	@Test
	void beforeTheKillHeExplainsTheFightInFivePages() {
		assertEquals( 5, PriestTalk.pageCount( Stage.BEFORE ) );
		for (int page = 0; page < 5; page++) {
			assertEquals( "line_" + ( page + 1 ), PriestTalk.key( Stage.BEFORE, page, BladeBreakRules.NONE ) );
		}
	}

	@Test
	void afterTheKillHeSendsTheHeroToTheScroll() {
		assertEquals( 1, PriestTalk.pageCount( Stage.SLAIN ) );
		assertEquals( "line_slain", PriestTalk.key( Stage.SLAIN, 0, BladeBreakRules.NONE ) );
	}

	@Test
	void afterTheFreeingHeSendsTheHeroToTheChurch() {
		assertEquals( 1, PriestTalk.pageCount( Stage.FREED ) );
		assertEquals( "line_freed", PriestTalk.key( Stage.FREED, 0, BladeBreakRules.NONE ) );
	}

	@Test
	void anUnarmedHeroHearsTheBladeIsGone() {
		assertEquals( "line_freed_unarmed", PriestTalk.key( Stage.FREED, 0, BladeBreakRules.BROKE ) );
	}

	@Test
	void aSparedBladeHearsTheRunesHeld() {
		assertEquals( "line_freed_spared", PriestTalk.key( Stage.FREED, 0, BladeBreakRules.SPARED ) );
	}

	@Test
	void theBeforeStageIsOneTalkOfFivePagesStartingAtPageOne() {
		List<List<String>> pages = PriestTalk.pages( Stage.BEFORE, false, BladeBreakRules.NONE );
		assertEquals( 5, pages.size() );
		assertEquals( List.of( "line_1" ), pages.get( 0 ) );
		assertEquals( List.of( "line_5" ), pages.get( 4 ) );
	}

	@Test
	void theGiftTextJoinsPageOneOnly() {
		List<List<String>> pages = PriestTalk.pages( Stage.BEFORE, true, BladeBreakRules.NONE );
		assertEquals( 5, pages.size() );
		assertEquals( List.of( "line_gift", "line_1" ), pages.get( 0 ) );
		assertEquals( List.of( "line_2" ), pages.get( 1 ) );
	}

	@Test
	void theLaterStagesAreOnePageEach() {
		assertEquals( List.of( List.of( "line_slain" ) ), PriestTalk.pages( Stage.SLAIN, false, BladeBreakRules.NONE ) );
		assertEquals( List.of( List.of( "line_freed_unarmed" ) ), PriestTalk.pages( Stage.FREED, false, BladeBreakRules.BROKE ) );
		assertEquals( List.of( List.of( "line_freed_spared" ) ), PriestTalk.pages( Stage.FREED, false, BladeBreakRules.SPARED ) );
	}

	@Test
	void talkingAgainReplaysTheSameSequenceFromPageOne() {
		assertEquals( PriestTalk.pages( Stage.BEFORE, false, BladeBreakRules.NONE ),
				PriestTalk.pages( Stage.BEFORE, false, BladeBreakRules.NONE ) );
	}

	@Test
	void aNewStageRaisesTheTalkBubble() {
		assertTrue( PriestTalk.alert( false, Stage.BEFORE, 5, Stage.SLAIN ) );
		assertTrue( PriestTalk.alert( false, Stage.SLAIN, 1, Stage.FREED ) );
	}

	@Test
	void unheardPagesKeepTheBubbleUp() {
		assertTrue( PriestTalk.alert( false, Stage.BEFORE, 0, Stage.BEFORE ) );
		assertTrue( PriestTalk.alert( false, Stage.BEFORE, 4, Stage.BEFORE ) );
	}

	@Test
	void aHeardStageKeepsTheBubbleDownUnlessABottleIsOwed() {
		assertFalse( PriestTalk.alert( false, Stage.BEFORE, 5, Stage.BEFORE ) );
		assertFalse( PriestTalk.alert( false, Stage.FREED, 1, Stage.FREED ) );
		assertTrue( PriestTalk.alert( true, Stage.BEFORE, 5, Stage.BEFORE ) );
	}
}
