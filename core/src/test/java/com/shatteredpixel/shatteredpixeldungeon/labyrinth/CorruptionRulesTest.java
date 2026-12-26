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

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class CorruptionRulesTest {

	private static boolean covered( int depth, int step ) {
		return CorruptionRules.isCovered( depth, 0, step );
	}

	//The regions (0 sewers .. 4 halls) a step covers, as a string like "34".
	private static String regions( int step ) {
		StringBuilder out = new StringBuilder();
		for (int region = 0; region <= CorruptionRules.LAST_REGION; region++) {
			if (covered( region * 5 + 1, step )) out.append( region );
		}
		return out.toString();
	}

	@Test
	void theFrontClimbsRegionByRegionFromTheHalls() {
		assertEquals( "", regions( 0 ) );
		assertEquals( "4", regions( 1 ) );
		assertEquals( "34", regions( 2 ) );
		assertEquals( "234", regions( 3 ) );
		assertEquals( "1234", regions( 4 ) );
		assertEquals( "01234", regions( 5 ) );
		assertEquals( "01234", regions( 6 ) );
	}

	@Test
	void everyFloorOfARegionIsCoveredTogether() {
		for (int step = 0; step <= CorruptionRules.STEPS; step++) {
			for (int region = 0; region <= CorruptionRules.LAST_REGION; region++) {
				boolean first = covered( region * 5 + 1, step );
				for (int i = 2; i <= 5; i++) {
					assertEquals( first, covered( region * 5 + i, step ), "step " + step + " region " + region );
				}
			}
		}
	}

	@Test
	void regionEdgesFallOnTheRightSide() {
		assertFalse( covered( 5, 1 ) );
		assertTrue( covered( 5, 5 ) );
		assertFalse( covered( 6, 3 ) );
		assertTrue( covered( 6, 4 ) );
		assertFalse( covered( 20, 1 ) );
		assertTrue( covered( 21, 1 ) );
		assertTrue( covered( 25, 1 ) );
		assertTrue( covered( 26, 1 ) );
		assertTrue( covered( 20, 2 ) );
	}

	@Test
	void floorsBelowTheHallsCountAsTheHalls() {
		assertTrue( covered( 30, 1 ) );
		assertTrue( covered( 99, 1 ) );
		assertFalse( covered( 99, 0 ) );
	}

	@Test
	void theTownAndBranchFloorsAreNeverCovered() {
		assertFalse( CorruptionRules.isCovered( 0, 0, 6 ) );
		assertFalse( CorruptionRules.isCovered( -1, 0, 6 ) );
		assertTrue( CorruptionRules.isCovered( 22, 0, 1 ) );
		assertFalse( CorruptionRules.isCovered( 22, 1, 6 ) );
		assertFalse( CorruptionRules.isCovered( 22, 2, 6 ) );
		assertFalse( CorruptionRules.isCovered( 22, 7, 6 ) );
	}

	@Test
	void theTrackIsSixDeathsAndFiveRegions() {
		assertEquals( 6, CorruptionRules.STEPS );
		assertEquals( 4, CorruptionRules.LAST_REGION );
	}

	@Test
	void theFrontRegionIsTheShallowestCovered() {
		assertEquals( -1, CorruptionRules.frontRegion( 0 ) );
		assertEquals( 4, CorruptionRules.frontRegion( 1 ) );
		assertEquals( 1, CorruptionRules.frontRegion( 4 ) );
		assertEquals( 0, CorruptionRules.frontRegion( 5 ) );
		assertEquals( 0, CorruptionRules.frontRegion( 6 ) );
	}

	@Test
	void theNextRegionAtRiskIsOneAboveTheFrontAndThenTheTown() {
		assertEquals( 3, CorruptionRules.nextRegion( 1 ) );
		assertEquals( 0, CorruptionRules.nextRegion( 4 ) );
		assertEquals( -1, CorruptionRules.nextRegion( 5 ) );
		assertEquals( -1, CorruptionRules.nextRegion( 6 ) );
	}

	@Test
	void aDeathAddsOneStepAndStopsAtTheTrackEnd() {
		assertEquals( 1, CorruptionRules.afterDeath( 0 ) );
		assertEquals( 6, CorruptionRules.afterDeath( 5 ) );
		assertEquals( 6, CorruptionRules.afterDeath( 6 ) );
	}

	@Test
	void aCorruptedBossKillPushesBackOneStepAndStopsAtZero() {
		assertEquals( 2, CorruptionRules.afterCorruptedBossKill( 3 ) );
		assertEquals( 5, CorruptionRules.afterCorruptedBossKill( 6 ) );
		assertEquals( 0, CorruptionRules.afterCorruptedBossKill( 0 ) );
	}

	@Test
	void theTownFallsAtTheLastStep() {
		assertFalse( CorruptionRules.townFallen( 5 ) );
		assertTrue( CorruptionRules.townFallen( 6 ) );
		assertEquals( 6, CorruptionRules.deathsLeft( 0 ) );
		assertEquals( 1, CorruptionRules.deathsLeft( 5 ) );
		assertEquals( 0, CorruptionRules.deathsLeft( 6 ) );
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
		assertTrue( CorruptionRules.endsRun( 6, 0, 0 ) );
		assertTrue( CorruptionRules.endsRun( 6, 4, 0 ) );
		assertFalse( CorruptionRules.endsRun( 5, 4, 0 ) );
		assertFalse( CorruptionRules.endsRun( 6, 0, SanctuaryRules.HUB_BRANCH ) );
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
	void withNoCorruptionTheClerkKeepsHisUsualLine() {
		assertArrayEquals( new String[]{ "line_vials" }, CorruptionRules.clerkLineKeys( true, false, 0 ) );
		assertArrayEquals( new String[]{ "line" }, CorruptionRules.clerkLineKeys( false, false, 0 ) );
		assertArrayEquals( new String[]{ "line_forge" }, CorruptionRules.clerkLineKeys( true, true, 0 ) );
	}

	@Test
	void theCorruptionLineComesFirstAndAHintFollows() {
		assertArrayEquals( new String[]{ "line_corruption", "line_vials" }, CorruptionRules.clerkLineKeys( true, false, 2 ) );
		assertArrayEquals( new String[]{ "line_fallen", "line_forge" }, CorruptionRules.clerkLineKeys( false, true, 6 ) );
	}

	@Test
	void withNoHintTheClerkSpeaksOnlyOfTheCorruption() {
		assertArrayEquals( new String[]{ "line_corruption" }, CorruptionRules.clerkLineKeys( false, false, 2 ) );
		assertArrayEquals( new String[]{ "line_fallen" }, CorruptionRules.clerkLineKeys( false, false, 6 ) );
	}
}
