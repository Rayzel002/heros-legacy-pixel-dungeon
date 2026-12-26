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

//The Warrior's class trait and the subclass path names (power-plan-v3).
class WarriorRulesTest {

	@Test
	void warriorAlwaysBuildsMomentum() {
		assertTrue( WarriorRules.classMomentum( true, true ) );
	}

	@Test
	void classlessHeroGetsNoTrait() {
		//a hero who has not chosen yet carries a placeholder class and must not count
		assertFalse( WarriorRules.classMomentum( false, true ) );
		assertFalse( WarriorRules.classMomentum( false, false ) );
	}

	@Test
	void otherClassFallsBackToEssences() {
		assertFalse( WarriorRules.classMomentum( true, false ) );
		assertFalse( WarriorRules.buildsMomentum( false, false ) );
		assertTrue( WarriorRules.buildsMomentum( false, true ) );
		assertTrue( WarriorRules.buildsMomentum( true, false ) );
		assertTrue( WarriorRules.buildsMomentum( true, true ) );
	}

	@Test
	void pathOfKnownAndUnknownNames() {
		assertEquals( WarriorRules.WarriorPath.RAM, WarriorRules.pathOf( "RAM_TIMING" ) );
		assertEquals( WarriorRules.WarriorPath.BARBARIAN, WarriorRules.pathOf( "BARBARIAN_HIDE" ) );
		assertEquals( WarriorRules.WarriorPath.NONE, WarriorRules.pathOf( "NONE" ) );
		assertEquals( WarriorRules.WarriorPath.NONE, WarriorRules.pathOf( "BERSERKER" ) );
		assertEquals( WarriorRules.WarriorPath.NONE, WarriorRules.pathOf( "" ) );
		assertEquals( WarriorRules.WarriorPath.NONE, WarriorRules.pathOf( null ) );
	}

	@Test
	void noHideBonusBelowThree() {
		for (int momentum : new int[]{ -1, 0, 1, 2 }) {
			WarriorRules.Strike strike = WarriorRules.strike( 10, momentum, 3, WarriorRules.WarriorPath.NONE, 0, true );
			assertEquals( 10, strike.damage, "momentum " + momentum );
			assertEquals( 0, strike.bonus, "momentum " + momentum );
		}
	}

	@Test
	void hideBonusOnePerPointFromThree() {
		assertEquals( 13, WarriorRules.strike( 10, 3, 3, WarriorRules.WarriorPath.NONE, 0, true ).damage );
		assertEquals( 14, WarriorRules.strike( 10, 4, 3, WarriorRules.WarriorPath.NONE, 0, true ).damage );
		assertEquals( 15, WarriorRules.strike( 10, 5, 3, WarriorRules.WarriorPath.NONE, 0, true ).damage );
		assertEquals( 5, WarriorRules.strike( 10, 5, 3, WarriorRules.WarriorPath.NONE, 0, true ).bonus );
		assertEquals( 15, WarriorRules.strike( 10, 9, 3, WarriorRules.WarriorPath.NONE, 0, true ).damage, "momentum never counts past its cap of 5" );
	}

	@Test
	void bonusOnlyOnFirstHit() {
		WarriorRules.Strike later = WarriorRules.strike( 10, 5, 3, WarriorRules.WarriorPath.NONE, 0, false );
		assertEquals( 10, later.damage );
		assertEquals( 0, later.bonus );
	}

	@Test
	void perfectOnlyAtExactlyFive() {
		for (int momentum : new int[]{ 0, 3, 4 }) {
			assertFalse( WarriorRules.strike( 10, momentum, 3, WarriorRules.WarriorPath.RAM, 0, true ).perfect, "momentum " + momentum );
		}
		assertTrue( WarriorRules.strike( 10, 5, 3, WarriorRules.WarriorPath.RAM, 0, true ).perfect );
		assertTrue( WarriorRules.inPerfectWindow( WarriorRules.WarriorPath.RAM, 5, 0 ) );
		assertFalse( WarriorRules.inPerfectWindow( WarriorRules.WarriorPath.RAM, 4, 0 ) );
	}

	@Test
	void perfectMultipliesAfterHideBonus() {
		//10 base + 5 from momentum = 15, then x1.5 rounded half up = 23
		WarriorRules.Strike strike = WarriorRules.strike( 10, 5, 3, WarriorRules.WarriorPath.RAM, 0, true );
		assertEquals( 23, strike.damage );
		assertEquals( 5, strike.bonus );
		assertEquals( 15, WarriorRules.strike( 5, 5, 3, WarriorRules.WarriorPath.RAM, 0, true ).damage, "5 + 5 = 10, x1.5 = 15" );
		assertEquals( 11, WarriorRules.strike( 2, 5, 3, WarriorRules.WarriorPath.RAM, 0, true ).damage, "2 + 5 = 7, x1.5 = 10.5 rounds up" );
	}

	@Test
	void perfectRefundsFullCost() {
		assertEquals( 3, WarriorRules.strike( 10, 5, 3, WarriorRules.WarriorPath.RAM, 0, true ).refund );
		assertEquals( 2, WarriorRules.strike( 10, 5, 2, WarriorRules.WarriorPath.RAM, 0, true ).refund );
		assertEquals( 0, WarriorRules.strike( 10, 4, 3, WarriorRules.WarriorPath.RAM, 0, true ).refund );
		assertEquals( 0, WarriorRules.strike( 10, 5, -1, WarriorRules.WarriorPath.RAM, 0, true ).refund );
	}

	@Test
	void noPerfectOffRamPath() {
		for (WarriorRules.WarriorPath path : new WarriorRules.WarriorPath[]{ WarriorRules.WarriorPath.NONE, WarriorRules.WarriorPath.BARBARIAN }) {
			WarriorRules.Strike strike = WarriorRules.strike( 10, 5, 3, path, 0, true );
			assertFalse( strike.perfect, path.name() );
			assertEquals( 15, strike.damage, path.name() );
			assertEquals( 0, strike.refund, path.name() );
			assertFalse( WarriorRules.inPerfectWindow( path, 5, 0 ), path.name() );
		}
	}

	@Test
	void noPerfectWhenNothingLanded() {
		//only the first landed hit of an active counts: a later hit is neither perfect nor refunded
		WarriorRules.Strike later = WarriorRules.strike( 10, 5, 3, WarriorRules.WarriorPath.RAM, 0, false );
		assertFalse( later.perfect );
		assertEquals( 10, later.damage );
		assertEquals( 0, later.refund );
	}

	@Test
	void stageAtTenAndThirteen() {
		assertEquals( 0, WarriorRules.stage( -1 ) );
		assertEquals( 0, WarriorRules.stage( 1 ) );
		assertEquals( 0, WarriorRules.stage( 9 ) );
		assertEquals( 1, WarriorRules.stage( 10 ) );
		assertEquals( 1, WarriorRules.stage( 12 ) );
		assertEquals( 2, WarriorRules.stage( 13 ) );
		assertEquals( 2, WarriorRules.stage( 30 ) );
	}

	@Test
	void windowFourAtStageOne() {
		assertEquals( 5, WarriorRules.perfectWindowLow( 0 ) );
		assertEquals( 4, WarriorRules.perfectWindowLow( 1 ) );
		assertEquals( 4, WarriorRules.perfectWindowLow( 2 ) );
		assertFalse( WarriorRules.inPerfectWindow( WarriorRules.WarriorPath.RAM, 4, 0 ) );
		assertTrue( WarriorRules.inPerfectWindow( WarriorRules.WarriorPath.RAM, 4, 1 ) );
		assertTrue( WarriorRules.inPerfectWindow( WarriorRules.WarriorPath.RAM, 5, 1 ) );
		assertFalse( WarriorRules.inPerfectWindow( WarriorRules.WarriorPath.RAM, 3, 1 ) );
		//4 momentum: 10 + 4 = 14, x1.5 = 21
		WarriorRules.Strike strike = WarriorRules.strike( 10, 4, 3, WarriorRules.WarriorPath.RAM, 1, true );
		assertTrue( strike.perfect );
		assertEquals( 21, strike.damage );
		assertEquals( 3, strike.refund );
	}

	@Test
	void staggerOnlyAtStageTwo() {
		assertFalse( WarriorRules.strike( 10, 5, 3, WarriorRules.WarriorPath.RAM, 0, true ).stagger );
		assertFalse( WarriorRules.strike( 10, 5, 3, WarriorRules.WarriorPath.RAM, 1, true ).stagger );
		assertTrue( WarriorRules.strike( 10, 5, 3, WarriorRules.WarriorPath.RAM, 2, true ).stagger );
		assertFalse( WarriorRules.strike( 10, 3, 3, WarriorRules.WarriorPath.RAM, 2, true ).stagger, "only a perfect hit staggers" );
		assertFalse( WarriorRules.strike( 10, 5, 3, WarriorRules.WarriorPath.NONE, 2, true ).stagger );
	}

	@Test
	void giantStepOnlyFromStageOne() {
		assertFalse( WarriorRules.givesGiantStep( WarriorRules.WarriorPath.BARBARIAN, 0, true ) );
		assertTrue( WarriorRules.givesGiantStep( WarriorRules.WarriorPath.BARBARIAN, 1, true ) );
		assertTrue( WarriorRules.givesGiantStep( WarriorRules.WarriorPath.BARBARIAN, 2, true ) );
		assertFalse( WarriorRules.givesGiantStep( WarriorRules.WarriorPath.BARBARIAN, 1, false ) );
		assertFalse( WarriorRules.givesGiantStep( WarriorRules.WarriorPath.RAM, 1, true ) );
	}

	@Test
	void spellCapAccountsForResist() {
		//the cap is a quarter of max HP on what finally lands; the raw hit is limited so halving still fits
		assertEquals( 10, WarriorRules.spellLimit( WarriorRules.WarriorPath.BARBARIAN, 20, 0.5f, 2 ) );
		assertEquals( 5, WarriorRules.spellLimit( WarriorRules.WarriorPath.BARBARIAN, 20, 1f, 2 ) );
		assertEquals( 50, WarriorRules.spellLimit( WarriorRules.WarriorPath.BARBARIAN, 100, 0.5f, 2 ) );
		assertEquals( Integer.MAX_VALUE, WarriorRules.spellLimit( WarriorRules.WarriorPath.BARBARIAN, 20, 0.5f, 1 ), "no cap before the second milestone" );
		assertEquals( Integer.MAX_VALUE, WarriorRules.spellLimit( WarriorRules.WarriorPath.BARBARIAN, 20, 0f, 2 ), "an immune hero needs no cap" );
		assertEquals( 2, WarriorRules.spellLimit( WarriorRules.WarriorPath.BARBARIAN, 2, 0.5f, 2 ), "the cap is at least 1" );
		assertEquals( Integer.MAX_VALUE, WarriorRules.spellLimit( WarriorRules.WarriorPath.RAM, 20, 0.5f, 2 ), "the cap is the Barbarian's" );
		assertEquals( Integer.MAX_VALUE, WarriorRules.spellLimit( WarriorRules.WarriorPath.NONE, 20, 0.5f, 2 ) );
	}

	@Test
	void hardensOnlyOnMagicWithBarbarian() {
		assertTrue( WarriorRules.hardens( WarriorRules.WarriorPath.BARBARIAN, true ) );
		assertFalse( WarriorRules.hardens( WarriorRules.WarriorPath.BARBARIAN, false ) );
		assertFalse( WarriorRules.hardens( WarriorRules.WarriorPath.RAM, true ) );
		assertFalse( WarriorRules.hardens( WarriorRules.WarriorPath.NONE, true ) );
	}

	@Test
	void hardenRefreshesNotStacks() {
		//a new magic hit sets the time back to 3 turns (never shorter than what is left), the armour stays 2
		assertEquals( 3, WarriorRules.hardenTurns( 0 ) );
		assertEquals( 3, WarriorRules.hardenTurns( 1 ) );
		assertEquals( 3, WarriorRules.hardenTurns( 3 ) );
		assertEquals( 7, WarriorRules.hardenTurns( 7 ) );
		assertEquals( 2, WarriorRules.hardenArmor( true ) );
		assertEquals( 0, WarriorRules.hardenArmor( false ) );
	}

	@Test
	void giantStepAddsOneToRangedOnly() {
		assertEquals( 1, WarriorRules.extraReach( true, 5 ) );
		assertEquals( 1, WarriorRules.extraReach( true, 2 ) );
		assertEquals( 0, WarriorRules.extraReach( true, 1 ), "an adjacent power has no reach to add to" );
		assertEquals( 0, WarriorRules.extraReach( true, 0 ) );
		assertEquals( 0, WarriorRules.extraReach( false, 5 ) );
	}

	@Test
	void giantStepSpentByNextActive() {
		assertFalse( WarriorRules.stepRemains( true, true ) );
		assertTrue( WarriorRules.stepRemains( true, false ) );
		assertFalse( WarriorRules.stepRemains( false, false ) );
	}

	@Test
	void magicCutAtLeastOneFromTwo() {
		assertEquals( 1, WarriorRules.magicTaken( 2, true ) );
		assertEquals( 2, WarriorRules.magicTaken( 3, true ) );
		assertEquals( 9, WarriorRules.magicTaken( 10, true ) );
		assertEquals( 18, WarriorRules.magicTaken( 20, true ) );
		assertEquals( 22, WarriorRules.magicTaken( 25, true ), "the cut rounds up: 10% of 25 is 3" );
	}

	@Test
	void magicCutLeavesOneAlone() {
		assertEquals( 1, WarriorRules.magicTaken( 1, true ) );
		assertEquals( 0, WarriorRules.magicTaken( 0, true ) );
		assertEquals( -3, WarriorRules.magicTaken( -3, true ) );
	}

	@Test
	void physicalHitUntouched() {
		assertEquals( 20, WarriorRules.magicTaken( 20, false ) );
		assertEquals( 2, WarriorRules.magicTaken( 2, false ) );
	}
}
