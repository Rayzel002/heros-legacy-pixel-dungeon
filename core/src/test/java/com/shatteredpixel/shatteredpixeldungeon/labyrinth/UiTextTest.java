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
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class UiTextTest {

	//a font where i and l are 2 wide, m and w are 6 wide, everything else 4, with tracking -1 between letters
	private static final UiText.Measurer FONT = s -> {
		float w = 0;
		for (int i = 0; i < s.length(); i++) {
			char c = s.charAt( i );
			w += c == 'i' || c == 'l' || c == ' ' ? 2 : c == 'm' || c == 'w' ? 6 : 4;
		}
		return s.isEmpty() ? 0 : w - ( s.length() - 1 );
	};

	@Test
	void textThatFitsIsLeftAlone() {
		assertEquals( "hello", UiText.cutToFit( "hello", FONT, 100 ) );
	}

	@Test
	void textThatIsTooWideIsCutAndEndsWithTwoDots() {
		String cut = UiText.cutToFit( "a long line of text that cannot fit", FONT, 40 );
		assertTrue( cut.endsWith( ".." ), cut );
		assertTrue( FONT.width( cut ) <= 40, cut );
		assertTrue( cut.length() > 3, cut );
	}

	@Test
	void narrowLettersGetMoreCharactersThanWideOnes() {
		String narrow = UiText.cutToFit( "illllllllllllllllllll", FONT, 30 );
		String wide = UiText.cutToFit( "mwmwmwmwmwmwmwmwmwmwm", FONT, 30 );
		assertTrue( narrow.length() > wide.length() );
	}

	@Test
	void itAlwaysTerminatesEvenWhenNothingCanFit() {
		assertTrue( UiText.cutToFit( "abcdefgh", FONT, 0 ).length() <= 3 );
		assertEquals( "", UiText.cutToFit( "", FONT, 0 ) );
	}

	@Test
	void anAlreadyShortTextWiderThanTheLimitIsLeftAtThreeCharacters() {
		String s = UiText.cutToFit( "mmm", FONT, 1 );
		assertEquals( "mmm", s );
	}
}
