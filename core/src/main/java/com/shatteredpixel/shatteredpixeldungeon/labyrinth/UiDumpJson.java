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

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

//UI inspector: a small JSON writer for the dumps (no library, so it also runs on Android and in tests). Strings are escaped,
//numbers that are not finite become null (JSON has no NaN), whole numbers print without a decimal point and the rest to
//three decimals. Call the begin/end pairs in order; commas are added for you.
final class UiDumpJson {

	private final StringBuilder out = new StringBuilder();
	//one flag per open object or array: has it got a first item yet?
	private final List<Boolean> started = new ArrayList<>();
	private boolean afterName;

	static String quote( String s ) {
		StringBuilder q = new StringBuilder( s.length() + 2 ).append( '"' );
		for (int i = 0; i < s.length(); i++) {
			char c = s.charAt( i );
			boolean pair = Character.isHighSurrogate( c ) && i + 1 < s.length() && Character.isLowSurrogate( s.charAt( i + 1 ) );
			if (pair) {
				q.append( c ).append( s.charAt( ++i ) );
				continue;
			}
			if (Character.isSurrogate( c )) {
				//a lone half of a pair is not valid text: written as an escape so the file stays valid UTF-8 and JSON
				q.append( String.format( Locale.ENGLISH, "\\u%04x", (int)c ) );
				continue;
			}
			switch (c) {
				case '"':  q.append( "\\\"" ); break;
				case '\\': q.append( "\\\\" ); break;
				case '\n': q.append( "\\n" ); break;
				case '\r': q.append( "\\r" ); break;
				case '\t': q.append( "\\t" ); break;
				default:
					if (c < 0x20) q.append( String.format( Locale.ENGLISH, "\\u%04x", (int)c ) );
					else q.append( c );
			}
		}
		return q.append( '"' ).toString();
	}

	private void item() {
		if (afterName) {
			afterName = false;
			return;
		}
		if (!started.isEmpty()) {
			if (started.get( started.size() - 1 )) out.append( ',' );
			started.set( started.size() - 1, true );
		}
	}

	UiDumpJson beginObject() {
		item();
		out.append( '{' );
		started.add( false );
		return this;
	}

	UiDumpJson endObject() {
		started.remove( started.size() - 1 );
		out.append( '}' );
		return this;
	}

	UiDumpJson beginArray() {
		item();
		out.append( '[' );
		started.add( false );
		return this;
	}

	UiDumpJson endArray() {
		started.remove( started.size() - 1 );
		out.append( ']' );
		return this;
	}

	UiDumpJson name( String key ) {
		item();
		out.append( quote( key ) ).append( ':' );
		afterName = true;
		return this;
	}

	UiDumpJson str( String s ) {
		item();
		out.append( quote( s == null ? "" : s ) );
		return this;
	}

	UiDumpJson num( double v ) {
		item();
		if (Double.isNaN( v ) || Double.isInfinite( v )) out.append( "null" );
		else if (v == Math.rint( v ) && Math.abs( v ) < 1e15) out.append( (long)v );
		else out.append( Math.round( v * 1000 ) / 1000.0 );
		return this;
	}

	UiDumpJson bool( boolean b ) {
		item();
		out.append( b );
		return this;
	}

	UiDumpJson nul() {
		item();
		out.append( "null" );
		return this;
	}

	//[x, y, w, h]
	UiDumpJson rect( float[] r ) {
		beginArray();
		for (float v : r) num( v );
		return endArray();
	}

	@Override
	public String toString() {
		return out.toString();
	}
}
