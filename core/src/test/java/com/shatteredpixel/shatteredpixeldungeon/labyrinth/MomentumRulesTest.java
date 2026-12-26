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

class MomentumRulesTest {

	private static final int W = 10;
	private static final int E = MomentumRules.direction( 55, 56, W );
	private static final int N = MomentumRules.direction( 55, 45, W );
	private static final int NE = MomentumRules.direction( 55, 46, W );
	private static final int S = MomentumRules.direction( 55, 65, W );

	@Test
	void waitClears() {
		//one step takes 1 turn: a gap of two turns means the hero stood still or did something else
		assertEquals( 4, MomentumRules.valid( 4, 1f, 1f ) );
		assertEquals( 0, MomentumRules.valid( 4, 2f, 1f ) );
		assertEquals( 4, MomentumRules.stepQuarters( 16, MomentumRules.FULL_SHARE, 1, MomentumRules.continuing( 2f, 1f ) ) );
	}

	@Test
	void negativeElapsedTimeIsAPause() {
		//the game clock was pulled back by a save or a level change
		assertFalse( MomentumRules.continuing( -50f, 1f ) );
		assertEquals( 0, MomentumRules.valid( 4, -50f, 1f ) );
		assertTrue( MomentumRules.continuing( 0f, 1f ) );
	}

	@Test
	void hastedStepsStillContinue() {
		assertTrue( MomentumRules.continuing( 0.5f, 0.5f ) );
		assertTrue( MomentumRules.continuing( 0f, 0.5f ) );
		assertFalse( MomentumRules.continuing( 1.5f, 0.5f ) );
		assertTrue( MomentumRules.continuing( 2f, 2f ) );
	}

	@Test
	void attackClears() {
		assertEquals( 0, MomentumRules.afterAttack( 4 ) );
		assertEquals( 0, MomentumRules.afterAttack( 0 ) );
	}

	//(hx, hy) as step vectors: N is up the screen, so y is -1.
	@Test
	void stepWithin45DegreesCountsFully() {
		assertEquals( MomentumRules.FULL_SHARE, MomentumRules.share( 0, -1, 1, -1 ) );
		assertEquals( MomentumRules.FULL_SHARE, MomentumRules.share( 0, -1, 0, -1 ) );
		assertEquals( 8, MomentumRules.stepQuarters( 4, MomentumRules.share( 0, -1, 1, -1 ), 1, true ) );
	}

	@Test
	void sidewaysStepCountsHalf() {
		assertEquals( MomentumRules.SIDE_SHARE, MomentumRules.share( 0, -1, 1, 0 ) );
		assertEquals( 6, MomentumRules.stepQuarters( 4, MomentumRules.share( 0, -1, 1, 0 ), 1, true ) );
	}

	@Test
	void stepBehindKeepsAQuarter() {
		int share = MomentumRules.share( 0, -1, 0, 1 );
		assertEquals( MomentumRules.BACK_SHARE, share );
		assertEquals( 4, MomentumRules.stepQuarters( 16, share, 1, true ) );
	}

	@Test
	void diagonalBackIsBehind() {
		assertEquals( MomentumRules.BACK_SHARE, MomentumRules.share( 0, -1, 1, 1 ) );
	}

	@Test
	void emptyHeadingGivesFullShare() {
		assertEquals( MomentumRules.FULL_SHARE, MomentumRules.share( 0, 0, 1, 0 ) );
		assertEquals( MomentumRules.FULL_SHARE, MomentumRules.share( 0, -1, 0, 0 ) );
	}

	private static int run( int[][] steps ) {
		int q = 0;
		int[] prev = { 0, 0 };
		int[] last = { 0, 0 };
		boolean first = true;
		for (int[] step : steps) {
			int share = MomentumRules.stepShare( prev[0], prev[1], last[0], last[1], step[0], step[1] );
			q = MomentumRules.stepQuarters( q, share, 1, !first );
			prev = last;
			last = step;
			first = false;
		}
		return q;
	}

	@Test
	void staircaseBuildsFully() {
		int[] n = { 0, -1 };
		int[] e = { 1, 0 };
		assertEquals( 8, run( new int[][]{ n, e } ) );
		assertEquals( 12, run( new int[][]{ n, e, n } ) );
		assertEquals( 16, run( new int[][]{ n, e, n, e } ) );
		assertEquals( 20, run( new int[][]{ n, e, n, e, n } ) );
	}

	@Test
	void secondStepOfRunAt90CountsFully() {
		assertEquals( MomentumRules.FULL_SHARE, MomentumRules.stepShare( 0, 0, 0, -1, 1, 0 ) );
		assertEquals( MomentumRules.BACK_SHARE, MomentumRules.stepShare( 0, 0, 0, -1, 0, 1 ) );
		assertEquals( MomentumRules.SIDE_SHARE, MomentumRules.stepShare( 0, -1, 0, -1, 1, 0 ), "a longer run still counts a turn as sideways" );
	}

	@Test
	void turnCostsOneHalfStep() {
		int[] n = { 0, -1 };
		int[] e = { 1, 0 };
		assertEquals( 4, run( new int[][]{ n } ) );
		assertEquals( 8, run( new int[][]{ n, n } ) );
		assertEquals( 10, run( new int[][]{ n, n, e } ) );
		assertEquals( 14, run( new int[][]{ n, n, e, e } ) );
	}

	@Test
	void reversedPairFallsBackToLastStep() {
		assertArrayEquals( new int[]{ 0, 1 }, MomentumRules.recentHeading( 0, -1, 0, 1 ) );
		assertArrayEquals( new int[]{ 1, -1 }, MomentumRules.recentHeading( 0, -1, 1, 0 ) );
		assertArrayEquals( new int[]{ 0, 0 }, MomentumRules.recentHeading( 0, 0, 0, 0 ) );
	}

	@Test
	void neverAboveMaxQuarters() {
		assertEquals( 20, MomentumRules.MAX_QUARTERS );
		assertEquals( 20, MomentumRules.stepQuarters( 18, MomentumRules.FULL_SHARE, 2, true ) );
		assertEquals( 20, MomentumRules.stepQuarters( 0, MomentumRules.FULL_SHARE, 9, false ) );
	}

	@Test
	void pauseRestartsAsAFreshFullStep() {
		assertEquals( 4, MomentumRules.stepQuarters( 16, MomentumRules.BACK_SHARE, 1, false ) );
		assertEquals( 8, MomentumRules.stepQuarters( 0, MomentumRules.SIDE_SHARE, 2, true ) );
	}

	@Test
	void spendUsesShare() {
		assertEquals( 5, MomentumRules.spend( 20, MomentumRules.FULL_SHARE ) );
		assertEquals( 2, MomentumRules.spend( 20, MomentumRules.SIDE_SHARE ) );
		assertEquals( 1, MomentumRules.spend( 20, MomentumRules.BACK_SHARE ) );
		assertEquals( 0, MomentumRules.spend( 0, MomentumRules.FULL_SHARE ) );
	}

	@Test
	void chargeOffHeadingStillTwoTiles() {
		assertEquals( 2, MomentumRules.chargeTiles( MomentumRules.spend( 20, MomentumRules.BACK_SHARE ) ) );
		assertEquals( 2, MomentumRules.chargeTiles( MomentumRules.spend( 16, MomentumRules.SIDE_SHARE ) ) );
	}

	@Test
	void exactShowsQuarters() {
		assertEquals( "2.25", MomentumRules.exact( 9 ) );
		assertEquals( "2.5", MomentumRules.exact( 10 ) );
		assertEquals( "2.75", MomentumRules.exact( 11 ) );
		assertEquals( "2", MomentumRules.exact( 8 ) );
		assertEquals( "0", MomentumRules.exact( 0 ) );
	}

	@Test
	void aGrantAddsWholePointsAndCaps() {
		assertEquals( 8, MomentumRules.grantQuarters( 0, 2 ) );
		assertEquals( 20, MomentumRules.grantQuarters( 18, 3 ) );
		assertEquals( 6, MomentumRules.grantQuarters( 6, -1 ) );
	}

	@Test
	void readsMomentumOnlyStrikeChargeClawRush() {
		for (EssenceActive active : EssenceActive.values()) {
			boolean expected = active == EssenceActive.STRIKE || active == EssenceActive.MOMENTUM_CHARGE
					|| active == EssenceActive.CLAW_RUSH;
			assertEquals( expected, MomentumRules.readsMomentum( active ), active.name() );
		}
	}

	@Test
	void directionOfEightNeighboursIsDistinct() {
		int[] offsets = { -W - 1, -W, -W + 1, -1, 1, W - 1, W, W + 1 };
		for (int i = 0; i < offsets.length; i++) {
			for (int j = i + 1; j < offsets.length; j++) {
				assertFalse( MomentumRules.direction( 55, 55 + offsets[i], W )
						== MomentumRules.direction( 55, 55 + offsets[j], W ) );
			}
		}
	}

	@Test
	void directionNeedsAnAdjacentStep() {
		assertEquals( MomentumRules.NO_DIR, MomentumRules.direction( 55, 55, W ) );
		assertEquals( MomentumRules.NO_DIR, MomentumRules.direction( 55, 57, W ) );
		assertEquals( MomentumRules.NO_DIR, MomentumRules.direction( 55, 75, W ) );
		assertEquals( MomentumRules.NO_DIR, MomentumRules.direction( 59, 60, W ) );
		assertEquals( MomentumRules.NO_DIR, MomentumRules.direction( -1, 5, W ) );
	}

	@Test
	void runUpNeedsThreeStraightTiles() {
		assertEquals( 0, MomentumRules.runUpBonus( 0 ) );
		assertEquals( 0, MomentumRules.runUpBonus( 2 ) );
		assertEquals( 3, MomentumRules.runUpBonus( 3 ) );
		assertEquals( 5, MomentumRules.runUpBonus( 5 ) );
	}

	@Test
	void chargeSpendsAllMomentumMinimumTwo() {
		assertEquals( 2, MomentumRules.chargeTiles( 0 ) );
		assertEquals( 2, MomentumRules.chargeTiles( 1 ) );
		assertEquals( 2, MomentumRules.chargeTiles( 2 ) );
		assertEquals( 4, MomentumRules.chargeTiles( 4 ) );
		assertEquals( 5, MomentumRules.chargeTiles( 5 ) );
		assertEquals( 5, MomentumRules.chargeTiles( 9 ) );
	}

	@Test
	void chargeDoesTwoDamagePerTile() {
		assertEquals( 2, MomentumRules.chargeDamage( 1 ) );
		assertEquals( 6, MomentumRules.chargeDamage( 3 ) );
		assertEquals( 0, MomentumRules.chargeDamage( 0 ) );
		assertEquals( 1, MomentumRules.CHARGE_STUN_TURNS );
	}

	@Test
	void clawRushHitsEqualMomentumBetweenTwoAndFour() {
		assertEquals( 2, MomentumRules.clawRushHits( 0 ) );
		assertEquals( 2, MomentumRules.clawRushHits( 1 ) );
		assertEquals( 2, MomentumRules.clawRushHits( 2 ) );
		assertEquals( 3, MomentumRules.clawRushHits( 3 ) );
		assertEquals( 4, MomentumRules.clawRushHits( 4 ) );
		assertEquals( 4, MomentumRules.clawRushHits( 5 ) );
		assertEquals( 0.6f, MomentumRules.CLAW_RUSH_HIT, 0.0001f );
	}

	@Test
	void whirlwindNeedsBothTilesNextToTheEnemy() {
		int enemy = 55;
		//north of it to east of it
		assertTrue( MomentumRules.circles( 45, 56, enemy, W ) );
		//west to east, round the south
		assertTrue( MomentumRules.circles( 54, 66, enemy, W ) );
		//stepping away
		assertFalse( MomentumRules.circles( 45, 35, enemy, W ) );
		//stepping in
		assertFalse( MomentumRules.circles( 35, 45, enemy, W ) );
		//not a move
		assertFalse( MomentumRules.circles( 45, 45, enemy, W ) );
		//no enemy, no cell
		assertFalse( MomentumRules.circles( -1, 56, enemy, W ) );
	}

	@Test
	void whirlwindIgnoresRowWrap() {
		//cell 60 is on the next row, far from 59's neighbours in x
		assertFalse( MomentumRules.circles( 49, 60, 59, W ) );
	}

	@Test
	void planChargeRunsTheFullDistanceInOpenGround() {
		MomentumRules.ChargePlan plan = MomentumRules.planCharge( open( 6 ), 4 );
		assertEquals( MomentumRules.Outcome.END, plan.outcome );
		assertEquals( 4, plan.moved );
		assertEquals( 4, plan.tiles );
		assertFalse( plan.refused() );
	}

	@Test
	void planChargeStopsBesideTheFirstEnemy() {
		int[] kinds = open( 8 );
		kinds[3] = MomentumRules.CHAR;
		kinds[5] = MomentumRules.CHAR;
		MomentumRules.ChargePlan plan = MomentumRules.planCharge( kinds, 6 );
		assertEquals( MomentumRules.Outcome.HIT, plan.outcome );
		assertEquals( 2, plan.moved );
		assertEquals( 3, plan.tiles );
	}

	@Test
	void planChargeAdjacentEnemyIsAHitWithoutMoving() {
		int[] kinds = open( 5 );
		kinds[1] = MomentumRules.CHAR;
		MomentumRules.ChargePlan plan = MomentumRules.planCharge( kinds, 4 );
		assertEquals( MomentumRules.Outcome.HIT, plan.outcome );
		assertEquals( 0, plan.moved );
		assertEquals( 1, plan.tiles );
		assertFalse( plan.refused() );
	}

	@Test
	void planChargeHitsAWallAndSaysSo() {
		int[] kinds = open( 8 );
		kinds[3] = MomentumRules.WALL;
		MomentumRules.ChargePlan plan = MomentumRules.planCharge( kinds, 6 );
		assertEquals( MomentumRules.Outcome.WALL, plan.outcome );
		assertEquals( 2, plan.moved );
		assertEquals( 2, plan.tiles );
	}

	@Test
	void planChargeRefusesAnImmediateWallOrHazard() {
		int[] wall = open( 4 );
		wall[1] = MomentumRules.WALL;
		assertTrue( MomentumRules.planCharge( wall, 3 ).refused() );
		int[] hazard = open( 4 );
		hazard[1] = MomentumRules.STOP;
		assertTrue( MomentumRules.planCharge( hazard, 3 ).refused() );
	}

	@Test
	void planChargeStopsBeforeAHazardWithoutAStun() {
		int[] kinds = open( 6 );
		kinds[3] = MomentumRules.STOP;
		MomentumRules.ChargePlan plan = MomentumRules.planCharge( kinds, 5 );
		assertEquals( MomentumRules.Outcome.STOP, plan.outcome );
		assertEquals( 2, plan.moved );
	}

	@Test
	void planChargeNeverGoesPastTheRangeOrThePath() {
		int[] kinds = open( 8 );
		kinds[5] = MomentumRules.CHAR;
		MomentumRules.ChargePlan shortRange = MomentumRules.planCharge( kinds, 3 );
		assertEquals( MomentumRules.Outcome.END, shortRange.outcome );
		assertEquals( 3, shortRange.moved );
		MomentumRules.ChargePlan shortPath = MomentumRules.planCharge( open( 3 ), 9 );
		assertEquals( 2, shortPath.moved );
		assertTrue( MomentumRules.planCharge( open( 1 ), 4 ).refused() );
		assertTrue( MomentumRules.planCharge( new int[0], 4 ).refused() );
		assertTrue( MomentumRules.planCharge( null, 4 ).refused() );
	}

	//A path of the start cell plus length-1 open cells.
	private static int[] open( int length ) {
		return new int[length];
	}

	@Test
	void coilKeepsMomentumThroughAPause() {
		assertEquals( 3, MomentumRules.valid( 3, 4f, 1f, true ) );
		assertTrue( MomentumRules.continuing( 4f, 1f, true ) );
	}

	@Test
	void coilStillExpiresAfterALongPause() {
		assertEquals( 0, MomentumRules.valid( 3, 20f, 1f, true ) );
	}

	@Test
	void withoutCoilAPauseStillClears() {
		assertEquals( 0, MomentumRules.valid( 3, 4f, 1f, false ) );
		assertEquals( 3, MomentumRules.valid( 3, 1f, 1f, false ) );
	}

	@Test
	void usesMomentumOnlyForMomentumPassivesAndActives() {
		java.util.List<EssencePassive> none = java.util.Collections.emptyList();
		java.util.List<EssenceActive> noActives = java.util.Collections.emptyList();
		assertFalse( MomentumRules.usesMomentum( none, noActives ) );
		assertFalse( MomentumRules.usesMomentum( null, null ) );
		assertFalse( MomentumRules.usesMomentum( java.util.Arrays.asList( EssencePassive.GNAWING, EssencePassive.FANG ),
				java.util.Arrays.asList( EssenceActive.BURROW, EssenceActive.REND ) ) );
		for (EssencePassive passive : new EssencePassive[]{ EssencePassive.RUN_UP, EssencePassive.SCURRY,
				EssencePassive.COIL }) {
			assertTrue( MomentumRules.usesMomentum( java.util.Arrays.asList( passive ), noActives ), passive.name() );
		}
		for (EssenceActive active : new EssenceActive[]{ EssenceActive.STRIKE, EssenceActive.MOMENTUM_CHARGE,
				EssenceActive.CLAW_RUSH }) {
			assertTrue( MomentumRules.usesMomentum( none, java.util.Arrays.asList( active ) ), active.name() );
		}
	}

	@Test
	void stateUsesMomentumFollowsEquippedEssences() {
		EssenceState state = new EssenceState();
		assertFalse( state.usesMomentum() );
		for (EssenceType type : EssenceType.values()) {
			EssenceState one = new EssenceState();
			one.absorb( type, 1 );
			boolean expected = MomentumRules.usesMomentum( java.util.Arrays.asList( type.passive() ), type.actives() );
			assertEquals( expected, one.usesMomentum(), type.id() );
		}
	}

	@Test
	void onlyAHitGetsTheHalfTurn() {
		assertEquals( 0.5f, MomentumRules.chargeTime( true, 0.5f ), 0.0001f );
		assertEquals( 1f, MomentumRules.chargeTime( false, 0.5f ), 0.0001f );
	}

	@Test
	void openSpaceAndHazardsLeaveYouWindedButAWallDoesNot() {
		assertTrue( MomentumRules.winds( MomentumRules.Outcome.END ) );
		assertTrue( MomentumRules.winds( MomentumRules.Outcome.STOP ) );
		assertFalse( MomentumRules.winds( MomentumRules.Outcome.WALL ) );
		assertFalse( MomentumRules.winds( MomentumRules.Outcome.HIT ) );
	}

	@Test
	void windedHalvesEvasionForTwoTurns() {
		assertEquals( 2, MomentumRules.WINDED_TURNS );
		assertEquals( 0.5f, MomentumRules.evasionFactor( true ), 0.0001f );
		assertEquals( 1f, MomentumRules.evasionFactor( false ), 0.0001f );
	}

	@Test
	void headingReadsStraightAndDiagonalLinesOnly() {
		assertEquals( E, MomentumRules.heading( 55, 56, W ) );
		assertEquals( E, MomentumRules.heading( 55, 58, W ) );
		assertEquals( NE, MomentumRules.heading( 55, 37, W ) );
		assertEquals( N, MomentumRules.heading( 55, 25, W ) );
		assertEquals( MomentumRules.NO_DIR, MomentumRules.heading( 55, 67, W ) );
		assertEquals( MomentumRules.NO_DIR, MomentumRules.heading( 55, 55, W ) );
		assertEquals( MomentumRules.NO_DIR, MomentumRules.heading( -1, 55, W ) );
	}

	@Test
	void aLungeMustMoveAtLeastOneTileBeforeItHits() {
		int open = MomentumRules.OPEN;
		assertFalse( MomentumRules.lungeHits( MomentumRules.planCharge( new int[]{ 0, MomentumRules.CHAR }, 3 ) ) );
		assertTrue( MomentumRules.lungeHits( MomentumRules.planCharge( new int[]{ 0, open, MomentumRules.CHAR }, 3 ) ) );
		assertFalse( MomentumRules.lungeHits( MomentumRules.planCharge( new int[]{ 0, open, open }, 3 ) ) );
	}

	@Test
	void fasterStepsStoreMore() {
		assertEquals( 1, MomentumRules.stepGain( 0.5f, 1 ) );
		assertEquals( 1, MomentumRules.stepGain( 1f, 1 ) );
		assertEquals( 1, MomentumRules.stepGain( 1.2f, 1 ) );
		assertEquals( 2, MomentumRules.stepGain( 1.5f, 1 ) );
		assertEquals( 3, MomentumRules.stepGain( 3f, 1 ) );
		assertEquals( 5, MomentumRules.stepGain( 3f, 2 ) );
		assertEquals( 2, MomentumRules.stepGain( 1f, 2 ) );
	}

	@Test
	void stunFadeStartsAtZeroForAnyLength() {
		assertEquals( 0f, MomentumRules.stunFade( 2, 2 ), 0.0001f );
		assertEquals( 0f, MomentumRules.stunFade( 4, 4 ), 0.0001f );
		assertEquals( 0f, MomentumRules.stunFade( 0, 3 ), 0.0001f );
		assertEquals( 1f, MomentumRules.stunFade( 4, 0 ), 0.0001f );
		assertEquals( 0f, MomentumRules.stunFade( 2, 9 ), 0.0001f );
	}

	@Test
	void stunFadeHalfwayIsHalf() {
		assertEquals( 0.5f, MomentumRules.stunFade( 2, 1 ), 0.0001f );
		assertEquals( 0.5f, MomentumRules.stunFade( 4, 2 ), 0.0001f );
	}

	@Test
	void stunnedMobIsSurprisedByTheHeroOnly() {
		assertTrue( MomentumRules.stunnedSurprise( true, true, true, true ) );
		assertTrue( MomentumRules.stunnedSurprise( true, true, false, false ) );
		assertFalse( MomentumRules.stunnedSurprise( true, true, true, false ) );
		assertFalse( MomentumRules.stunnedSurprise( true, false, true, true ) );
		assertFalse( MomentumRules.stunnedSurprise( false, true, true, true ) );
	}

	@Test
	void aRagingChargerTargetsAnyNonNeutral() {
		assertTrue( MomentumRules.chargeTarget( true, true, true, false ), "raging enemy -> enemy beetle" );
		assertTrue( MomentumRules.chargeTarget( true, true, false, true ), "raging enemy -> ally" );
		assertFalse( MomentumRules.chargeTarget( true, true, false, false ), "neutral stays an obstacle" );
		assertTrue( MomentumRules.chargeTarget( false, true, true, false ), "raging ally -> enemy" );
	}

	@Test
	void aCalmChargerTargetsOnlyTheOtherSide() {
		assertTrue( MomentumRules.chargeTarget( true, false, false, true ) );
		assertFalse( MomentumRules.chargeTarget( true, false, true, false ), "calm beetle never charges a beetle" );
		assertTrue( MomentumRules.chargeTarget( false, false, true, false ) );
		assertFalse( MomentumRules.chargeTarget( false, false, false, true ) );
		assertFalse( MomentumRules.chargeTarget( false, false, false, false ) );
	}
}
