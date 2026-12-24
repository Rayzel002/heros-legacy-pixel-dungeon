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
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClass;

import org.junit.jupiter.api.Test;

class ClassPathRulesTest {

	@Test
	void theKitComesOnlyFromAHornfatherCore() {
		assertTrue( ClassPathRules.grantsKit( false, true, BeastKind.HORNFATHER.lair() ) );
		for (BeastKind kind : BeastKind.values()) {
			if (kind != BeastKind.HORNFATHER) assertFalse( ClassPathRules.grantsKit( false, true, kind.lair() ) );
		}
		assertFalse( ClassPathRules.grantsKit( false, true, -1 ) );
	}

	@Test
	void theKitComesOnceAndNotBeforeTheSanctuaryIsDone() {
		assertFalse( ClassPathRules.grantsKit( true, true, 0 ) );
		assertFalse( ClassPathRules.grantsKit( false, false, 0 ) );
	}

	@Test
	void anOldSaveWithAHornfatherCoreAndNoKitGetsItOnce() {
		assertTrue( ClassPathRules.grantsKit( false, true, 0 ) );
		assertFalse( ClassPathRules.grantsKit( true, true, 0 ) );
	}

	@Test
	void theKeeperTeachesTheClassOnlyAfterACoreOfABuiltRoute() {
		assertEquals( "WARRIOR", ClassPathRules.classTalk( true, BeastKind.HORNFATHER.lair() ) );
		assertNull( ClassPathRules.classTalk( false, BeastKind.HORNFATHER.lair() ) );
		assertNull( ClassPathRules.classTalk( true, -1 ) );
		for (BeastKind kind : BeastKind.values()) {
			if (kind != BeastKind.HORNFATHER) assertNull( ClassPathRules.classTalk( true, kind.lair() ) );
		}
	}

	@Test
	void theStonesFallFromTheHornfatherOnceAndFromNoOtherBeast() {
		assertTrue( ClassPathRules.dropsStones( false, BeastKind.HORNFATHER.lair() ) );
		assertFalse( ClassPathRules.dropsStones( true, BeastKind.HORNFATHER.lair() ) );
		for (BeastKind kind : BeastKind.values()) {
			if (kind != BeastKind.HORNFATHER) assertFalse( ClassPathRules.dropsStones( false, kind.lair() ) );
		}
		assertFalse( ClassPathRules.dropsStones( false, -1 ) );
	}

	@Test
	void theKitIsStonesAndSealAndTheKnownThingsAreHealingAndRage() {
		assertArrayEquals( new String[]{ "ThrowingStone", "BrokenSeal" }, ClassPathRules.kitKeys() );
		assertArrayEquals( new String[]{ "PotionOfHealing", "ScrollOfRage" }, ClassPathRules.knownKeys() );
	}

	@Test
	void theSealGoesOnArmourWhenThereIsUnsealedArmourAndLoosePerhapsOtherwise() {
		assertEquals( ClassPathRules.Seal.AFFIX, ClassPathRules.sealPlacement( true, false ) );
		assertEquals( ClassPathRules.Seal.LOOSE, ClassPathRules.sealPlacement( false, false ) );
		assertEquals( ClassPathRules.Seal.LOOSE, ClassPathRules.sealPlacement( true, true ) );
		assertEquals( ClassPathRules.Seal.LOOSE, ClassPathRules.sealPlacement( false, true ) );
	}

	@Test
	void theGuildOffersTheWarriorOnlyAfterTheGooForAHornfatherCoreWithNoClass() {
		assertEquals( "WARRIOR", ClassPathRules.offeredClass( false, true, 0 ) );
		assertNull( ClassPathRules.offeredClass( false, false, 0 ) );
		assertNull( ClassPathRules.offeredClass( true, true, 0 ) );
		assertNull( ClassPathRules.offeredClass( false, true, -1 ) );
	}

	@Test
	void aBeastWhoseRoadIsNotBuiltOffersNothing() {
		for (int lair = 1; lair < SanctuaryRules.LAIRS; lair++) {
			assertNull( ClassPathRules.offeredClass( false, true, lair ) );
		}
	}

	@Test
	void everyBuiltRouteIsAHeroClass() {
		for (String route : ClassPathRules.BUILT_ROUTES) {
			assertEquals( route, HeroClass.valueOf( route ).name() );
		}
	}
}
