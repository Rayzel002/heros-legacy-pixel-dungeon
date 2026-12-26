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

import java.util.List;

//The town church's Cudgel: once per character, after the saint is freed.
class ChurchGiftTest {

	@Test
	void nothingBeforeTheSaintIsFreed() {
		assertFalse( ChurchGift.gives( false, false ) );
	}

	@Test
	void oneGiftAfterTheFreeing() {
		assertTrue( ChurchGift.gives( true, false ) );
	}

	@Test
	void neverASecondGift() {
		assertFalse( ChurchGift.gives( true, true ) );
	}

	@Test
	void theGiftIsTheCudgelKey() {
		assertEquals( "Cudgel", ChurchGift.ITEM );
	}

	@Test
	void theTownTalkIsOneSequence() {
		assertEquals( List.of( "line_gift", "line_after" ), ChurchGift.townPages( true, true ) );
		assertEquals( List.of( "line_after" ), ChurchGift.townPages( true, false ) );
		assertEquals( List.of( "line" ), ChurchGift.townPages( false, false ) );
	}

	@Test
	void bubbleOnlyWhileTheGiftIsOwed() {
		assertTrue( ChurchGift.alert( true, false ) );
		assertFalse( ChurchGift.alert( false, false ) );
		assertFalse( ChurchGift.alert( true, true ) );
	}
}
