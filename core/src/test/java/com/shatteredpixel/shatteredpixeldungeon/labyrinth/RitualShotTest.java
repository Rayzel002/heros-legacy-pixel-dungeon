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

class RitualShotTest {

	private static final int W = 20;

	@Test
	void theBannerHoldsFirstThenTheBeamsFireAllAtOnce() {
		assertFalse( RitualShot.beamsFired( 0f ) );
		assertFalse( RitualShot.beamsFired( RitualShot.BEAM_AT - 0.01f ) );
		assertTrue( RitualShot.beamsFired( RitualShot.BEAM_AT ) );
		assertTrue( RitualShot.BEAM_AT >= 0.4f, "long enough for the boss banner to land" );
	}

	@Test
	void aStandKeepsItsLightUntilItsBeamFiresThenGivesItAwayAndStaysDark() {
		assertEquals( 1f, RitualShot.standDim( 0f ), 0.001f );
		assertEquals( 1f, RitualShot.standDim( RitualShot.BEAM_AT ), 0.001f );
		float mid = RitualShot.standDim( RitualShot.BEAM_AT + RitualShot.DIM_TIME / 2 );
		assertTrue( mid > 0f && mid < 1f, "dimming" );
		assertEquals( 0f, RitualShot.standDim( RitualShot.BEAM_AT + RitualShot.DIM_TIME ), 0.001f );
		assertEquals( 0f, RitualShot.standDim( 99f ), 0.001f );
	}

	@Test
	void theBallSwellsAtThePondThenTravelsNorthToTheAltarAndStopsThere() {
		float[] pond = { 120f, 140f }, altar = { 120f, 40f };
		assertArrayEquals( pond, RitualShot.ballPoint( pond[0], pond[1], altar[0], altar[1], 0f ), 0.001f );
		assertArrayEquals( pond, RitualShot.ballPoint( pond[0], pond[1], altar[0], altar[1], RitualShot.TRAVEL_AT ), 0.001f, "waits at the pond while it swells" );
		assertArrayEquals( altar, RitualShot.ballPoint( pond[0], pond[1], altar[0], altar[1], RitualShot.ARRIVE_AT ), 0.001f );
		assertArrayEquals( altar, RitualShot.ballPoint( pond[0], pond[1], altar[0], altar[1], 99f ), 0.001f );
		float[] mid = RitualShot.ballPoint( pond[0], pond[1], altar[0], altar[1], ( RitualShot.TRAVEL_AT + RitualShot.ARRIVE_AT ) / 2 );
		assertEquals( 120f, mid[0], 0.001f );
		assertTrue( mid[1] < 140f && mid[1] > 40f, "between the two, moving north" );
	}

	@Test
	void theBallNeverMovesBackwardsOnItsWay() {
		float last = 999f;
		for (int i = 0; i <= 60; i++) {
			float t = RitualShot.TRAVEL_AT + ( RitualShot.ARRIVE_AT - RitualShot.TRAVEL_AT ) * i / 60f;
			float y = RitualShot.ballPoint( 0f, 100f, 0f, 20f, t )[1];
			assertTrue( y <= last + 0.0001f );
			last = y;
		}
	}

	@Test
	void theTravelIsLongEnoughToWatchAndTheWholeShotIsAboutThreeSeconds() {
		assertTrue( RitualShot.ARRIVE_AT - RitualShot.TRAVEL_AT >= 1.0f );
		float end = RitualShot.ARRIVE_AT + RitualShot.FADE_TIME;
		assertTrue( end >= 2.8f && end <= 3.6f, "about three seconds" );
		assertTrue( RitualShot.TRAVEL_AT <= RitualShot.BEAM_AT + 1.0f );
	}

	@Test
	void theBallGlowRisesWithTheBeamsHoldsOnTheWayAndFadesAfterArrival() {
		assertEquals( 0f, RitualShot.ballGlow( 0f ), 0.001f );
		assertEquals( 0f, RitualShot.ballGlow( RitualShot.BEAM_AT ), 0.001f );
		assertTrue( RitualShot.ballGlow( ( RitualShot.BEAM_AT + RitualShot.TRAVEL_AT ) / 2 ) > 0f );
		assertEquals( 1f, RitualShot.ballGlow( RitualShot.TRAVEL_AT ), 0.001f );
		assertEquals( 1f, RitualShot.ballGlow( RitualShot.ARRIVE_AT ), 0.001f, "full as it becomes the scroll" );
		assertTrue( RitualShot.ballGlow( RitualShot.ARRIVE_AT + RitualShot.FADE_TIME / 2 ) < 1f );
		assertEquals( 0f, RitualShot.ballGlow( RitualShot.ARRIVE_AT + RitualShot.FADE_TIME ), 0.001f );
	}

	@Test
	void theBallSwellsInRadiusWhileTheLightGathersAndThenKeepsItsSize() {
		assertTrue( RitualShot.ballRadius( RitualShot.TRAVEL_AT ) > RitualShot.ballRadius( RitualShot.BEAM_AT ) );
		assertEquals( RitualShot.ballRadius( RitualShot.TRAVEL_AT ), RitualShot.ballRadius( RitualShot.ARRIVE_AT ), 0.001f );
		assertTrue( RitualShot.ballRadius( 0f ) > 0f );
	}

	@Test
	void theOrbitMotesCircleThePondAndCloseInAsTheBallSwells() {
		float[] early = RitualShot.orbitPoint( 100f, 100f, RitualShot.BEAM_AT );
		float[] late = RitualShot.orbitPoint( 100f, 100f, RitualShot.TRAVEL_AT );
		double rEarly = Math.hypot( early[0] - 100f, early[1] - 100f );
		double rLate = Math.hypot( late[0] - 100f, late[1] - 100f );
		assertTrue( rEarly > rLate, "drawn in" );
		assertTrue( rLate > 0.0 );
		float[] later = RitualShot.orbitPoint( 100f, 100f, RitualShot.BEAM_AT + 0.1f );
		assertTrue( Math.abs( later[0] - early[0] ) + Math.abs( later[1] - early[1] ) > 0.01f, "it turns" );
	}

	@Test
	void theCameraShakesOnceJustAfterTheBeamsMeet() {
		assertFalse( RitualShot.shakeDue( RitualShot.BEAM_AT - 0.01f ) );
		assertTrue( RitualShot.shakeDue( RitualShot.SHAKE_AT ) );
		assertTrue( RitualShot.SHAKE_AT >= RitualShot.BEAM_AT && RitualShot.SHAKE_AT < RitualShot.TRAVEL_AT );
	}

	@Test
	void theCameraFollowsTheLightFromTheBeamsAndGoesBackToTheHeroAfterTheReveal() {
		assertEquals( RitualShot.Pan.KEEP, RitualShot.pan( 0f, false ) );
		assertEquals( RitualShot.Pan.KEEP, RitualShot.pan( RitualShot.BEAM_AT - 0.01f, false ) );
		assertEquals( RitualShot.Pan.BALL, RitualShot.pan( RitualShot.BEAM_AT, false ) );
		assertEquals( RitualShot.Pan.BALL, RitualShot.pan( RitualShot.ARRIVE_AT, false ), "stays on the light as the scroll appears" );
		assertEquals( RitualShot.Pan.HERO, RitualShot.pan( RitualShot.PAN_BACK_AT, false ) );
		assertEquals( RitualShot.Pan.HERO, RitualShot.pan( 99f, false ) );
		assertTrue( RitualShot.PAN_BACK_AT > RitualShot.ARRIVE_AT );
		assertTrue( RitualShot.PAN_BACK_AT < RitualShot.ARRIVE_AT + RitualShot.FADE_TIME );
	}

	@Test
	void aHeroWhoActsGetsTheCameraBackAtOnceButNeverBeforeTheCameraLeft() {
		assertEquals( RitualShot.Pan.HERO, RitualShot.pan( RitualShot.BEAM_AT + 0.3f, true ) );
		assertEquals( RitualShot.Pan.HERO, RitualShot.pan( RitualShot.TRAVEL_AT, true ) );
		assertEquals( RitualShot.Pan.KEEP, RitualShot.pan( 0.1f, true ), "the camera never left the hero, nothing to give back" );
	}

	@Test
	void theScrollAndTheLitRuneComeWhenTheBallArrives() {
		assertFalse( RitualShot.scrollShown( RitualShot.ARRIVE_AT - 0.01f ) );
		assertTrue( RitualShot.scrollShown( RitualShot.ARRIVE_AT ) );
		assertTrue( RitualShot.scrollShown( 99f ), "and it stays shown" );
	}

	@Test
	void theShotIsOverOnceTheBallsGlowHasFaded() {
		float end = RitualShot.ARRIVE_AT + RitualShot.FADE_TIME;
		assertFalse( RitualShot.over( end - 0.01f ) );
		assertTrue( RitualShot.over( end ) );
	}

	@Test
	void thePondPointIsTheMiddleOfItsCell() {
		float[] point = RitualShot.pondPoint( 8 * W + 7, W );
		assertEquals( 7 * 16 + 8, point[0], 0.001f );
		assertEquals( 8 * 16 + 8, point[1], 0.001f );
	}

	@Test
	void anAttackThatKilledHerIsNotTheHeroActingAfterTheShotBegins() {
		Object attack = new Object();
		RitualShot.HeroWatch watch = new RitualShot.HeroWatch();
		watch.observe( 0.1f, 50f, 60f, attack, false );
		watch.observe( RitualShot.BEAM_AT, 50f, 60f, attack, false );
		watch.observe( RitualShot.BEAM_AT + 0.1f, 50f, 60f, null, false );
		assertFalse( watch.acted(), "the killing blow's action ending is not a new order" );
	}

	@Test
	void aNewOrderOrAStepAfterThePanBeganIsTheHeroActing() {
		Object attack = new Object();
		RitualShot.HeroWatch order = new RitualShot.HeroWatch();
		order.observe( RitualShot.BEAM_AT, 50f, 60f, attack, false );
		order.observe( RitualShot.BEAM_AT + 0.2f, 50f, 60f, new Object(), false );
		assertTrue( order.acted() );
		RitualShot.HeroWatch step = new RitualShot.HeroWatch();
		step.observe( RitualShot.BEAM_AT, 50f, 60f, null, false );
		step.observe( RitualShot.BEAM_AT + 0.2f, 50f, 60f + RitualShot.HERO_MOVED + 1f, null, false );
		assertTrue( step.acted() );
	}

	@Test
	void nothingBeforeTheBeamsCountsAndAMovingSpriteIsReBaselinedLater() {
		RitualShot.HeroWatch early = new RitualShot.HeroWatch();
		early.observe( 0.1f, 0f, 0f, null, false );
		early.observe( 0.3f, 90f, 90f, new Object(), false );
		assertFalse( early.acted(), "before the pan starts" );
		RitualShot.HeroWatch mid = new RitualShot.HeroWatch();
		mid.observe( RitualShot.BEAM_AT, 10f, 10f, null, true );
		mid.observe( RitualShot.BEAM_AT + 0.1f, 40f, 10f, null, true );
		mid.observe( RitualShot.BEAM_AT + 0.2f, 60f, 10f, null, false );
		assertFalse( mid.acted(), "the settling step is not an action; the baseline is taken once it rests" );
		mid.observe( RitualShot.BEAM_AT + 0.3f, 80f, 10f, null, false );
		assertTrue( mid.acted() );
	}

	@Test
	void theShotWaitsForEveryWindowToCloseThenStartsAfterTheReadyDelay() {
		RitualShot.Gate gate = new RitualShot.Gate();
		for (int i = 0; i < 100; i++) assertFalse( gate.advance( 0.1f, true ), "a window is open: nothing runs" );
		assertFalse( gate.advance( RitualShot.READY_DELAY - 0.05f, false ), "the delay has not passed" );
		assertFalse( gate.advance( 0.01f, true ), "a window again restarts the wait" );
		assertFalse( gate.advance( RitualShot.READY_DELAY - 0.05f, false ) );
		assertFalse( gate.advance( 0.06f, false ), "the delay ends: the shot begins next frame" );
		assertTrue( gate.advance( 0.016f, false ) );
	}

	@Test
	void aWindowOpeningMidShotFreezesItAndItResumesWhenClosed() {
		RitualShot.Gate gate = new RitualShot.Gate();
		gate.advance( 0f, false );
		gate.advance( RitualShot.READY_DELAY + 0.01f, false );
		assertTrue( gate.advance( 0.016f, false ) );
		assertFalse( gate.advance( 0.016f, true ), "frozen while the window is open" );
		assertFalse( gate.advance( 5f, true ) );
		assertTrue( gate.advance( 0.016f, false ), "runs on at once, no second wait" );
	}

	@Test
	void aShotWithNoWindowStartsAfterJustTheReadyDelay() {
		RitualShot.Gate gate = new RitualShot.Gate();
		float waited = 0f;
		int frames = 0;
		while (!gate.advance( 0.016f, false ) && frames++ < 1000) waited += 0.016f;
		assertTrue( waited >= RitualShot.READY_DELAY - 0.001f && waited < RitualShot.READY_DELAY + 0.05f );
	}
}
