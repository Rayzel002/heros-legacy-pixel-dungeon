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

import com.badlogic.gdx.utils.JsonReader;
import com.badlogic.gdx.utils.JsonValue;

import org.junit.jupiter.api.Test;

class UiDumpJsonTest {

	@Test
	void stringsAreEscapedForJson() {
		assertEquals( "\"a\\\"b\\\\c\\nd\\te\"", UiDumpJson.quote( "a\"b\\c\nd\te" ) );
		assertEquals( "\"\\u0001\"", UiDumpJson.quote( "\u0001" ) );
		assertEquals( "\"naive \u00e9 \u4e2d\"", UiDumpJson.quote( "naive \u00e9 \u4e2d" ) );
	}

	@Test
	void notANumberAndInfinityBecomeNull() {
		UiDumpJson j = new UiDumpJson();
		j.beginArray().num( Double.NaN ).num( Double.POSITIVE_INFINITY ).num( Double.NEGATIVE_INFINITY ).num( 1.5 ).endArray();
		assertEquals( "[null,null,null,1.5]", j.toString() );
	}

	@Test
	void wholeNumbersHaveNoDecimalPoint() {
		UiDumpJson j = new UiDumpJson();
		j.beginArray().num( 3 ).num( -2.0 ).num( 0.25 ).endArray();
		assertEquals( "[3,-2,0.25]", j.toString() );
	}

	@Test
	void objectsAndArraysGetTheirCommas() {
		UiDumpJson j = new UiDumpJson();
		j.beginObject().name( "a" ).num( 1 ).name( "b" ).beginArray().str( "x" ).bool( true ).nul().endArray()
				.name( "c" ).beginObject().name( "d" ).str( "e" ).endObject().endObject();
		assertEquals( "{\"a\":1,\"b\":[\"x\",true,null],\"c\":{\"d\":\"e\"}}", j.toString() );
	}

	@Test
	void theOutputParsesAsJson() {
		UiDumpJson j = new UiDumpJson();
		j.beginObject().name( "q\"uote" ).str( "line\nbreak \\ \"x\"" ).name( "r" ).rect( new float[]{ 1, 2.5f, Float.NaN, 4 } ).endObject();
		JsonValue v = new JsonReader().parse( j.toString() );
		assertEquals( "line\nbreak \\ \"x\"", v.getString( "q\"uote" ) );
		assertTrue( v.get( "r" ).get( 2 ).isNull() );
		assertEquals( 2.5f, v.get( "r" ).getFloat( 1 ), 0.001f );
	}

	@Test
	void aLoneSurrogateIsEscapedButAProperPairIsKept() {
		assertEquals( "\"a\\ud800b\"", UiDumpJson.quote( "a\ud800b" ) );
		assertEquals( "\"x\\udc00\"", UiDumpJson.quote( "x\udc00" ) );
		String smiley = new String( Character.toChars( 0x1F600 ) );
		assertEquals( "\"" + smiley + "\"", UiDumpJson.quote( smiley ) );
		UiDumpJson j = new UiDumpJson();
		j.beginArray().str( "bad \ud83d end" ).endArray();
		assertEquals( 1, new JsonReader().parse( j.toString() ).size );
	}
}
