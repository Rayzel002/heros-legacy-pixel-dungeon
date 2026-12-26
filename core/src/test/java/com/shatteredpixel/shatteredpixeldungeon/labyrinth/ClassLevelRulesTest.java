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

import org.junit.jupiter.api.Test;

//The class level: talent tiers fill by levels since the class was inherited, not by hero level.
class ClassLevelRulesTest {

	@Test
	void talentLevelStartsAtOneOnGrant() {
		assertEquals( 1, ClassLevelRules.talentLevel( 5, 5 ) );
		assertEquals( 1, ClassLevelRules.talentLevel( 1, 1 ) );
	}

	@Test
	void talentLevelCountsLevelsSinceGrant() {
		assertEquals( 2, ClassLevelRules.talentLevel( 6, 5 ) );
		assertEquals( 4, ClassLevelRules.talentLevel( 8, 5 ) );
		assertEquals( 20, ClassLevelRules.talentLevel( 20, 1 ) );
	}

	@Test
	void classlessUsesHeroLevel() {
		//no grant yet (or an old save): the hero level stands, so nothing already earned is lost
		assertEquals( 7, ClassLevelRules.talentLevel( 7, 0 ) );
		assertEquals( 1, ClassLevelRules.talentLevel( 1, 0 ) );
	}

	@Test
	void oldSaveWithoutGrantLevelKeepsCounts() {
		//a classed hero from before this rule has grant level 0: same counts as Shattered, so spent points never
		//exceed what is available
		for (int lvl = 1; lvl <= 30; lvl++) {
			assertEquals( lvl, ClassLevelRules.talentLevel( lvl, 0 ) );
		}
	}

	@Test
	void neverBelowOne() {
		assertEquals( 1, ClassLevelRules.talentLevel( 3, 9 ) );
		assertEquals( 1, ClassLevelRules.talentLevel( 0, 0 ) );
		assertEquals( 4, ClassLevelRules.talentLevel( 4, -2 ), "a bad saved grant level counts as none" );
	}
}
