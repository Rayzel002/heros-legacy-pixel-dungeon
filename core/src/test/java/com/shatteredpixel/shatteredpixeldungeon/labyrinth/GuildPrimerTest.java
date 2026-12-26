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

import com.shatteredpixel.shatteredpixeldungeon.labyrinth.GuildPrimer.Card;
import com.watabou.utils.Bundle;

import org.junit.jupiter.api.Test;

class GuildPrimerTest {

	@Test
	void markSeenIsTrueOnlyTheFirstTime() {
		GuildPrimer primer = new GuildPrimer();
		assertTrue( primer.markSeen( Card.HELD ) );
		assertFalse( primer.markSeen( Card.HELD ) );
		assertTrue( primer.markSeen( Card.MOMENTUM ) );
	}

	@Test
	void seenInOrderKeepsTheOrderTheyWereSeen() {
		GuildPrimer primer = new GuildPrimer();
		primer.markSeen( Card.BRANDED );
		primer.markSeen( Card.ESSENCE_FLOOR );
		primer.markSeen( Card.BRANDED );
		assertArrayEquals( new Card[]{ Card.BRANDED, Card.ESSENCE_FLOOR }, primer.seenInOrder() );
	}

	@Test
	void nullCardIsIgnored() {
		GuildPrimer primer = new GuildPrimer();
		assertFalse( primer.markSeen( null ) );
		assertEquals( 0, primer.seenInOrder().length );
	}

	@Test
	void cardsSurviveSaveAndLoad() {
		GuildPrimer primer = new GuildPrimer();
		primer.markSeen( Card.SUBCLASS_ABILITY );
		primer.markSeen( Card.HELD );
		Bundle bundle = new Bundle();
		primer.storeInBundle( bundle );

		GuildPrimer loaded = new GuildPrimer();
		loaded.restoreFromBundle( bundle );

		assertArrayEquals( new Card[]{ Card.SUBCLASS_ABILITY, Card.HELD }, loaded.seenInOrder() );
		assertFalse( loaded.markSeen( Card.HELD ) );
	}

	@Test
	void unknownNameInBundleIsIgnored() {
		Bundle bundle = new Bundle();
		bundle.put( "seen", new String[]{ "HELD", "NO_SUCH_CARD", "BRANDED" } );
		GuildPrimer loaded = new GuildPrimer();
		loaded.restoreFromBundle( bundle );
		assertArrayEquals( new Card[]{ Card.HELD, Card.BRANDED }, loaded.seenInOrder() );
	}

	@Test
	void unknownRiderCardIsSkipped() {
		Bundle bundle = new Bundle();
		bundle.put( "seen", new String[]{ "FIRST_RIDER", "HELD" } );
		GuildPrimer loaded = new GuildPrimer();
		loaded.restoreFromBundle( bundle );
		assertArrayEquals( new Card[]{ Card.HELD }, loaded.seenInOrder() );
	}

	@Test
	void emptyBundleMeansNothingSeen() {
		GuildPrimer loaded = new GuildPrimer();
		loaded.markSeen( Card.HELD );
		loaded.restoreFromBundle( new Bundle() );
		assertEquals( 0, loaded.seenInOrder().length );
	}

	@Test
	void soulPowerCardMarksOnce() {
		GuildPrimer primer = new GuildPrimer();
		assertTrue( primer.markSeen( Card.SOUL_POWER ) );
		assertFalse( primer.markSeen( Card.SOUL_POWER ) );
	}

	@Test
	void hasSeenReportsSoulPower() {
		GuildPrimer primer = new GuildPrimer();
		assertFalse( primer.hasSeen( Card.SOUL_POWER ) );
		primer.markSeen( Card.SOUL_POWER );
		assertTrue( primer.hasSeen( Card.SOUL_POWER ) );
		assertFalse( primer.hasSeen( Card.HELD ) );
		assertFalse( primer.hasSeen( null ) );
	}

	@Test
	void soulPowerSurvivesRoundTrip() {
		GuildPrimer primer = new GuildPrimer();
		primer.markSeen( Card.SOUL_POWER );
		Bundle bundle = new Bundle();
		primer.storeInBundle( bundle );
		GuildPrimer loaded = new GuildPrimer();
		loaded.restoreFromBundle( bundle );
		assertTrue( loaded.hasSeen( Card.SOUL_POWER ) );
	}
}
