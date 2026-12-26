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
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.shatteredpixel.shatteredpixeldungeon.labyrinth.WarriorRules.WarriorPath;

import org.junit.jupiter.api.Test;

class DebugWarriorRulesTest {

	@Test
	void levelsToGainCountsTheStepsUpToTheTarget() {
		assertEquals( 9, DebugWarriorRules.levelsToGain( 1, 10, 30 ) );
		assertEquals( 3, DebugWarriorRules.levelsToGain( 10, 13, 30 ) );
	}

	@Test
	void levelsToGainNeverLowersAndClampsToTheMax() {
		assertEquals( 0, DebugWarriorRules.levelsToGain( 13, 13, 30 ) );
		assertEquals( 0, DebugWarriorRules.levelsToGain( 20, 13, 30 ) );
		assertEquals( 29, DebugWarriorRules.levelsToGain( 1, 99, 30 ) );
		assertEquals( 0, DebugWarriorRules.levelsToGain( 5, 0, 30 ) );
		assertEquals( 0, DebugWarriorRules.levelsToGain( 5, -3, 30 ) );
	}

	@Test
	void targetsHoldBothMilestonesAndAreACopy() {
		int[] targets = DebugWarriorRules.levelTargets();
		assertArrayEquals( new int[]{ 10, 13, 20 }, targets );
		assertEquals( 1, WarriorRules.stage( WarriorBalance.MILESTONE_ONE_LEVEL ) );
		assertEquals( 2, WarriorRules.stage( WarriorBalance.MILESTONE_TWO_LEVEL ) );
		targets[0] = 99;
		assertEquals( 10, DebugWarriorRules.levelTargets()[0] );
	}

	@Test
	void maskRefusalNamesTheReason() {
		assertEquals( "mask_classless", DebugWarriorRules.maskRefusal( false, false ) );
		assertEquals( "mask_held", DebugWarriorRules.maskRefusal( true, true ) );
		assertNull( DebugWarriorRules.maskRefusal( true, false ) );
	}

	@Test
	void boltIsNeverLethalFromFullAfterTheRamHide() {
		for (int ht : new int[]{ 65, 80 }) {
			int bolt = DebugWarriorRules.boltDamage( ht );
			assertTrue( WarriorRules.magicTaken( bolt, true ) < ht );
		}
		assertEquals( 1, DebugWarriorRules.boltDamage( 1 ) );
	}

	@Test
	void boltIsBigEnoughToFireTheBarbarianCap() {
		for (int ht : new int[]{ 65, 80 }) {
			assertTrue( DebugWarriorRules.boltDamage( ht ) > WarriorRules.spellLimit( WarriorPath.BARBARIAN, ht, 0.5f, 2 ) );
		}
	}

	@Test
	void casterStartsAtLeastTwoTilesAway() {
		assertTrue( DebugWarriorRules.SPAWN_STEPS >= 2 );
	}
}
