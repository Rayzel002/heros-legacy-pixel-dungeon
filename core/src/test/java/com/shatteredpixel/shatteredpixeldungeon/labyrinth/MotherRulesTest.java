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
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class MotherRulesTest {

	@Test
	void hpIsSeventy() {
		assertEquals( 70, MotherRules.HP );
		assertEquals( 70, BeastKind.DROWNED_MOTHER.hp() );
	}

	@Test
	void phaseTwoStartsAtHalfTheMaximum() {
		assertEquals( 35, MotherRules.phaseTwoHp( 70 ) );
		assertEquals( 25, MotherRules.phaseTwoHp( 51 ) );
	}

	@Test
	void chunksWakeHerOnTheThirdBlow() {
		assertEquals( 12, MotherRules.phaseOneChunk( 70 ) );
		int hp = 70;
		int[] expected = { 58, 46, 35 };
		for (int blow = 0; blow < 3; blow++) {
			hp -= MotherRules.phaseOneDamage( 4, hp, 70 );
			assertEquals( expected[blow], hp, "after blow " + ( blow + 1 ) );
		}
		assertEquals( MotherRules.phaseTwoHp( 70 ), hp, "the third blow lands exactly on the half that wakes her" );
		assertEquals( 0, MotherRules.phaseOneDamage( 4, hp, 70 ), "nothing more in phase one" );
	}

	@Test
	void everyBlowCostsTheSameWhateverTheWeapon() {
		assertEquals( 12, MotherRules.phaseOneDamage( 1, 70, 70 ) );
		assertEquals( 12, MotherRules.phaseOneDamage( 40, 70, 70 ) );
		assertEquals( 11, MotherRules.phaseOneDamage( 5, 46, 70 ), "the last chunk stops at half" );
		assertEquals( 0, MotherRules.phaseOneDamage( 5, 20, 70 ), "never below half, even if she somehow is" );
	}

	@Test
	void zeroDamageIsNoHit() {
		assertEquals( 0, MotherRules.phaseOneDamage( 0, 70, 70 ) );
		assertEquals( 0, MotherRules.phaseOneDamage( -3, 70, 70 ) );
	}

	private static final int W = 12;
	private static final int H = 12;

	private static int at( int x, int y ) {
		return y * W + x;
	}

	//A round pond like hers, radius 2 around (5,5), on a 12 by 12 map.
	private static boolean[] pond() {
		boolean[] pond = new boolean[W * H];
		for (int y = 0; y < H; y++) {
			for (int x = 0; x < W; x++) pond[at( x, y )] = ( x - 5 ) * ( x - 5 ) + ( y - 5 ) * ( y - 5 ) <= 5;
		}
		return pond;
	}

	private static int cheb( int a, int b ) {
		return Math.max( Math.abs( a % W - b % W ), Math.abs( a / W - b / W ) );
	}

	@Test
	void nearestPondCellIsTheEdgeFacingTheHero() {
		assertEquals( at( 7, 5 ), MotherRules.nearestPondCell( pond(), W, at( 9, 5 ) ), "east of the pond" );
		assertEquals( at( 5, 3 ), MotherRules.nearestPondCell( pond(), W, at( 5, 1 ) ), "north of the pond" );
		assertEquals( at( 3, 5 ), MotherRules.nearestPondCell( pond(), W, at( 0, 5 ) ), "west of the pond" );
		assertEquals( -1, MotherRules.nearestPondCell( new boolean[W * H], W, at( 9, 5 ) ), "no pond" );
		assertEquals( at( 7, 5 ), MotherRules.nearestPondCell( pond(), W, at( 8, 5 ) ) );
	}

	@Test
	void edgeStoneTouchesThePondButIsNotInIt() {
		assertTrue( MotherRules.edgeStone( pond(), W, at( 8, 5 ) ) );
		assertFalse( MotherRules.edgeStone( pond(), W, at( 10, 5 ) ), "two cells from the water" );
		assertFalse( MotherRules.edgeStone( pond(), W, at( 5, 5 ) ), "in the water" );
		assertFalse( MotherRules.edgeStone( pond(), W, -1 ) );
		assertFalse( MotherRules.edgeStone( pond(), W, at( 0, 0 ) ) );
	}

	@Test
	void dragStepPullsTheHeroIntoHerOldCell() {
		int her = at( 7, 5 ), hero = at( 8, 5 );
		int to = MotherRules.dragStep( pond(), W, her, hero, new boolean[W * H] );
		assertTrue( to >= 0 );
		assertTrue( pond()[to], "she stays in the water" );
		assertEquals( 1, cheb( her, to ), "one step" );
		assertTrue( cheb( to, hero ) >= 2, "so the hero is no longer beside her and is pulled into her old cell" );
		assertEquals( 1, cheb( to, her ), "and her old cell is still beside her" );
	}

	@Test
	void dragStepNeverEndsNextToTheHero() {
		boolean[] pond = pond();
		for (int hero = 0; hero < pond.length; hero++) {
			if (pond[hero]) continue;
			for (int her = 0; her < pond.length; her++) {
				if (!pond[her] || cheb( her, hero ) != 1) continue;
				int to = MotherRules.dragStep( pond, W, her, hero, new boolean[W * H] );
				if (to >= 0) assertTrue( cheb( to, hero ) >= 2, "her " + her + " hero " + hero );
			}
		}
	}

	@Test
	void dragStepGoesToTheNeighbourFarthestFromTheHero() {
		int her = at( 7, 5 ), hero = at( 8, 5 );
		assertEquals( at( 6, 4 ), MotherRules.dragStep( pond(), W, her, hero, new boolean[W * H] ), "farthest by distance, the lowest cell on a tie" );
	}

	@Test
	void dragStepSkipsOccupiedCellsAndGivesUpWithNoneFree() {
		int her = at( 7, 5 ), hero = at( 8, 5 );
		boolean[] occupied = new boolean[W * H];
		occupied[at( 6, 5 )] = true;
		int to = MotherRules.dragStep( pond(), W, her, hero, occupied );
		assertTrue( to >= 0 && to != at( 6, 5 ) && cheb( to, hero ) >= 2 );
		boolean[] pond = pond();
		java.util.Arrays.fill( occupied, true );
		assertEquals( -1, MotherRules.dragStep( pond, W, her, hero, occupied ) );
	}

	@Test
	void noDragWhenTheHeroIsInWater() {
		assertEquals( -1, MotherRules.dragStep( pond(), W, at( 5, 5 ), at( 6, 5 ), new boolean[W * H] ) );
	}

	@Test
	void noDragWhenSheIsNotBesideTheHero() {
		assertEquals( -1, MotherRules.dragStep( pond(), W, at( 5, 5 ), at( 9, 5 ), new boolean[W * H] ) );
	}

	@Test
	void gripOnlyFromEdgeStone() {
		assertTrue( MotherRules.canGrip( true, true, false, false, false, false ) );
		assertFalse( MotherRules.canGrip( false, true, false, false, false, false ), "not on the edge, or in the water" );
		assertFalse( MotherRules.canGrip( true, false, false, false, false, false ), "still cooling down" );
	}

	@Test
	void noGripOnAParalysedOrHeldHero() {
		assertFalse( MotherRules.canGrip( true, true, true, false, false, false ) );
		assertFalse( MotherRules.canGrip( true, true, false, true, false, false ) );
	}

	@Test
	void noGripWhileSheIsBusy() {
		assertFalse( MotherRules.canGrip( true, true, false, false, true, false ) );
	}

	@Test
	void noGripWhileABeamIsCharging() {
		assertFalse( MotherRules.canGrip( true, true, false, false, false, true ) );
	}

	@Test
	void drainDoublesInWater() {
		assertEquals( 1, MotherRules.DRAIN );
		assertEquals( 2, MotherRules.DRAIN_WATER );
		assertTrue( MotherRules.DRAIN < LampreyRules.DRAIN, "her hold has its own, gentler number" );
		assertEquals( MotherRules.DRAIN, MotherRules.drainFor( false ) );
		assertEquals( MotherRules.DRAIN_WATER, MotherRules.drainFor( true ) );
		assertEquals( 2 * MotherRules.DRAIN, MotherRules.DRAIN_WATER );
	}

	@Test
	void hiddenUnlessHoldingStunnedOrReadyAtTheEdge() {
		assertTrue( MotherRules.hiddenInPhaseTwo( false, false, false, false ) );
		assertFalse( MotherRules.hiddenInPhaseTwo( true, false, false, false ), "holding" );
		assertFalse( MotherRules.hiddenInPhaseTwo( false, true, false, false ), "stunned" );
		assertFalse( MotherRules.hiddenInPhaseTwo( false, false, true, false ), "about to grip" );
	}

	@Test
	void latchCooldownOutlastsTheWayOffTheEdge() {
		//one step out of the water, then two turns crippled (half speed): she must not be able to grip again before that
		assertTrue( MotherRules.LATCH_COOLDOWN >= 1 + 2 );
		assertEquals( 4, MotherRules.LATCH_COOLDOWN );
	}

	@Test
	void sheCannotDieBeforeTheLastBrazierIsLit() {
		assertEquals( 9, MotherRules.floorDamage( 9, 20, false ) );
		assertEquals( 19, MotherRules.floorDamage( 25, 20, false ), "a killing blow leaves her at 1 HP" );
		assertEquals( 19, MotherRules.floorDamage( 20, 20, false ) );
		assertEquals( 0, MotherRules.floorDamage( 5, 1, false ), "already at 1 HP" );
		assertEquals( 0, MotherRules.floorDamage( -3, 20, false ) );
	}

	@Test
	void onceTheLastBrazierIsLitSheCanDie() {
		assertEquals( 25, MotherRules.floorDamage( 25, 20, true ) );
	}

	@Test
	void revealsOnlyForASightedLivingHeroInTheArena() {
		assertTrue( MotherRules.revealsArena( true, false, true ) );
		assertFalse( MotherRules.revealsArena( false, false, true ), "outside the arena nothing is revealed" );
		assertFalse( MotherRules.revealsArena( true, true, true ), "a blinded hero sees nothing" );
		assertFalse( MotherRules.revealsArena( true, false, false ), "a dead hero sees nothing" );
		assertEquals( 12, MotherRules.ARENA_VIEW );
	}

	@Test
	void drinkIsSeenByImmunityRising() {
		assertTrue( MotherRules.drankPurity( 1, 0, false, 0f, true, 20f ), "one fewer bottle and the immunity is new" );
		assertTrue( MotherRules.drankPurity( 2, 1, true, 5f, true, 25f ), "drunk again while immune: the clock rose" );
	}

	@Test
	void dropOrThrowIsNotADrink() {
		assertFalse( MotherRules.drankPurity( 1, 0, false, 0f, false, 0f ), "a bottle gone and no immunity: dropped or thrown" );
		assertFalse( MotherRules.drankPurity( 1, 0, true, 9f, true, 8f ), "immunity only ran down" );
		assertFalse( MotherRules.drankPurity( 1, 1, false, 0f, true, 20f ), "immunity from elsewhere, no bottle gone" );
		assertFalse( MotherRules.drankPurity( 0, 1, false, 0f, true, 20f ), "a bottle picked up is not a drink" );
	}

	@Test
	void purityDealsHalfButNeverKills() {
		assertEquals( 35, MotherRules.purityDamage( 70, 70 ) );
		assertEquals( 10, MotherRules.purityDamage( 17, 20 ), "half of her maximum" );
		assertEquals( 4, MotherRules.purityDamage( 5, 70 ), "she keeps 1 HP" );
		assertEquals( 0, MotherRules.purityDamage( 1, 70 ), "already at 1 HP: nothing to take" );
		assertEquals( 0, MotherRules.purityDamage( 0, 70 ) );
	}

	@Test
	void theWarningLastsAsLongAsTheHerosLastAction() {
		assertEquals( 1, MotherRules.warnTurns( 0f ) );
		assertEquals( 1, MotherRules.warnTurns( 1f ) );
		assertEquals( 2, MotherRules.warnTurns( 1.5f ) );
		assertEquals( 3, MotherRules.warnTurns( 3f ) );
		assertEquals( 1, MotherRules.warnTurns( -2f ) );
	}

	@Test
	void survivesLethalBlowBeforeAllLit() {
		for (int dmg : new int[]{ 1, 19, 20, 21, 500, Integer.MAX_VALUE / 2 }) {
			assertTrue( MotherRules.floorDamage( dmg, 20, false ) <= 19, "any blow leaves her at least 1 HP: " + dmg );
		}
		assertTrue( MotherRules.deathBlocked( true, false ), "awake, braziers still unlit: she cannot die, whatever multiplies the blow" );
		assertFalse( MotherRules.deathBlocked( true, true ), "the last brazier is lit" );
		assertFalse( MotherRules.deathBlocked( false, false ), "phase one has its own chunks" );
	}

	@Test
	void offPondSheReturnsToTheNearestPondCell() {
		boolean[] none = new boolean[W * H];
		assertEquals( at( 7, 5 ), MotherRules.nearestFreePondCell( pond(), W, at( 8, 5 ), none ) );
		assertEquals( at( 3, 5 ), MotherRules.nearestFreePondCell( pond(), W, at( 1, 5 ), none ) );
		boolean[] occupied = new boolean[W * H];
		occupied[at( 7, 5 )] = true;
		assertEquals( at( 7, 4 ), MotherRules.nearestFreePondCell( pond(), W, at( 8, 5 ), occupied ), "round whoever is in the way" );
		java.util.Arrays.fill( occupied, true );
		assertEquals( -1, MotherRules.nearestFreePondCell( pond(), W, at( 8, 5 ), occupied ) );
		assertEquals( -1, MotherRules.nearestFreePondCell( new boolean[W * H], W, at( 8, 5 ), none ) );
	}

	@Test
	void everyCellSheIsSentToIsWater() {
		boolean[] pond = pond();
		boolean[] none = new boolean[W * H];
		for (int hero = 0; hero < pond.length; hero++) {
			int goal = MotherRules.nearestPondCell( pond, W, hero );
			assertTrue( goal >= 0 && pond[goal], "closest shore cell is water, hero " + hero );
			int back = MotherRules.nearestFreePondCell( pond, W, hero, none );
			assertTrue( back >= 0 && pond[back], "the way back is water, from " + hero );
			if (MotherRules.edgeStone( pond, W, hero )) {
				for (int her = 0; her < pond.length; her++) {
					int to = MotherRules.dragStep( pond, W, her, hero, none );
					if (to >= 0) assertTrue( pond[to], "drag lands in water" );
				}
			}
		}
	}

	@Test
	void afterTheLastBrazierSheNeverHidesAndCanAlwaysBeStruck() {
		assertFalse( MotherRules.hiddenInPhaseTwo( false, false, false, true ), "no more hiding once all are lit" );
		assertTrue( MotherRules.hiddenInPhaseTwo( false, false, false, false ), "before that she hides" );
		assertFalse( MotherRules.untouchable( true, false, true, true ), "a submerged buff left over cannot shield her after the last" );
		assertTrue( MotherRules.untouchable( true, false, true, false ), "hidden in phase two, braziers unlit" );
		assertTrue( MotherRules.untouchable( false, false, false, false ), "caged" );
		assertFalse( MotherRules.untouchable( false, true, false, false ), "the seal's lash reaches her" );
	}
}
