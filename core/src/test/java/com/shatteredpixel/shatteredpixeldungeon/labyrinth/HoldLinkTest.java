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

class HoldLinkTest {

	private static HoldLink link() {
		return new HoldLink( 7, 1, true );
	}

	@Test
	void healingIsTrackedOnTheLinkAndSaved() {
		HoldLink link = link();
		link.addHealed( 2 );
		link.addHealed( 1 );
		assertEquals( 3, link.healed() );
		Bundle bundle = new Bundle();
		link.writeTo( bundle );
		HoldLink loaded = new HoldLink();
		loaded.readFrom( bundle );
		assertEquals( 3, loaded.healed() );
	}

	@Test
	void savesWithoutHealedReadZero() {
		HoldLink loaded = new HoldLink();
		loaded.readFrom( new Bundle() );
		assertEquals( 0, loaded.healed() );
	}

	@Test
	void dragStepsAddTheDragBonusToTheNextStruggle() {
		HoldLink link = link();
		link.tick( 0.99f, 10, 10, false );
		link.addBonus( HoldRules.DRAG_BONUS );
		link.addBonus( HoldRules.DRAG_BONUS );
		assertTrue( link.tick( 0.70f, 10, 10, false ), "0.10 + 0.20 + 0.05 + 0.40 beats 0.70" );
	}

	@Test
	void noStruggleOnFirstTurn() {
		HoldLink link = link();
		assertFalse( link.tick( 0f, 10, 10, false ) );
		assertEquals( 1, link.turns() );
	}

	@Test
	void breaksWhenRollBelowChance() {
		HoldLink link = link();
		link.tick( 0.99f, 10, 10, false );
		//chance after one turn is 0.35
		assertTrue( link.tick( 0.30f, 10, 10, false ) );
	}

	@Test
	void holdsWhenRollAbove() {
		HoldLink link = link();
		link.tick( 0.99f, 10, 10, false );
		assertFalse( link.tick( 0.40f, 10, 10, false ) );
	}

	@Test
	void autoBreaksAtMaxTurns() {
		HoldLink link = link();
		for (int i = 0; i < HoldRules.MAX_TURNS; i++) {
			assertFalse( link.tick( 0.99f, 10, 10, true ), "tick " + i );
		}
		assertTrue( link.tick( 0.99f, 10, 10, true ) );
	}

	@Test
	void hitBonusUsedOnceThenCleared() {
		HoldLink with = link();
		with.tick( 0.99f, 10, 10, false );
		with.addBonus( HoldRules.HIT_BONUS );
		assertTrue( with.tick( 0.50f, 10, 10, false ), "0.35 + 0.20 beats 0.50" );

		HoldLink once = link();
		once.tick( 0.99f, 10, 10, false );
		once.addBonus( HoldRules.HIT_BONUS );
		assertFalse( once.tick( 0.90f, 10, 10, false ) );
		//turn 2 chance is 0.40; a lingering bonus would make it 0.60
		assertFalse( once.tick( 0.50f, 10, 10, false ) );
	}

	@Test
	void bonusSurvivesTheFirstTurnWhichHasNoRoll() {
		HoldLink link = link();
		link.addBonus( HoldRules.HIT_BONUS );
		assertFalse( link.tick( 0f, 10, 10, false ) );
		assertTrue( link.tick( 0.50f, 10, 10, false ) );
	}

	@Test
	void bundleRoundTrip() {
		HoldLink link = new HoldLink( 42, 2, false );
		link.tick( 0.99f, 10, 10, false );
		link.addBonus( 0.2f );
		Bundle bundle = new Bundle();
		link.writeTo( bundle );

		HoldLink loaded = new HoldLink();
		loaded.readFrom( bundle );
		assertEquals( 42, loaded.holderId() );
		assertEquals( 2, loaded.drain() );
		assertFalse( loaded.throwable() );
		assertEquals( 1, loaded.turns() );
		assertEquals( 0.2f, loaded.bonus(), 0.0001f );
	}

	@Test
	void originRoundTripsAndIsNullWhenAbsent() {
		HoldLink link = new HoldLink( 1, 2, true );
		assertEquals( null, link.origin() );
		link.setOrigin( EssenceActive.PINCER );
		Bundle bundle = new Bundle();
		link.writeTo( bundle );
		HoldLink loaded = new HoldLink();
		loaded.readFrom( bundle );
		assertEquals( EssenceActive.PINCER, loaded.origin() );
		HoldLink old = new HoldLink();
		old.readFrom( new Bundle() );
		assertEquals( null, old.origin() );
	}

	@Test
	void missingHolderReadsMinusOne() {
		HoldLink loaded = new HoldLink();
		loaded.readFrom( new Bundle() );
		assertEquals( -1, loaded.holderId() );
		assertEquals( 0, loaded.drain() );
		assertEquals( 0, loaded.turns() );
	}

	@Test
	void heroHoldsKeepFiveTurns() {
		assertEquals( 5, link().maxTurns() );
		assertEquals( HoldRules.MAX_TURNS, new HoldLink().maxTurns() );
	}

	@Test
	void lampreyHoldDrainsAtMostThreeTimes() {
		HoldLink link = HoldLink.capped( 7, 3, LampreyRules.HOLD_TURNS );
		int drains = 0;
		boolean over = false;
		while (!over) {
			//the hold drains once each turn it acts, then ticks; a roll of 0.99 never breaks free
			drains++;
			over = link.tick( 0.99f, 10, 10, false );
			assertTrue( drains <= 10, "never ends" );
		}
		assertEquals( 3, drains );
		assertEquals( 3, link.damage() );
	}

	@Test
	void maxTurnsRoundTripAndOldSave() {
		HoldLink capped = HoldLink.capped( 7, 3, 2 );
		Bundle bundle = new Bundle();
		capped.writeTo( bundle );
		assertTrue( bundle.contains( "hold_max" ) );
		HoldLink loaded = new HoldLink();
		loaded.readFrom( bundle );
		assertEquals( 2, loaded.maxTurns() );
		HoldLink old = new HoldLink();
		old.readFrom( new Bundle() );
		assertEquals( HoldRules.MAX_TURNS, old.maxTurns(), "a save without hold_max keeps the old limit" );
		Bundle plain = new Bundle();
		link().writeTo( plain );
		assertFalse( plain.contains( "hold_max" ), "a plain hold writes nothing new" );
	}

	@Test
	void lampreyHoldsLetAHitAddThirtyFivePercentOthersTwenty() {
		assertEquals( 0.35f, HoldLink.capped( 7, 3, 2 ).hitBonus() );
		assertEquals( HoldRules.HIT_BONUS, link().hitBonus() );
		assertEquals( HoldRules.HIT_BONUS, HoldLink.crush( 7 ).hitBonus() );
	}

	@Test
	void hitBonusRoundTripsAndOldSavesKeepTheUsualOne() {
		HoldLink capped = HoldLink.capped( 7, 3, 2 );
		Bundle bundle = new Bundle();
		capped.writeTo( bundle );
		HoldLink loaded = new HoldLink();
		loaded.readFrom( bundle );
		assertEquals( 0.35f, loaded.hitBonus() );
		HoldLink old = new HoldLink();
		old.readFrom( new Bundle() );
		assertEquals( HoldRules.HIT_BONUS, old.hitBonus() );
	}

	@Test
	void nextBreakChanceIsZeroOnTheGrabTurnThenFollowsTheStruggle() {
		HoldLink link = link();
		assertEquals( 0f, link.nextBreakChance( 10, 10, false ), "the first turn never breaks" );
		link.tick( 0.99f, 10, 10, false );
		assertEquals( HoldRules.breakChance( 10, 10, 1, 0f, false ), link.nextBreakChance( 10, 10, false ) );
		link.addBonus( 0.35f );
		assertEquals( HoldRules.breakChance( 10, 10, 1, 0.35f, false ), link.nextBreakChance( 10, 10, false ) );
		assertEquals( HoldRules.breakChance( 10, 10, 1, 0.35f, true ), link.nextBreakChance( 10, 10, true ) );
	}

	@Test
	void nextBreakChanceIsCertainOnceTheHoldHasRunItsCourse() {
		HoldLink link = HoldLink.capped( 7, 3, 2 );
		link.tick( 0.99f, 10, 10, false );
		link.tick( 0.99f, 10, 10, false );
		assertEquals( 1f, link.nextBreakChance( 10, 10, false ) );
	}

	@Test
	void drainCanBeRaisedMidHold() {
		HoldLink link = HoldLink.capped( 7, 2, 2 );
		assertEquals( 2, link.damage() );
		link.setDrain( 4 );
		assertEquals( 4, link.drain() );
		assertEquals( 4, link.damage() );
		link.setDrain( -3 );
		assertEquals( 0, link.drain(), "never negative" );
	}
}
