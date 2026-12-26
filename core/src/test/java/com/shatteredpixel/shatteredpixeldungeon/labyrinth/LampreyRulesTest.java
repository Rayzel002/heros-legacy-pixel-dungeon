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

import org.junit.jupiter.api.Test;

class LampreyRulesTest {

	@Test
	void drainIsThree() {
		assertEquals( 3, LampreyRules.DRAIN );
	}

	@Test
	void speedIsHalf() {
		assertEquals( 0.5f, LampreyRules.SPEED );
	}

	@Test
	void aHoldLastsTwoStruggleTurnsSoThreeDrains() {
		assertEquals( 2, LampreyRules.HOLD_TURNS );
	}

	@Test
	void lampreysSwimInOpenWaterNeverOnTheCauseway() {
		assertTrue( LampreyRules.swimsIn( true, true, false ) );
		assertFalse( LampreyRules.swimsIn( true, true, true ), "the causeway is protected" );
		assertFalse( LampreyRules.swimsIn( false, true, false ), "dry land" );
		assertFalse( LampreyRules.swimsIn( true, false, false ), "water that cannot be entered" );
	}

	@Test
	void landDamageAtLeastOne() {
		assertEquals( 1, LampreyRules.landDamage( 1 ) );
		assertEquals( 1, LampreyRules.landDamage( 4 ) );
		assertEquals( 2, LampreyRules.landDamage( 14 ) );
		assertTrue( LampreyRules.landDamage( 0 ) >= 1 );
	}

	@Test
	void latchCooldownIsThree() {
		assertEquals( 3, LampreyRules.LATCH_COOLDOWN );
	}

	@Test
	void aLampreyBiteDoesNoDamage() {
		assertEquals( 0, LampreyRules.biteDamage() );
	}

	@Test
	void aLampreyHealsWhatItDrainedUpToItsMaxHealth() {
		assertEquals( 2, LampreyRules.drainHeal( 2, 5, 14 ) );
		assertEquals( 1, LampreyRules.drainHeal( 2, 13, 14 ) );
		assertEquals( 0, LampreyRules.drainHeal( 2, 14, 14 ) );
		assertEquals( 0, LampreyRules.drainHeal( 0, 5, 14 ) );
		assertEquals( 0, LampreyRules.drainHeal( -3, 5, 14 ) );
	}

	@Test
	void aLampreyLatchesInsteadOfStriking() {
		assertTrue( LampreyRules.latchesInsteadOfStriking() );
		assertEquals( 0, LampreyRules.biteDamage() );
	}

	@Test
	void theLatchIsRunThroughTheDefendersOnHitEffectsAndDoesNoDamage() {
		assertEquals( 0, LampreyRules.latchDamage() );
		assertTrue( LampreyRules.latchProceeds( 0 ), "glyphs ran and left the hit standing" );
		assertTrue( LampreyRules.latchProceeds( 3 ) );
		assertFalse( LampreyRules.latchProceeds( -1 ), "a negative defence result cancels on-hit logic" );
	}

	@Test
	void aHitOnALampreyAddsThirtyFivePercentToTheStruggle() {
		assertEquals( 0.35f, LampreyRules.HIT_BONUS );
	}

	@Test
	void onlyFoodIsBait() {
		assertTrue( LampreyRules.isBait( com.shatteredpixel.shatteredpixeldungeon.items.food.Food.class ) );
		assertTrue( LampreyRules.isBait( com.shatteredpixel.shatteredpixeldungeon.items.food.Pasty.class ) );
		assertTrue( LampreyRules.isBait( com.shatteredpixel.shatteredpixeldungeon.items.food.MysteryMeat.class ) );
		assertTrue( LampreyRules.isBait( com.shatteredpixel.shatteredpixeldungeon.items.food.Berry.class ) );
		assertFalse( LampreyRules.isBait( com.shatteredpixel.shatteredpixeldungeon.items.Gold.class ) );
		assertFalse( LampreyRules.isBait( com.shatteredpixel.shatteredpixeldungeon.items.potions.PotionOfHealing.class ) );
		assertFalse( LampreyRules.isBait( null ) );
	}

	@Test
	void baitCountsWithinSixCellsOfSwimmingOnly() {
		assertEquals( 6, LampreyRules.FOOD_RANGE, "Ray 2026-12-26: more lampreys should swarm the food" );
		assertTrue( LampreyRules.baitInRange( 0 ) );
		assertTrue( LampreyRules.baitInRange( 6 ) );
		assertFalse( LampreyRules.baitInRange( 7 ) );
		assertFalse( LampreyRules.baitInRange( -1 ) );
		assertFalse( LampreyRules.baitInRange( Integer.MAX_VALUE ), "unreachable through the water" );
	}

	@Test
	void theNearestReachableBaitIsChosenFirstOnATie() {
		assertEquals( 1, LampreyRules.nearestBait( new int[]{ 4, 2, 2, 9 } ) );
		assertEquals( -1, LampreyRules.nearestBait( new int[]{ 7, 9, Integer.MAX_VALUE } ) );
		assertEquals( -1, LampreyRules.nearestBait( new int[0] ) );
		assertEquals( 2, LampreyRules.nearestBait( new int[]{ Integer.MAX_VALUE, 7, 3 } ) );
	}

	@Test
	void aHolderOnlyLetsGoForFoodWithinItsOwnTwoStepReach() {
		assertEquals( 2, LampreyRules.HOLDER_REACH );
		assertTrue( LampreyRules.HOLDER_REACH < LampreyRules.LURE_RADIUS, "the swarm radius must not free the hero from afar" );
		assertTrue( LampreyRules.holderLetsGoFor( 0 ) );
		assertTrue( LampreyRules.holderLetsGoFor( 2 ) );
		assertFalse( LampreyRules.holderLetsGoFor( 3 ), "food lured the swarm, but this holder keeps its grip" );
		assertFalse( LampreyRules.holderLetsGoFor( Integer.MAX_VALUE ) );
		assertFalse( LampreyRules.holderLetsGoFor( -1 ) );
	}

	@Test
	void aHolderKeepsItsHoldOneMoreTurnBeforeLettingGoForFood() {
		assertEquals( 2, LampreyRules.RELEASE_TURNS );
		int left = LampreyRules.letGoTick( 0 ); //first turn it notices the food: still holds
		assertEquals( 1, left );
		assertFalse( LampreyRules.letsGoNow( left ), "not on the turn the food lands" );
		left = LampreyRules.letGoTick( left ); //second turn: lets go
		assertEquals( 0, left );
		assertTrue( LampreyRules.letsGoNow( left ) );
	}

	@Test
	void aLampreyEatsAtOrBesideTheFood() {
		assertTrue( LampreyRules.eatsFrom( 0 ), "on the food" );
		assertTrue( LampreyRules.eatsFrom( 1 ), "beside it, so two or three can share a meal" );
		assertFalse( LampreyRules.eatsFrom( 2 ) );
		assertFalse( LampreyRules.eatsFrom( -1 ) );
	}

	@Test
	void theFoodStaysUntilTheMealEndsAndAMealStopsWhenTheFoodIsGone() {
		assertEquals( 6, LampreyRules.MEAL_TURNS );
		assertTrue( LampreyRules.mealGoesOn( 3, true ) );
		assertFalse( LampreyRules.mealGoesOn( 3, false ), "another lamprey finished it" );
		assertFalse( LampreyRules.mealGoesOn( 0, true ) );
		assertFalse( LampreyRules.finishesMeal( 2 ) );
		assertTrue( LampreyRules.finishesMeal( 1 ), "the last turn of the meal takes the item" );
	}

	@Test
	void foodMakesALampreyLetGoOnlyWhileItHoldsAndFoodIsInReach() {
		assertTrue( LampreyRules.releasesHold( true, true ) );
		assertFalse( LampreyRules.releasesHold( true, false ) );
		assertFalse( LampreyRules.releasesHold( false, true ) );
	}

	@Test
	void aPinnedOrStunnedLampreyDoesNotGoForFood() {
		assertTrue( LampreyRules.seeksFood( false, false ) );
		assertFalse( LampreyRules.seeksFood( true, false ), "pinned by the hero's hold" );
		assertFalse( LampreyRules.seeksFood( false, true ), "paralysed" );
	}

	@Test
	void aLampreyNeverLatchesAHeroOnSafeGroundIslandOrCauseway() {
		assertTrue( LampreyRules.latchAllowed( false ) );
		assertFalse( LampreyRules.latchAllowed( true ) );
	}

	@Test
	void theBroodLurkTwoCellsFromThePath() {
		assertEquals( 2, LampreyRules.LURK_RADIUS );
	}

	@Test
	void aLairLampreyNeverEntersHerRoomOrTheCauseway() {
		assertFalse( LampreyRules.forbiddenCell( false, false ) );
		assertTrue( LampreyRules.forbiddenCell( true, false ), "the causeway" );
		assertTrue( LampreyRules.forbiddenCell( false, true ), "the Mother's pond" );
		assertFalse( LampreyRules.swimsIn( true, true, LampreyRules.forbiddenCell( false, true ) ) );
	}

	@Test
	void aDrunkPurityKillsEveryLampreyThatHeldTheHeroAtTheLastLookOrNow() {
		assertEquals( java.util.Arrays.asList( 3, 5 ), LampreyRules.drinkVictims( java.util.Arrays.asList( 3 ), java.util.Arrays.asList( 5 ) ) );
		assertEquals( java.util.Arrays.asList( 3 ), LampreyRules.drinkVictims( java.util.Arrays.asList( 3 ), java.util.Arrays.asList( 3 ) ), "no duplicates" );
		assertEquals( java.util.Arrays.asList( 7 ), LampreyRules.drinkVictims( java.util.Collections.<Integer>emptyList(), java.util.Arrays.asList( 7 ) ) );
		assertTrue( LampreyRules.drinkVictims( java.util.Collections.<Integer>emptyList(), java.util.Collections.<Integer>emptyList() ).isEmpty(),
				"never held: lives" );
	}

	@Test
	void aThrownMealOnlyLuresWhenItLandsInWater() {
		assertTrue( LampreyRules.lureLands( true ) );
		assertFalse( LampreyRules.lureLands( false ), "dry shore or causeway: no lure, so no free hold-break" );
	}

	@Test
	void aThrownPurityKillsAHolderInsideTheShatterRadius() {
		assertTrue( LampreyRules.thrownKills( true, 0 ), "in the splash cell" );
		assertTrue( LampreyRules.thrownKills( true, 3 ), "on the edge of the radius" );
		assertFalse( LampreyRules.thrownKills( false, 1 ), "a free lamprey is not a holder" );
		assertFalse( LampreyRules.thrownKills( true, Integer.MAX_VALUE ), "outside the distance map" );
		assertFalse( LampreyRules.thrownKills( true, -1 ), "no distance at all" );
	}

	@Test
	void aThrownMealPullsEveryFreeLampreyWithinSixSwimmingSteps() {
		assertEquals( 6, LampreyRules.LURE_RADIUS );
		assertTrue( LampreyRules.lured( 0, false, false ) );
		assertTrue( LampreyRules.lured( 6, false, false ) );
		assertFalse( LampreyRules.lured( 7, false, false ), "too far" );
		assertFalse( LampreyRules.lured( Integer.MAX_VALUE, false, false ), "sealed off: no way there" );
		assertFalse( LampreyRules.lured( 2, true, false ), "a pinned lamprey stays put" );
		assertFalse( LampreyRules.lured( 2, false, true ), "a paralysed one cannot move" );
	}

	@Test
	void aHolderInRangeOfThrownFoodLetsGoAndDoesNotRelatchWhileLured() {
		//holder, food 2 swimming steps away: it lets go (after RELEASE_TURNS), and it may not latch again while the lure
		//lasts; food 3 steps away lures it but leaves its hold alone
		assertTrue( LampreyRules.releasesHold( true, LampreyRules.holderLetsGoFor( 2 ) ) );
		assertFalse( LampreyRules.releasesHold( true, LampreyRules.holderLetsGoFor( 3 ) ), "outside its own reach" );
		assertFalse( LampreyRules.mayLatch( 0, LampreyRules.LURE_TURNS ), "lured: no latch even with the cooldown spent" );
		assertFalse( LampreyRules.mayLatch( 2, 0 ), "cooldown still running" );
		assertTrue( LampreyRules.mayLatch( 0, 0 ) );
	}

	@Test
	void aLuredLampreyIgnoresItsLurkingForAWhile() {
		assertTrue( LampreyRules.LURE_TURNS > 0 );
	}
}
