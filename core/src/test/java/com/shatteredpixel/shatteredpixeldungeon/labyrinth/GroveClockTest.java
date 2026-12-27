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

import com.watabou.utils.Bundle;
import org.junit.jupiter.api.Test;

//The deer's phase two clocks: the shift at half health, the rings of grass, the altar's relight and the one-time notice.
class GroveClockTest {

	private static final int HT = DeerRules.HP;

	//Runs grow turns (no fire) from a grove grown to `grown`; returns the ring that grew, or -1 if none did within limit turns.
	private static int turnsToGrow( GroveClock clock, int grown, int limit ) {
		for (int t = 1; t <= limit; t++) {
			int ring = clock.growTurn( false, grown );
			if (ring >= 0) return t;
		}
		return -1;
	}

	@Test
	void shiftsAtHalfHpOnce() {
		GroveClock clock = new GroveClock();

		assertFalse( clock.shouldShift( HT, HT ) );
		assertFalse( clock.shouldShift( HT / 2 + 1, HT ), "22 of 42" );
		assertTrue( clock.shouldShift( HT / 2, HT ), "21 of 42" );
		assertFalse( clock.shouldShift( 0, HT ), "a dead deer never shifts" );

		clock.shift();
		assertFalse( clock.shouldShift( 1, HT ), "never again" );
		assertTrue( clock.shifted() );
	}

	@Test
	void shiftGrowsRingZeroAtOnce() {
		GroveClock clock = new GroveClock();

		assertEquals( 0, clock.shift() );
	}

	@Test
	void ringEveryTwoTurnsUpToRadiusThree() {
		GroveClock clock = new GroveClock();
		clock.shift();

		for (int grown = 0; grown < DeerRules.GROVE_RADIUS; grown++) {
			for (int t = 1; t < DeerRules.GROVE_GROW_TURNS; t++) assertEquals( -1, clock.growTurn( false, grown ), "grown " + grown + " turn " + t );
			assertEquals( grown + 1, clock.growTurn( false, grown ), "ring " + ( grown + 1 ) + " after " + DeerRules.GROVE_GROW_TURNS + " turns" );
		}
	}

	@Test
	void fireHaltsGrowthAndResetsDelay() {
		GroveClock clock = new GroveClock();
		clock.shift();
		clock.growTurn( false, 0 );

		for (int t = 0; t < 20; t++) assertEquals( -1, clock.growTurn( true, 0 ), "no growth while it burns" );

		for (int t = 1; t < DeerRules.GROVE_REGROW_DELAY; t++) assertEquals( -1, clock.growTurn( false, -1 ), "delay turn " + t );
		assertEquals( 0, clock.growTurn( false, -1 ) );
	}

	@Test
	void regrowStartsFromAntlerAfterDelay() {
		GroveClock clock = new GroveClock();
		clock.shift();
		clock.growTurn( true, -1 );

		assertEquals( DeerRules.GROVE_REGROW_DELAY, turnsToGrow( clock, -1, 50 ) );
		assertEquals( DeerRules.GROVE_GROW_TURNS, turnsToGrow( clock, 0, 50 ), "then a ring every two turns" );
	}

	@Test
	void noGrowthPastRadius() {
		GroveClock clock = new GroveClock();
		clock.shift();

		for (int t = 0; t < 50; t++) assertEquals( -1, clock.growTurn( false, DeerRules.GROVE_RADIUS ) );
	}

	@Test
	void noGrowthBeforeTheShift() {
		GroveClock clock = new GroveClock();

		for (int t = 0; t < 50; t++) assertEquals( -1, clock.growTurn( false, -1 ) );
	}

	private static GroveClock lit() {
		GroveClock clock = new GroveClock();
		clock.shift();
		clock.noteHeal();
		for (int t = 0; t < DeerRules.ALTAR_FIRST_DELAY; t++) clock.altarTurn( 0 );
		return clock;
	}

	@Test
	void altarRelightsTenAfterThrow() {
		GroveClock clock = lit();
		for (int t = 0; t < 40; t++) assertFalse( clock.altarTurn( DeerRules.MAX_FLAMES ), "a flame sits on the altar" );

		//thrown: no flame anywhere
		for (int t = 1; t < DeerRules.ALTAR_RELIGHT_TURNS; t++) assertFalse( clock.altarTurn( 0 ), "turn " + t + " after the throw" );
		assertTrue( clock.altarTurn( 0 ), "the 10th turn after the throw" );
		assertEquals( 10, DeerRules.ALTAR_RELIGHT_TURNS );
	}

	@Test
	void altarClockHeldWhileFlameCarriedOrOnFloor() {
		GroveClock clock = lit();
		for (int t = 0; t < DeerRules.ALTAR_RELIGHT_TURNS - 3; t++) clock.altarTurn( 0 );

		//he picks one up (or one lies on the floor): the clock goes back to nothing
		for (int t = 0; t < 100; t++) assertFalse( clock.altarTurn( 1 ) );
		for (int t = 1; t < DeerRules.ALTAR_RELIGHT_TURNS; t++) assertFalse( clock.altarTurn( 0 ), "no head start, turn " + t );
		assertTrue( clock.altarTurn( 0 ) );
	}

	@Test
	void firstAltarLightOnlyAfterFirstHeal() {
		GroveClock clock = new GroveClock();
		clock.shift();

		for (int t = 0; t < 100; t++) assertFalse( clock.altarTurn( 0 ), "no heal yet" );
		clock.noteHeal();
		for (int t = 1; t < DeerRules.ALTAR_FIRST_DELAY; t++) assertFalse( clock.altarTurn( 0 ) );
		assertTrue( clock.altarTurn( 0 ), "ALTAR_FIRST_DELAY turns after the first heal" );
	}

	@Test
	void firstLightComesFullDelayAfterTheHealTurn() {
		assertTrue( DeerRules.ALTAR_FIRST_DELAY >= 2, "the two teaching lines are clearly apart" );
		GroveClock clock = new GroveClock();
		clock.shift();
		//turn T: the altar step runs before the heal, then the heal is noted
		assertFalse( clock.altarTurn( 0 ) );
		clock.noteHeal();
		for (int t = 1; t < DeerRules.ALTAR_FIRST_DELAY; t++) assertFalse( clock.altarTurn( 0 ), "turn T+" + t );
		assertTrue( clock.altarTurn( 0 ), "turn T+ALTAR_FIRST_DELAY" );
	}

	@Test
	void altarNeverLightsBeforeTheShift() {
		GroveClock clock = new GroveClock();
		clock.noteHeal();

		for (int t = 0; t < 100; t++) assertFalse( clock.altarTurn( 0 ) );
	}

	@Test
	void relightingShowsOnlyWhileTheAltarCounts() {
		GroveClock clock = lit();
		assertFalse( clock.relighting() );

		clock.altarTurn( 1 );
		assertFalse( clock.relighting(), "a flame exists" );
		clock.altarTurn( 0 );
		assertTrue( clock.relighting(), "counting to the relight" );
		clock.altarTurn( 1 );
		assertFalse( clock.relighting(), "picked up again: the count starts over" );
	}

	@Test
	void noticeKnownFiresOnceOnFlip() {
		GroveClock clock = new GroveClock();
		clock.shift();

		assertFalse( clock.noticeKnown( false ) );
		assertFalse( clock.noticeKnown( false ) );
		assertTrue( clock.noticeKnown( true ), "unknown to known after the shift" );
		assertFalse( clock.noticeKnown( true ) );
		assertFalse( clock.noticeKnown( false ) );
		assertFalse( clock.noticeKnown( true ), "once only" );
	}

	@Test
	void alreadyKnownAtShiftNeverTells() {
		GroveClock clock = new GroveClock();
		clock.shift();

		for (int t = 0; t < 5; t++) assertFalse( clock.noticeKnown( true ) );
	}

	@Test
	void noticeNeverBeforeTheShift() {
		GroveClock clock = new GroveClock();

		assertFalse( clock.noticeKnown( false ) );
		assertFalse( clock.noticeKnown( true ) );
	}

	@Test
	void refillLightsNextTurnWhenNoFlame() {
		GroveClock clock = new GroveClock();
		clock.shift();
		clock.refill();

		assertTrue( clock.altarTurn( 0 ) );
		GroveClock held = new GroveClock();
		held.shift();
		held.refill();
		assertFalse( held.altarTurn( 1 ), "a flame exists: nothing lights" );
	}

	@Test
	void saveRestoreRoundTrip() {
		GroveClock clock = new GroveClock();
		clock.shift();
		clock.noteHeal();
		clock.altarTurn( 0 );
		clock.altarTurn( 1 );
		clock.growTurn( false, 0 );
		clock.noticeKnown( false );
		clock.noticeKnown( true );
		Bundle bundle = new Bundle();
		clock.storeInBundle( bundle );

		GroveClock loaded = new GroveClock();
		loaded.restoreFromBundle( bundle );

		assertTrue( loaded.shifted() );
		assertFalse( loaded.shouldShift( 1, HT ) );
		assertFalse( loaded.noticeKnown( true ), "already told" );
		Bundle again = new Bundle();
		loaded.storeInBundle( again );
		for (String key : new String[]{ "deer_grove_shifted", "deer_grove_wait", "deer_altar_clock", "deer_grove_healed", "deer_altar_lit", "deer_grove_known" }) {
			assertTrue( again.contains( key ), key );
		}
		assertEquals( bundle.getInt( "deer_grove_wait" ), again.getInt( "deer_grove_wait" ) );
		assertEquals( bundle.getInt( "deer_altar_clock" ), again.getInt( "deer_altar_clock" ) );
	}

	@Test
	void restoreMissingKeysGivesPhaseOne() {
		GroveClock loaded = new GroveClock();
		loaded.restoreFromBundle( new Bundle() );

		assertFalse( loaded.shifted() );
		assertTrue( loaded.shouldShift( HT / 2, HT ), "an old save at half health shifts on its first turn" );
		assertEquals( -1, loaded.growTurn( false, -1 ) );
	}

	@Test
	void restoreClampsBadInts() {
		Bundle bundle = new Bundle();
		bundle.put( "deer_grove_shifted", true );
		bundle.put( "deer_grove_wait", 9999 );
		bundle.put( "deer_altar_clock", -50 );
		GroveClock loaded = new GroveClock();
		loaded.restoreFromBundle( bundle );
		Bundle out = new Bundle();
		loaded.storeInBundle( out );

		assertTrue( out.getInt( "deer_grove_wait" ) <= DeerRules.GROVE_REGROW_DELAY );
		assertEquals( 0, out.getInt( "deer_altar_clock" ) );
		Bundle low = new Bundle();
		low.put( "deer_grove_wait", -4 );
		low.put( "deer_altar_clock", 9999 );
		GroveClock other = new GroveClock();
		other.restoreFromBundle( low );
		Bundle out2 = new Bundle();
		other.storeInBundle( out2 );
		assertTrue( out2.getInt( "deer_grove_wait" ) >= 0 );
		assertEquals( DeerRules.ALTAR_RELIGHT_TURNS, out2.getInt( "deer_altar_clock" ) );
	}

	@Test
	void scorchedWhileFireBurnsOrRingZeroIsGone() {
		GroveClock clock = new GroveClock();
		assertFalse( clock.scorched( true, -1 ), "not before the shift" );
		clock.shift();

		assertFalse( clock.scorched( false, 0 ) );
		assertFalse( clock.scorched( false, DeerRules.GROVE_RADIUS ) );
		assertTrue( clock.scorched( true, 2 ), "fire anywhere in the grove" );
		assertTrue( clock.scorched( false, -1 ), "the grove is not regrown yet: his own cell is not living" );
	}

	@Test
	void thrustReturnsWhenRingZeroRegrows() {
		GroveClock clock = new GroveClock();
		clock.shift();
		boolean scorched = clock.scorched( true, -1 );
		assertEquals( DeerRules.Turn.STAND, DeerRules.choose( true, true, DeerRules.THRUST_EVERY, scorched ) );
		//the fire is out, ring 0 still bare
		assertEquals( DeerRules.Turn.STAND, DeerRules.choose( true, true, DeerRules.THRUST_EVERY, clock.scorched( false, -1 ) ) );
		//ring 0 lives again
		assertEquals( DeerRules.Turn.THRUST, DeerRules.choose( true, true, DeerRules.THRUST_EVERY, clock.scorched( false, 0 ) ) );
	}

	@Test
	void noThrustWhileScorched() {
		for (int wait = 0; wait <= 4; wait++) {
			assertEquals( DeerRules.Turn.STAND, DeerRules.choose( true, true, wait, true ), "wait " + wait );
		}
		assertEquals( DeerRules.Turn.THRUST, DeerRules.choose( true, true, DeerRules.THRUST_EVERY, false ) );
	}

	@Test
	void regrowIsSlower() {
		assertEquals( 10, DeerRules.GROVE_REGROW_DELAY );
		assertEquals( 3, DeerRules.GROVE_GROW_TURNS );
		assertEquals( 4, DeerRules.FAWN_CALL_TURNS_P2 );
	}

	@Test
	void healsEveryOtherTurn() {
		GroveClock clock = new GroveClock();
		assertEquals( 2, DeerRules.GROVE_HEAL_EVERY );

		int[] got = new int[6];
		for (int t = 0; t < got.length; t++) got[t] = clock.healTurn( 1 );

		assertArrayEquals( new int[]{ 0, 1, 0, 1, 0, 1 }, got );
		assertEquals( 0, clock.healTurn( 0 ), "nothing to heal (no grass, fire, at the cap)" );
		assertEquals( 0, clock.healTurn( 0 ) );
		assertEquals( 0, clock.healTurn( 1 ), "the count restarts only on a heal" );
		assertEquals( 1, clock.healTurn( 1 ) );
	}

	private static final int CIRCLE = 8;
	//Fire burns this many turns on the grass, then the grove waits GROVE_REGROW_DELAY turns and ring 0 grows again
	private static final int FIRE_TURNS = 4;

	//Turns the sim runs until he is dead from 21 HP, or -1 after maxTurns. The real clocks: a crystal every callTurns(true) turns
	//(never more than MAX_FAWNS alive), each killed at once so its mirror is born (cap MAX_MIRRORS) and reflects at the next landing
	//(every circle), REFLECT_DAMAGE a mirror; the grove heals through GroveClock/GrassRules; a flame (when throwEvery > 0) burns the
	//grove every throwEvery turns and stops the heal for FIRE_TURNS + GROVE_REGROW_DELAY turns.
	private static int circlesToKill( int throwEvery, int maxCircles ) {
		GroveClock heal = new GroveClock();
		FawnCall call = new FawnCall();
		int hp = DeerRules.PHASE_TWO_HP;
		int mirrors = 0, blocked = 0, alive = 0;
		for (int turn = 1; turn <= maxCircles * CIRCLE; turn++) {
			if (throwEvery > 0 && turn % throwEvery == 0) blocked = FIRE_TURNS + DeerRules.GROVE_REGROW_DELAY;
			boolean fire = blocked > 0;
			if (fire) blocked--;
			hp += heal.healTurn( GrassRules.heal( true, fire, hp, DeerRules.GROVE_HEAL_CAP ) );
			FawnCall.Outcome out = call.turn( alive, false, CELLS, 0, DeerRules.callTurns( true ) );
			if (out.kind == FawnCall.Kind.SPAWN) {
				//the hero kills it at once: a mirror stands (up to the cap)
				mirrors = Math.min( DeerRules.MAX_MIRRORS, mirrors + 1 );
			}
			if (turn % CIRCLE == 0) {
				hp -= mirrors * DeerRules.REFLECT_DAMAGE;
				mirrors = 0;
				if (hp <= 0) return turn / CIRCLE;
			}
		}
		return -1;
	}

	private static final int[] CELLS = { 10, 20, 30 };

	@Test
	void withoutFlameHeStillLosesHp() {
		int circles = circlesToKill( 0, 20 );

		assertTrue( circles > 0, "the grove alone does not save him: dead within 20 circles" );
		System.out.println( "SIM no flame: " + circles + " circles" );
	}

	@Test
	void flameMakesTheFightClearlyShorter() {
		int without = circlesToKill( 0, 20 );
		int with = circlesToKill( DeerRules.ALTAR_RELIGHT_TURNS, 20 );

		assertTrue( with > 0 && without > 0 );
		assertTrue( with * 10 <= without * 6, "with a flame " + with + " circles, without " + without );
		System.out.println( "SIM flame every " + DeerRules.ALTAR_RELIGHT_TURNS + ": " + with + " circles" );
	}

	@Test
	void deerIsBurningImmuneOthersNot() {
		for (BeastKind kind : BeastKind.values()) {
			assertEquals( kind == BeastKind.SACRED_DEER, kind.immuneToBurning(), kind.name() );
		}
	}

	@Test
	void healNeverAbovePhaseTwoHp() {
		int hp = 1;
		for (int turn = 0; turn < 500; turn++) {
			hp += GrassRules.heal( true, hp, DeerRules.GROVE_HEAL_CAP );
			assertTrue( hp <= DeerRules.PHASE_TWO_HP );
		}
		assertEquals( DeerRules.PHASE_TWO_HP, hp );
	}
}
