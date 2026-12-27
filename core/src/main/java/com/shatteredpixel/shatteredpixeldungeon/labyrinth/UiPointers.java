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

import com.watabou.input.PointerEvent;
import com.watabou.noosa.PointerArea;
import com.watabou.utils.Signal;

import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.List;

//UI inspector (debug only): reads the engine's pointer listener list, which is private, by reflection. The list is a
//stack: the newest listener is first, and the first listener that returns true eats the tap. Any failure gives null,
//and the inspector falls back to draw order and says "order: estimated".
final class UiPointers {

	private UiPointers() {}

	private static Field signalField, listenersField;
	private static boolean failed;

	//The listeners, newest first, or null when they can not be read.
	@SuppressWarnings("unchecked")
	static synchronized List<Object> listeners() {
		if (failed) return null;
		try {
			if (signalField == null) {
				signalField = PointerEvent.class.getDeclaredField( "pointerSignal" );
				signalField.setAccessible( true );
				listenersField = Signal.class.getDeclaredField( "listeners" );
				listenersField.setAccessible( true );
			}
			Signal<PointerEvent> signal = (Signal<PointerEvent>)signalField.get( null );
			synchronized (signal) {
				return new ArrayList<Object>( (java.util.Collection<Object>)listenersField.get( signal ) );
			}
		} catch (Exception | LinkageError e) {
			failed = true;
			return null;
		}
	}

	//A listener that is a PointerArea, as a description (its own-camera rect); null for any other kind of listener.
	static UiHits.Orphan describe( Object listener ) {
		if (!( listener instanceof PointerArea )) return null;
		PointerArea a = (PointerArea)listener;
		return new UiHits.Orphan( UiInspectRules.className( a.getClass() ), a.x, a.y, a.width * a.scale.x, a.height * a.scale.y );
	}

	//The listeners that are PointerAreas outside the scene tree (`known` = the ones inside it), as report lines.
	static List<String> orphanLines( List<Object> listeners, java.util.Set<Object> known ) {
		return UiHits.orphanLines( listeners, known, new UiHits.Describer() {
			@Override
			public UiHits.Orphan describe( Object listener ) {
				return UiPointers.describe( listener );
			}
		} );
	}
}
