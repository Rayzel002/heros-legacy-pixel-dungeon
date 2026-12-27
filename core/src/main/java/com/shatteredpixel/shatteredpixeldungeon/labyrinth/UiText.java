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

import com.watabou.noosa.BitmapText;

//UI inspector: text that has to fit a width, measured with the real pixel font (its letters are 2 to 6 px wide, so a
//character count is only a guess).
final class UiText {

	private UiText() {}

	interface Measurer {
		float width( String s );
	}

	//The text cut (and ended with "..") until measurer says it is at most maxWidth wide; never below three characters.
	static String cutToFit( String text, Measurer measurer, float maxWidth ) {
		while (measurer.width( text ) > maxWidth && text.length() > 3) {
			text = text.substring( 0, text.length() - ( text.endsWith( ".." ) ? 3 : 1 ) ) + "..";
		}
		return text;
	}

	//Sets t to `text`, cut so it fits maxWidth with the real font; returns the text used.
	static String fit( final BitmapText t, String text, float maxWidth ) {
		String result = cutToFit( text, new Measurer() {
			@Override
			public float width( String s ) {
				t.text( s );
				t.measure();
				return t.width();
			}
		}, maxWidth );
		t.text( result );
		t.measure();
		return result;
	}
}
