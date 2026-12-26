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

//The curse shatters a +0 melee weapon the first time the saint is freed.
class BladeBreakRulesTest {

	@Test
	void theFirstFreeingBreaksAnEquippedPlainMeleeWeapon() {
		assertTrue( BladeBreakRules.breaks( false, true, false, 0 ) );
	}

	@Test
	void aSecondFreeingBreaksNothing() {
		assertFalse( BladeBreakRules.breaks( true, true, false, 0 ) );
	}

	@Test
	void noWeaponMeansNothingBreaks() {
		assertFalse( BladeBreakRules.breaks( false, false, false, 0 ) );
	}

	@Test
	void theMagesStaffIsNeverBroken() {
		assertFalse( BladeBreakRules.breaks( false, true, true, 0 ) );
	}

	@Test
	void anUpgradedWeaponSurvives() {
		assertFalse( BladeBreakRules.breaks( false, true, false, 1 ) );
		assertFalse( BladeBreakRules.breaks( false, true, false, 5 ) );
	}

	@Test
	void aCursedNegativeWeaponStillBreaks() {
		assertTrue( BladeBreakRules.breaks( false, true, false, -2 ) );
	}

	@Test
	void theOutcomeRecordsWhatTheFreeingDidToTheBlade() {
		assertEquals( BladeBreakRules.BROKE, BladeBreakRules.outcome( false, true, false, 0 ) );
		assertEquals( BladeBreakRules.SPARED, BladeBreakRules.outcome( false, true, false, 2 ) );
		assertEquals( BladeBreakRules.NONE, BladeBreakRules.outcome( false, false, false, 0 ) );
		assertEquals( BladeBreakRules.NONE, BladeBreakRules.outcome( true, true, false, 0 ) );
		assertEquals( BladeBreakRules.NONE, BladeBreakRules.outcome( false, true, true, 0 ) );
	}

	@Test
	void anUpgradedWeaponIsReportedAsSparedOnlyOnTheFirstFreeing() {
		assertTrue( BladeBreakRules.spared( false, true, false, 1 ) );
		assertFalse( BladeBreakRules.spared( true, true, false, 1 ) );
		assertFalse( BladeBreakRules.spared( false, true, false, 0 ) );
		assertFalse( BladeBreakRules.spared( false, true, true, 3 ) );
		assertFalse( BladeBreakRules.spared( false, false, false, 3 ) );
	}
}
