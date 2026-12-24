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

import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Albino;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Bandit;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Bat;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.CausticSlime;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Crab;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.FetidRat;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Gnoll;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.GnollExile;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.GnollTrickster;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Goo;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.GreatCrab;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.HermitCrab;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Rat;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Slime;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Snake;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Swarm;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Thief;
import com.shatteredpixel.shatteredpixeldungeon.levels.traps.ConfusionTrap;
import com.shatteredpixel.shatteredpixeldungeon.levels.traps.GnollRockfallTrap;
import com.shatteredpixel.shatteredpixeldungeon.levels.traps.GrippingTrap;
import com.shatteredpixel.shatteredpixeldungeon.levels.traps.PoisonDartTrap;
import com.shatteredpixel.shatteredpixeldungeon.levels.traps.RockfallTrap;
import com.shatteredpixel.shatteredpixeldungeon.levels.traps.ToxicTrap;
import com.shatteredpixel.shatteredpixeldungeon.levels.traps.WornDartTrap;
import org.junit.jupiter.api.Test;

class SewerBaseTest {

	@Test
	void hpMatchesTableExactly() {
		assertEquals( 12, SewerBase.baseHp( 8 ) );
		assertEquals( 6, SewerBase.baseHp( 4 ) );
		assertEquals( 18, SewerBase.baseHp( 12 ) );
		assertEquals( 22, SewerBase.baseHp( 15 ) );
		assertEquals( 75, SewerBase.baseHp( 50 ) );
		assertEquals( 30, SewerBase.baseHp( 20 ) );
	}

	@Test
	void hpFloorsHalves() {
		assertEquals( 22, SewerBase.baseHp( 15 ) );
		assertEquals( 37, SewerBase.baseHp( 25 ) );
		assertEquals( 1, SewerBase.baseHp( 1 ) );
		assertEquals( 0, SewerBase.baseHp( 0 ) );
		assertEquals( -4, SewerBase.baseHp( -4 ) );
	}

	@Test
	void damageAddsTwoToEveryRoll() {
		assertEquals( 3, SewerBase.baseDamage( 1 ) );
		assertEquals( 6, SewerBase.baseDamage( 4 ) );
		assertEquals( 8, SewerBase.baseDamage( 6 ) );
		assertEquals( 9, SewerBase.baseDamage( 7 ) );
		assertEquals( 4, SewerBase.baseDamage( 2 ) );
		assertEquals( 7, SewerBase.baseDamage( 5 ) );
		assertEquals( 0, SewerBase.baseDamage( 0 ) );
		assertEquals( -2, SewerBase.baseDamage( -2 ) );
	}

	@Test
	void gooTableAndPhases() {
		assertEquals( 150, SewerBase.gooHp( 100 ) );
		assertEquals( 3, SewerBase.baseDamage( 1 ) );
		assertEquals( 10, SewerBase.baseDamage( 8 ) );
		assertEquals( 14, SewerBase.baseDamage( 12 ) );
		assertEquals( 26, SewerBase.baseDamage( 24 ) );
	}

	@Test
	void gooStrongerBossesNoDoubleApply() {
		assertEquals( 150, SewerBase.gooHp( 120 ) );
		assertEquals( 150, SewerBase.gooHp( 150 ) );
	}

	@Test
	void cycleStacksOnBase() {
		assertEquals( 14, SewerBase.spawnHp( 8, true, 1 ) );
		assertEquals( 19, SewerBase.spawnHp( 8, true, 4 ) );
		assertEquals( 7, SewerBase.hitDamage( 4, true, 1 ) );
		assertEquals( 9, SewerBase.spawnHp( 8, false, 1 ) );
	}

	@Test
	void cycleZeroBaseOnly() {
		for (int x = 1; x <= 200; x++) {
			assertEquals( SewerBase.baseHp( x ), SewerBase.spawnHp( x, true, 0 ) );
			assertEquals( x + 2, SewerBase.hitDamage( x, true, 0 ) );
		}
	}

	@Test
	void unbasedEqualsCycleScaling() {
		for (int cycle = 0; cycle <= 5; cycle++) {
			for (int v = 1; v <= 100; v++) {
				assertEquals( CycleScaling.scaledHp( v, cycle ), SewerBase.spawnHp( v, false, cycle ) );
				assertEquals( CycleScaling.scaledDamage( v, cycle ), SewerBase.hitDamage( v, false, cycle ) );
			}
		}
	}

	@Test
	void rosterIncludesSewerAndAlts() {
		Class<?>[] roster = { Rat.class, Albino.class, Snake.class, Gnoll.class, GnollExile.class, Crab.class,
				HermitCrab.class, Swarm.class, Slime.class, CausticSlime.class, Thief.class, Bandit.class, Goo.class };
		for (Class<?> c : roster) {
			assertTrue( SewerBase.onRoster( c ), c.getSimpleName() );
		}
	}

	@Test
	void rosterExcludesCustomAndQuestMobs() {
		Class<?>[] others = { Lamprey.class, RamBeetle.class, BrandTick.class, FetidRat.class, GnollTrickster.class,
				GreatCrab.class, Bat.class };
		for (Class<?> c : others) {
			assertFalse( SewerBase.onRoster( c ), c.getSimpleName() );
		}
	}

	@Test
	void appliesOnlyToRegionZeroTrackedEnemies() {
		assertTrue( SewerBase.applies( true, 0, true, true, true ) );
		assertFalse( SewerBase.applies( true, 1, true, true, true ) );
		assertFalse( SewerBase.applies( false, 0, true, true, true ) );
		assertFalse( SewerBase.applies( true, 0, false, true, true ) );
		assertFalse( SewerBase.applies( true, 0, true, false, true ) );
		assertFalse( SewerBase.applies( true, 0, true, true, false ) );
	}

	@Test
	void trapHitEqualsTwoAddedBeforeArmour() {
		for (int raw = 4; raw <= 18; raw++) {
			for (int dr = 0; dr <= 12; dr++) {
				assertEquals( (raw + 2) - dr, SewerBase.trapHit( raw - dr, true ) );
			}
		}
	}

	@Test
	void wornDartRangeIsSixToTen() {
		assertEquals( 6, SewerBase.trapHit( 4, true ) );
		assertEquals( 10, SewerBase.trapHit( 8, true ) );
	}

	@Test
	void trapHitKeepsFullBlockHarmless() {
		assertEquals( -1, SewerBase.trapHit( -3, true ) );
		assertEquals( 0, SewerBase.trapHit( -2, true ) );
	}

	@Test
	void trapHitOffWhenNotApplies() {
		assertEquals( 7, SewerBase.trapHit( 7, false ) );
		assertEquals( -3, SewerBase.trapHit( -3, false ) );
	}

	@Test
	void trapDepthAddsThreeInCycleZero() {
		for (int d = 1; d <= 4; d++) {
			assertEquals( d + 3, SewerBase.trapDepth( d, true, 0 ) );
		}
	}

	@Test
	void trapDepthAddsOnePerCycle() {
		assertEquals( 6, SewerBase.trapDepth( 2, true, 1 ) );
		assertEquals( 7, SewerBase.trapDepth( 2, true, 2 ) );
		assertEquals( 9, SewerBase.trapDepth( 2, true, 4 ) );
	}

	@Test
	void trapDepthClampsCycle() {
		assertEquals( 9, SewerBase.trapDepth( 2, true, 99 ) );
		assertEquals( 5, SewerBase.trapDepth( 2, true, -3 ) );
	}

	@Test
	void trapDepthOffWhenNotApplies() {
		assertEquals( 2, SewerBase.trapDepth( 2, false, 3 ) );
	}

	@Test
	void trapsApplyOnlyTrackedRegionZero() {
		assertTrue( SewerBase.trapsApply( true, 0 ) );
		assertFalse( SewerBase.trapsApply( false, 0 ) );
		assertFalse( SewerBase.trapsApply( true, 1 ) );
		assertFalse( SewerBase.trapsApply( true, -1 ) );
	}

	@Test
	void trapUsesDepthExcludesRockfall() {
		assertFalse( SewerBase.trapUsesDepth( RockfallTrap.class ) );
		assertFalse( SewerBase.trapUsesDepth( GnollRockfallTrap.class ) );
		assertTrue( SewerBase.trapUsesDepth( GrippingTrap.class ) );
		assertTrue( SewerBase.trapUsesDepth( ToxicTrap.class ) );
		assertTrue( SewerBase.trapUsesDepth( ConfusionTrap.class ) );
		assertTrue( SewerBase.trapUsesDepth( PoisonDartTrap.class ) );
		assertTrue( SewerBase.trapUsesDepth( WornDartTrap.class ) );
	}
}
