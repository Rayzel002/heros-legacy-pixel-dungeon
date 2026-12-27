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

import java.util.HashMap;
import java.util.List;
import java.util.Map;

//UI inspector: change flash. Remembers each element's rect, visibility and text between refreshes; whatever differs
//(or is new, after the first look) flashes for half a second, and so does the concept that holds a changed part.
//Time is passed in, so this is pure.
final class UiChanges {

	static final long FLASH_MS = 500;

	private final Map<String, String> last = new HashMap<>();
	private final Map<String, Long> until = new HashMap<>();
	private boolean seen;

	void clear() {
		last.clear();
		until.clear();
		seen = false;
	}

	void update( List<UiRecord> records, UiConceptView view, long now ) {
		Map<String, String> current = new HashMap<>();
		for (int i = 0; i < records.size(); i++) {
			UiRecord r = records.get( i );
			String snap = Math.round( r.ui[0] ) + "," + Math.round( r.ui[1] ) + "," + Math.round( r.ui[2] ) + ","
					+ Math.round( r.ui[3] ) + "|" + r.effVisible + "|" + r.text;
			String sig = view.sig( i );
			current.put( sig, snap );
			if (seen && !snap.equals( last.get( sig ) )) {
				until.put( sig, now + FLASH_MS );
				int p = view.isConcept( i ) ? -1 : view.conceptParent( i );
				if (p >= 0) until.put( view.sig( p ), now + FLASH_MS );
			}
		}
		last.clear();
		last.putAll( current );
		seen = true;
		for (java.util.Iterator<Map.Entry<String, Long>> it = until.entrySet().iterator(); it.hasNext(); ) {
			if (it.next().getValue() < now) it.remove();
		}
	}

	//Is any flash still lit? (While the inspector is frozen nothing refreshes, so it asks this on a timer.)
	boolean anyActive( long now ) {
		for (Long end : until.values()) {
			if (now <= end) return true;
		}
		return false;
	}

	boolean flashing( String sig, long now ) {
		Long end = until.get( sig );
		return end != null && now <= end;
	}
}
