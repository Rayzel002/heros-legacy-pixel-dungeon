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

class PurifyRulesTest {

	private static final int W = 12, H = 12;

	private static int at( int x, int y ) {
		return y * W + x;
	}

	//Three stands like the real ones, on a 12 by 12 map.
	private static final int[] STANDS = { 4 * W + 7, 8 * W + 11, 8 * W + 3 };

	private static boolean[] pond() {
		boolean[] pond = new boolean[W * H];
		for (int y = 0; y < H; y++) {
			for (int x = 0; x < W; x++) pond[at( x, y )] = ( x - 5 ) * ( x - 5 ) + ( y - 5 ) * ( y - 5 ) <= 5;
		}
		return pond;
	}

	@Test
	void theNumbersAreTheDesignedOnes() {
		assertEquals( 3, PurifyRules.BRAZIER_COUNT );
		assertEquals( SanctuaryLayout.lightSpots( 1 ).length, PurifyRules.BRAZIER_COUNT );
		assertEquals( 2, PurifyRules.PRAYER_TURNS );
		assertEquals( 2, PurifyRules.CLEANSE_RADIUS );
		assertEquals( 3, PurifyRules.STUN_TURNS );
	}

	// ---- the prayer ----

	@Test
	void prayerTargetIsTheUnlitBrazierTheHeroStandsBeside() {
		assertEquals( 0, PurifyRules.prayerTarget( at( 7, 5 ), STANDS, 0, W ), "south of the north stand" );
		assertEquals( 0, PurifyRules.prayerTarget( at( 6, 3 ), STANDS, 0, W ), "diagonal counts as beside" );
		assertEquals( 1, PurifyRules.prayerTarget( at( 10, 8 ), STANDS, 0, W ) );
		assertEquals( -1, PurifyRules.prayerTarget( at( 7, 6 ), STANDS, 0, W ), "two cells away" );
		assertEquals( -1, PurifyRules.prayerTarget( STANDS[0], STANDS, 0, W ), "not on the stand itself" );
	}

	@Test
	void aLitBrazierTakesNoPrayer() {
		assertEquals( -1, PurifyRules.prayerTarget( at( 7, 5 ), STANDS, 1, W ) );
		assertEquals( 1, PurifyRules.prayerTarget( at( 10, 8 ), STANDS, 1, W ), "the others still do" );
	}

	@Test
	void prayerCountsTurnsBesideAnUnlitBrazier() {
		assertEquals( 1, PurifyRules.prayer( 0, true, false, false, false ) );
		assertEquals( 2, PurifyRules.prayer( 1, true, false, false, false ) );
	}

	@Test
	void prayerLightsAfterTwoTurns() {
		int progress = 0;
		progress = PurifyRules.prayer( progress, true, false, false, false );
		assertFalse( PurifyRules.lights( progress ) );
		progress = PurifyRules.prayer( progress, true, false, false, false );
		assertTrue( PurifyRules.lights( progress ) );
	}

	@Test
	void steppingAwayResetsThePrayer() {
		assertEquals( 0, PurifyRules.prayer( 1, false, false, false, false ) );
		assertEquals( 0, PurifyRules.prayer( 2, false, true, false, false ), "away and held: still reset" );
	}

	@Test
	void beingHeldOrParalysedPausesThePrayer() {
		assertEquals( 1, PurifyRules.prayer( 1, true, true, false, false ) );
		assertEquals( 1, PurifyRules.prayer( 1, true, false, true, false ) );
		assertEquals( 0, PurifyRules.prayer( 0, true, true, true, false ) );
	}

	@Test
	void prayerIgnoresDamage() {
		//the rule takes no damage at all: whatever hits him, two quiet turns beside the brazier light it
		int progress = PurifyRules.prayer( PurifyRules.prayer( 0, true, false, false, false ), true, false, false, false );
		assertTrue( PurifyRules.lights( progress ) );
	}

	@Test
	void noPrayerWhileSheIsStunned() {
		assertEquals( 0, PurifyRules.prayer( 0, true, false, false, true ) );
		assertEquals( 1, PurifyRules.prayer( 1, true, false, false, true ), "paused, not reset" );
	}

	// ---- the pointer ----

	@Test
	void pointerAimsAtTheNearestUnlitBrazier() {
		assertEquals( 1, PurifyRules.nextBrazier( at( 10, 7 ), STANDS, 0, W ) );
		assertEquals( 0, PurifyRules.nextBrazier( at( 10, 7 ), STANDS, 0b010, W ), "the east one is lit: the next nearest" );
		assertEquals( 2, PurifyRules.nextBrazier( at( 4, 7 ), STANDS, 0b001, W ) );
		assertEquals( -1, PurifyRules.nextBrazier( at( 10, 7 ), STANDS, 0b111, W ), "all lit: nothing to point at" );
	}

	@Test
	void allLitIsTheFullMask() {
		assertFalse( PurifyRules.allLit( 0 ) );
		assertFalse( PurifyRules.allLit( 0b011 ) );
		assertTrue( PurifyRules.allLit( 0b111 ) );
	}

	// ---- the stun ----

	@Test
	void stunCellIsBesideTheStandNearestTheHero() {
		int stand = at( 5, 2 );
		assertEquals( at( 6, 3 ), PurifyRules.stunCell( pond(), stand, at( 8, 3 ), new boolean[W * H], W ) );
		assertEquals( at( 4, 3 ), PurifyRules.stunCell( pond(), stand, at( 2, 3 ), new boolean[W * H], W ) );
	}

	@Test
	void stunCellSkipsOccupiedCells() {
		boolean[] occupied = new boolean[W * H];
		occupied[at( 6, 3 )] = true;
		int cell = PurifyRules.stunCell( pond(), at( 5, 2 ), at( 8, 3 ), occupied, W );
		assertTrue( cell == at( 5, 3 ) || cell == at( 4, 3 ) );
		assertTrue( pond()[cell] );
	}

	@Test
	void stunCellFallsBackToThePondCellNearestTheHero() {
		boolean[] occupied = new boolean[W * H];
		occupied[at( 4, 3 )] = occupied[at( 5, 3 )] = occupied[at( 6, 3 )] = true;
		int cell = PurifyRules.stunCell( pond(), at( 5, 2 ), at( 8, 4 ), occupied, W );
		assertTrue( cell >= 0 && pond()[cell] && !occupied[cell] );
		for (int c = 0; c < pond().length; c++) {
			if (!pond()[c] || occupied[c]) continue;
			assertTrue( dist( cell, at( 8, 4 ) ) <= dist( c, at( 8, 4 ) ), "nearest free pond cell to the hero" );
		}
	}

	@Test
	void noStunCellWhenThePondIsFullOrMissing() {
		boolean[] occupied = new boolean[W * H];
		java.util.Arrays.fill( occupied, true );
		assertEquals( -1, PurifyRules.stunCell( pond(), at( 5, 2 ), at( 8, 4 ), occupied, W ) );
		assertEquals( -1, PurifyRules.stunCell( new boolean[W * H], at( 5, 2 ), at( 8, 4 ), new boolean[W * H], W ) );
	}

	private static int dist( int a, int b ) {
		int dx = a % W - b % W, dy = a / W - b / W;
		return Math.max( Math.abs( dx ), Math.abs( dy ) ) * 1000 + dx * dx + dy * dy;
	}

	// ---- the braziers' places ----

	@Test
	void missingBraziersComeBackInPhaseTwo() {
		assertArrayEquals( new int[]{ 0, 1, 2 }, PurifyRules.missingBraziers( true, true, new boolean[3] ) );
		assertArrayEquals( new int[]{ 1 }, PurifyRules.missingBraziers( true, true, new boolean[]{ true, false, true } ) );
		assertArrayEquals( new int[0], PurifyRules.missingBraziers( true, true, new boolean[]{ true, true, true } ) );
	}

	@Test
	void aBrazierBlockedByTheHeroAppearsOnceTheStandIsFree() {
		boolean[] present = { true, false, true };
		assertArrayEquals( new int[0], PurifyRules.braziersToPlace( true, true, present, new boolean[]{ false, true, false } ),
				"the hero stands on it: not yet" );
		assertArrayEquals( new int[]{ 1 }, PurifyRules.braziersToPlace( true, true, present, new boolean[3] ), "the hero stepped off" );
		assertArrayEquals( new int[]{ 0, 2 }, PurifyRules.braziersToPlace( true, true, new boolean[]{ false, true, false }, new boolean[3] ) );
		assertArrayEquals( new int[0], PurifyRules.braziersToPlace( false, true, new boolean[3], new boolean[3] ), "never in phase one" );
	}

	@Test
	void noBraziersInPhaseOneOrAfterHerDeath() {
		assertArrayEquals( new int[0], PurifyRules.missingBraziers( false, true, new boolean[3] ) );
		assertArrayEquals( new int[0], PurifyRules.missingBraziers( true, false, new boolean[3] ) );
	}

	// ---- the cleanse ----

	@Test
	void cleansePatchIsStoneWithinTwo() {
		boolean[] stone = new boolean[W * H];
		java.util.Arrays.fill( stone, true );
		stone[at( 6, 4 )] = false;
		int stand = at( 7, 4 );
		int[] patch = PoolRules.patch( stand, W, H, stone, PurifyRules.CLEANSE_RADIUS );
		assertEquals( 24, patch.length, "a 5 by 5 patch of stone less the one wet cell" );
		for (int cell : patch) {
			assertTrue( Math.max( Math.abs( cell % W - 7 ), Math.abs( cell / W - 4 ) ) <= 2 );
			assertTrue( stone[cell] );
		}
	}

	@Test
	void theLastBrazierLeavesHerStunnedUntilSheDies() {
		assertEquals( PurifyRules.STUN_TURNS, PurifyRules.stunTurns( false ) );
		assertTrue( PurifyRules.stunTurns( true ) >= 100, "helpless for as long as it takes to kill her" );
	}
}
