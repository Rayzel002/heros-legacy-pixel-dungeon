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
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

//UI inspector: which records get a box. Concepts view: the folded tree. Parts and Layers: every visible record. Hit: every
//PointerArea. The selection and the measure anchor are always included when visible.
final class UiShown {

	private UiShown() {}

	static List<Integer> choose( List<UiRecord> records, List<UiRecord> visible, UiConceptView view, int selIdx, int anchorIdx ) {
		List<Integer> out = new ArrayList<>();
		Set<Integer> visibleSet = new HashSet<>();
		for (UiRecord r : visible) visibleSet.add( r.index );
		if (UiToggles.hit) {
			for (UiRecord r : UiInspectRules.filter( records, -1, UiToggles.mode, true )) {
				if (r.kind == UiRecord.Kind.HIT) out.add( r.index );
			}
		} else if (UiToggles.viewMode == UiToggles.ViewMode.CONCEPTS) {
			for (int i : view.shown( indices( view, UiToggles.expandedSigs ) )) {
				if (visibleSet.contains( i )) out.add( i );
			}
		} else {
			out.addAll( visibleSet );
			Collections.sort( out );
		}
		for (int extra : new int[]{ selIdx, anchorIdx }) {
			if (extra >= 0 && visibleSet.contains( extra ) && !out.contains( extra )) out.add( extra );
		}
		return out;
	}

	//node signatures to the indices they have now (the ones that are gone drop out)
	static Set<Integer> indices( UiConceptView view, Set<String> sigs ) {
		Set<Integer> out = new HashSet<>();
		for (String sig : sigs) {
			int i = view.find( sig );
			if (i >= 0) out.add( i );
		}
		return out;
	}
}
