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

class CursedPuddleTest {

	@Test
	void aPuddleStartsHiddenAndOnlyShowsOnceRevealed() {
		CursedPuddle puddle = new CursedPuddle();
		assertFalse( puddle.shown );
		puddle.reveal();
		assertTrue( puddle.shown );
	}

	@Test
	void puddleShownRoundTrip() {
		CursedPuddle puddle = new CursedPuddle();
		puddle.set( 42 );
		puddle.reveal();
		Bundle bundle = new Bundle();
		puddle.storeInBundle( bundle );
		assertTrue( bundle.contains( "dm_puddle_shown" ) );
		CursedPuddle loaded = new CursedPuddle();
		loaded.restoreFromBundle( bundle );
		assertTrue( loaded.shown );
		assertEquals( 42, loaded.pos );
		CursedPuddle old = new CursedPuddle();
		old.restoreFromBundle( new Bundle() );
		assertFalse( old.shown, "a puddle saved before the flash was never shown" );
	}
}
