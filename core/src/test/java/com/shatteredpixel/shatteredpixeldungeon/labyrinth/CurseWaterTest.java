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

class CurseWaterTest {

	@Test
	void aCreatureHidesInCursedWaterUnlessItHoldsSomeone() {
		assertTrue( CurseWater.hides( true, true, false ) );
		assertFalse( CurseWater.hides( true, true, true ), "a latched Lamprey is seen and can be hit" );
	}

	@Test
	void cleansedWaterAndDryGroundHideNothing() {
		assertFalse( CurseWater.hides( true, false, false ) );
		assertFalse( CurseWater.hides( false, true, false ), "dry ground is never cursed water" );
		assertFalse( CurseWater.hides( false, false, false ) );
	}

	@Test
	void healingComesOnceEveryTwoTurnsInCursedWater() {
		assertEquals( 2, CurseWater.HEAL_INTERVAL );
		assertFalse( CurseWater.heals( 0 ) );
		assertFalse( CurseWater.heals( 1 ) );
		assertTrue( CurseWater.heals( 2 ) );
		assertFalse( CurseWater.heals( 3 ) );
		assertTrue( CurseWater.heals( 4 ) );
		assertFalse( CurseWater.heals( -2 ) );
	}

	@Test
	void cleansedWaterBurnsAndOnlyCleansedWater() {
		assertTrue( CurseWater.burns( true, true ) );
		assertFalse( CurseWater.burns( true, false ) );
		assertFalse( CurseWater.burns( false, true ) );
	}

	@Test
	void aBroodLampreyLosesOneHealthEachTurnEvenWhenSlowed() {
		//slowed to half speed it acts every second turn, so each action burns twice as much
		assertEquals( 2, CurseWater.burnPerAction( true, true ) );
		assertEquals( 0, CurseWater.burnPerAction( true, false ) );
		assertEquals( 0, CurseWater.burnPerAction( false, true ) );
	}

	@Test
	void cleansedWaterSlowsToHalfAndNothingElseDoes() {
		assertEquals( 0.5f, CurseWater.speedFactor( true, true ), 0f );
		assertEquals( 1f, CurseWater.speedFactor( true, false ), 0f );
		assertEquals( 1f, CurseWater.speedFactor( false, true ), 0f );
	}

	@Test
	void theBroodHealsOneAtATime() {
		assertEquals( 1, CurseWater.BROOD_HEAL );
		assertEquals( 1, CurseWater.BROOD_BURN );
	}
}
