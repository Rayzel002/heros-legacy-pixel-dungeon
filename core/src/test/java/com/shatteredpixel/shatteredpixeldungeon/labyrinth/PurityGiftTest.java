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

import com.watabou.utils.Bundle;

import org.junit.jupiter.api.Test;

//The priest's bottle: one Purity per arrival, only while the Mother lives, never on top of one the hero already holds.
class PurityGiftTest {

	@Test
	void givesOneWhileSheLivesAndNoneIsHeldOrGiven() {
		assertTrue( PurityGift.gives( true, false, false ) );
	}

	@Test
	void givesNothingOnceSheIsDownOrTheSaintFree() {
		assertFalse( PurityGift.gives( false, false, false ) );
	}

	@Test
	void givesOnlyOncePerArrival() {
		assertFalse( PurityGift.gives( true, true, false ) );
	}

	@Test
	void givesNothingToAHeroWhoHoldsOne() {
		assertFalse( PurityGift.gives( true, false, true ) );
	}

	@Test
	void aBottleOnTheFloorOfTheLairCountsAsHeld() {
		assertTrue( PurityGift.held( 0, 1 ) );
		assertTrue( PurityGift.held( 1, 0 ) );
		assertFalse( PurityGift.held( 0, 0 ) );
		assertFalse( PurityGift.gives( true, false, PurityGift.held( 0, 1 ) ), "dropped, left and returned: no second bottle" );
	}

	@Test
	void theTalkBubbleShowsUntilHeardAndWhileABottleIsOwed() {
		assertTrue( PurityGift.alert( false, false ) );
		assertTrue( PurityGift.alert( false, true ) );
		assertTrue( PurityGift.alert( true, true ) );
		assertFalse( PurityGift.alert( true, false ) );
	}

	@Test
	void theGiftFlagSurvivesASaveAndAnArrivalResetsIt() {
		ChurchPriest priest = new ChurchPriest();
		assertFalse( priest.gifted() );
		priest.markGifted();
		Bundle bundle = new Bundle();
		priest.storeInBundle( bundle );
		ChurchPriest back = new ChurchPriest();
		back.restoreFromBundle( bundle );
		assertTrue( back.gifted() );
		back.resetGift();
		assertFalse( back.gifted() );
		assertEquals( false, new ChurchPriest().gifted() );
	}
}
