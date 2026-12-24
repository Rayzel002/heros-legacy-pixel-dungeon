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

class CorruptionRulesTest {

	private static boolean[] covered( int step, int deepest ) {
		boolean[] out = new boolean[deepest + 2];
		for (int depth = 0; depth <= deepest + 1; depth++) {
			out[depth] = CorruptionRules.isCovered( depth, 0, step, deepest );
		}
		return out;
	}

	private static void assertCovers( int step, int deepest, int from, int to ) {
		boolean[] c = covered( step, deepest );
		for (int depth = 0; depth < c.length; depth++) {
			assertEquals( depth >= from && depth <= to, c[depth], "step " + step + " depth " + depth );
		}
	}

	@Test
	void theFrontClimbsFromTheDeepestFloorOverFourDeaths() {
		assertCovers( 1, 4, 4, 4 );
		assertCovers( 2, 4, 3, 4 );
		assertCovers( 3, 4, 2, 4 );
		assertCovers( 4, 4, 1, 4 );
	}

	@Test
	void nothingIsCoveredAtStepZero() {
		assertCovers( 0, 4, 99, 99 );
		assertEquals( 0, CorruptionRules.coveredCount( 0, 9 ) );
		assertEquals( 0, CorruptionRules.coveredCount( -3, 9 ) );
	}

	@Test
	void whenTheTownFallsEveryFloorIsCovered() {
		assertCovers( 5, 4, 1, 4 );
		assertEquals( 9, CorruptionRules.coveredCount( 5, 9 ) );
		assertEquals( 9, CorruptionRules.coveredCount( 7, 9 ) );
	}

	@Test
	void theTownItselfIsNeverACoveredFloor() {
		assertFalse( CorruptionRules.isCovered( 0, 0, 5, 4 ) );
	}

	@Test
	void aOneFloorDungeonIsCoveredFromTheFirstDeath() {
		assertCovers( 1, 1, 1, 1 );
		assertCovers( 4, 1, 1, 1 );
	}

	@Test
	void noDeepestFloorMeansNothingToCover() {
		assertEquals( 0, CorruptionRules.coveredCount( 3, 0 ) );
		assertEquals( 0, CorruptionRules.coveredCount( 5, 0 ) );
		assertFalse( CorruptionRules.isCovered( 1, 0, 3, 0 ) );
	}

	@Test
	void branchFloorsAreNeverCovered() {
		assertTrue( CorruptionRules.isCovered( 3, 0, 5, 4 ) );
		assertFalse( CorruptionRules.isCovered( 3, 1, 5, 4 ) );
		assertFalse( CorruptionRules.isCovered( 3, 2, 5, 4 ) );
		assertFalse( CorruptionRules.isCovered( 3, 7, 5, 4 ) );
	}

	@Test
	void aDeeperDeepestFloorStretchesTheFrontProportionally() {
		assertCovers( 2, 9, 6, 9 );
		assertEquals( 4, CorruptionRules.coveredCount( 2, 9 ) );
		assertCovers( 2, 10, 7, 10 );
	}

	@Test
	void everyStepCoversAtLeastOneFloorAndNeverShrinks() {
		for (int deepest = 1; deepest <= 30; deepest++) {
			int last = 0;
			for (int step = 1; step <= CorruptionRules.STEPS; step++) {
				int count = CorruptionRules.coveredCount( step, deepest );
				assertTrue( count >= 1 && count <= deepest, "step " + step + " deepest " + deepest );
				assertTrue( count >= last );
				last = count;
			}
			assertEquals( deepest, CorruptionRules.coveredCount( CorruptionRules.STEPS, deepest ) );
		}
	}

	@Test
	void aDeathAddsOneStepAndStopsAtTheTrackEnd() {
		assertEquals( 1, CorruptionRules.afterDeath( 0 ) );
		assertEquals( 5, CorruptionRules.afterDeath( 4 ) );
		assertEquals( 5, CorruptionRules.afterDeath( 5 ) );
	}

	@Test
	void aCorruptedBossKillPushesBackOneStepAndStopsAtZero() {
		assertEquals( 2, CorruptionRules.afterCorruptedBossKill( 3 ) );
		assertEquals( 4, CorruptionRules.afterCorruptedBossKill( 5 ) );
		assertEquals( 0, CorruptionRules.afterCorruptedBossKill( 0 ) );
	}

	@Test
	void theTownFallsAtTheLastStep() {
		assertFalse( CorruptionRules.townFallen( 4 ) );
		assertTrue( CorruptionRules.townFallen( 5 ) );
		assertEquals( 5, CorruptionRules.deathsLeft( 0 ) );
		assertEquals( 1, CorruptionRules.deathsLeft( 4 ) );
		assertEquals( 0, CorruptionRules.deathsLeft( 5 ) );
		assertEquals( 0, CorruptionRules.deathsLeft( 9 ) );
	}

	@Test
	void deathsInTheSanctuaryAreFree() {
		assertTrue( CorruptionRules.countsDeath( 3, 0 ) );
		assertTrue( CorruptionRules.countsDeath( 0, 0 ) );
		assertFalse( CorruptionRules.countsDeath( 0, SanctuaryRules.HUB_BRANCH ) );
		assertFalse( CorruptionRules.countsDeath( 0, SanctuaryRules.FIRST_LAIR_BRANCH ) );
		assertFalse( CorruptionRules.countsDeath( 0, SanctuaryRules.FIRST_LAIR_BRANCH + SanctuaryRules.LAIRS - 1 ) );
	}

	@Test
	void aFallenTownEndsTheRunOnAnyCountedDeath() {
		assertTrue( CorruptionRules.endsRun( 5, 0, 0 ) );
		assertTrue( CorruptionRules.endsRun( 5, 4, 0 ) );
		assertFalse( CorruptionRules.endsRun( 4, 4, 0 ) );
		assertFalse( CorruptionRules.endsRun( 5, 0, SanctuaryRules.HUB_BRANCH ) );
	}

	@Test
	void hpBonusIsHalfTheMaxHpRounded() {
		assertEquals( 5, CorruptionRules.hpBonus( 10 ) );
		assertEquals( 2, CorruptionRules.hpBonus( 3 ) );
		assertEquals( 0, CorruptionRules.hpBonus( 0 ) );
		assertEquals( 60, CorruptionRules.hpBonus( 120 ) );
	}

	@Test
	void markedHitsDoQuarterDamageMoreButNeverLessThanTheOriginal() {
		assertEquals( 10, CorruptionRules.hitDamage( 10, false ) );
		assertEquals( 13, CorruptionRules.hitDamage( 10, true ) );
		assertEquals( 0, CorruptionRules.hitDamage( 0, true ) );
		assertEquals( 2, CorruptionRules.hitDamage( 1, true ) );
		assertEquals( -3, CorruptionRules.hitDamage( -3, true ) );
	}

	@Test
	void anEligibleUnmarkedMobOnACoveredFloorGetsMarked() {
		assertEquals( CorruptionRules.Mark.ADD, CorruptionRules.markAction( true, true, false ) );
	}

	@Test
	void aMarkedMobOnAFloorTheFrontLeftIsCleared() {
		assertEquals( CorruptionRules.Mark.REMOVE, CorruptionRules.markAction( false, true, true ) );
	}

	@Test
	void aMobAlreadyInTheRightStateIsLeftAlone() {
		assertEquals( CorruptionRules.Mark.NONE, CorruptionRules.markAction( true, true, true ) );
		assertEquals( CorruptionRules.Mark.NONE, CorruptionRules.markAction( false, true, false ) );
	}

	@Test
	void anIneligibleMobIsNeverMarked() {
		assertEquals( CorruptionRules.Mark.NONE, CorruptionRules.markAction( true, false, false ) );
	}

	@Test
	void anIneligibleMobThatCarriesAMarkLosesIt() {
		assertEquals( CorruptionRules.Mark.REMOVE, CorruptionRules.markAction( true, false, true ) );
	}

	@Test
	void clearingAMarkNeverLeavesAMobDeadOrOverhealed() {
		assertEquals( 10, CorruptionRules.hpAfterUnmark( 15, 10 ) );
		assertEquals( 7, CorruptionRules.hpAfterUnmark( 7, 10 ) );
		assertEquals( 1, CorruptionRules.hpAfterUnmark( 0, 10 ) );
		assertEquals( 1, CorruptionRules.hpAfterUnmark( -2, 10 ) );
	}

	@Test
	void onlyAMarkedBossPushesTheFrontBack() {
		assertTrue( CorruptionRules.bossKillPushesBack( true, true ) );
		assertFalse( CorruptionRules.bossKillPushesBack( true, false ) );
		assertFalse( CorruptionRules.bossKillPushesBack( false, true ) );
	}

	@Test
	void theFirstCoveredFloorMatchesTheCoverage() {
		assertEquals( 4, CorruptionRules.firstCovered( 1, 4 ) );
		assertEquals( 3, CorruptionRules.firstCovered( 2, 4 ) );
		assertEquals( 1, CorruptionRules.firstCovered( 5, 4 ) );
		for (int step = 1; step <= CorruptionRules.STEPS; step++) {
			int first = CorruptionRules.firstCovered( step, 9 );
			assertTrue( CorruptionRules.isCovered( first, 0, step, 9 ) );
			assertFalse( CorruptionRules.isCovered( first - 1, 0, step, 9 ) );
		}
	}

	@Test
	void withNothingCoveredThereIsNoFirstFloor() {
		assertEquals( 0, CorruptionRules.firstCovered( 0, 9 ) );
		assertEquals( 0, CorruptionRules.firstCovered( 3, 0 ) );
	}

	@Test
	void aPendingUnlockHintIsSaidBeforeTheCorruptionLine() {
		assertEquals( "line_vials", CorruptionRules.clerkLineKey( true, false, 3 ) );
		assertEquals( "line_forge", CorruptionRules.clerkLineKey( false, true, 5 ) );
		assertEquals( "line_forge", CorruptionRules.clerkLineKey( true, true, 1 ) );
	}

	@Test
	void withNoHintTheClerkTalksOfTheCorruption() {
		assertEquals( "line_corruption", CorruptionRules.clerkLineKey( false, false, 2 ) );
		assertEquals( "line_fallen", CorruptionRules.clerkLineKey( false, false, 5 ) );
		assertEquals( "line", CorruptionRules.clerkLineKey( false, false, 0 ) );
	}
}
