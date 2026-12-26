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

import java.util.Collections;
import java.util.EnumMap;
import java.util.Map;

class EssenceBalanceTest {

	@Test
	void midpointRoundsHalfUp() {
		assertEquals( 6, EssenceBalance.midpoint( 4, 8 ) );
		assertEquals( 2, EssenceBalance.midpoint( 1, 2 ) );
		assertEquals( 1, EssenceBalance.midpoint( 1, 1 ) );
		assertEquals( 5, EssenceBalance.midpoint( 4, 5 ) );
		assertEquals( 12, EssenceBalance.midpoint( 9, 15 ) );
	}

	@Test
	void utilityEssencesCarryNoStats() {
		for (EssenceType type : EssenceType.values()) {
			if (BeastKind.ofAspect( type ) != null) continue;
			assertFalse( EssenceBalance.carriesStats( type ), type.id() );
			assertEquals( EssenceStats.ZERO, EssenceBalance.statsOf( type ), type.id() );
		}
	}

	@Test
	void beastAspectsKeepTheirLean() {
		for (EssenceType type : EssenceType.values()) {
			if (BeastKind.ofAspect( type ) == null) continue;
			assertTrue( EssenceBalance.carriesStats( type ), type.id() );
			EssenceGrade grade = type.source().grade;
			EssenceStats stats = EssenceBalance.statsOf( type );
			for (EssenceStat stat : EssenceStat.values()) {
				int count = Collections.frequency( type.lines(), stat );
				boolean penalised = type.penalty() == stat && grade.hasPenalty();
				boolean percent = EssenceStatRules.isPercent( stat );
				int line = percent ? 1 : EssenceBalance.midpoint( grade.min( stat ), grade.max( stat ) );
				int penalty = percent ? 1 : EssenceBalance.midpoint( grade.penaltyMin(), grade.penaltyMax() );
				int expected = count * line - ( penalised ? penalty : 0 );
				assertEquals( expected, stats.get( stat ), type.id() + " " + stat );
			}
		}
	}

	@Test
	void penaltyIsNegativeOnListedStatOnly() {
		EssenceStats bulwark = EssenceBalance.statsOf( EssenceType.HORNFATHER_BULWARK );
		assertTrue( bulwark.get( EssenceStat.ARMOR ) > 0 );
		assertTrue( bulwark.get( EssenceStat.HP ) > 0 );
		assertEquals( -1, bulwark.get( EssenceStat.EVASION ) );
		assertEquals( 0, bulwark.get( EssenceStat.ACCURACY ) );
		assertEquals( 0, bulwark.get( EssenceStat.DAMAGE ) );
	}

	@Test
	void doubleLineSums() {
		assertEquals( 2, EssenceBalance.statsOf( EssenceType.DROWNED_CLING ).get( EssenceStat.EVASION ) );
	}

	@Test
	void noPenaltyWhenNoneListed() {
		for (EssenceType type : new EssenceType[]{ EssenceType.DROWNED_CLING }) {
			for (EssenceStat stat : EssenceStat.values()) {
				assertTrue( EssenceBalance.statsOf( type ).get( stat ) >= 0, type.id() + " " + stat );
			}
		}
	}

	@Test
	void sameTypeSameStats() {
		for (EssenceType type : EssenceType.values()) {
			assertEquals( EssenceBalance.statsOf( type ), EssenceBalance.statsOf( type ), type.id() );
		}
	}

	@Test
	void overrideWins() {
		Map<EssenceType, EssenceStats> overrides = new EnumMap<>( EssenceType.class );
		EssenceStats tuned = EssenceStats.of( 1, 2, 3, 4, 5 );
		overrides.put( EssenceType.HORNFATHER_BULWARK, tuned );
		overrides.put( EssenceType.GNOLL_TAN, tuned );
		assertEquals( tuned, EssenceBalance.statsOf( EssenceType.HORNFATHER_BULWARK, overrides ) );
		assertEquals( EssenceStats.ZERO, EssenceBalance.statsOf( EssenceType.GNOLL_TAN, overrides ) );
		assertEquals( EssenceBalance.defaultStats( EssenceType.HORNFATHER_CHARGING ),
				EssenceBalance.statsOf( EssenceType.HORNFATHER_CHARGING, overrides ) );
	}

	@Test
	void itemAndSlotShowTheTableStats() {
		EssenceItem item = new EssenceItem( EssenceType.HORNFATHER_BULWARK, 50 );
		assertEquals( EssenceBalance.statsOf( EssenceType.HORNFATHER_BULWARK ), item.stats() );
		assertEquals( EssenceBalance.statsOf( EssenceType.HORNFATHER_BULWARK ),
				new EssenceSlot( EssenceType.HORNFATHER_BULWARK ).stats() );
	}
}
