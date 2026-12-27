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

import com.shatteredpixel.shatteredpixeldungeon.scenes.PixelScene;
import com.shatteredpixel.shatteredpixeldungeon.ui.Window;
import com.watabou.noosa.Camera;
import com.watabou.noosa.Gizmo;
import com.watabou.noosa.Group;
import com.watabou.noosa.GroupMembers;

import java.util.IdentityHashMap;

//UI inspector: one read of the live scene, with field names and concept names resolved and cameras named
//("main", "ui", "wnd:WndOptions" for a window's own camera, "cam#k" for any other).
final class UiScan {

	private UiScan() {}

	//skip: the inspector's own overlay
	static UiTreeWalker.Result walk( Group scene, Gizmo skip, boolean particles ) {
		UiTreeWalker.Options options = new UiTreeWalker.Options();
		options.defaultCamera = Camera.main;
		options.particles = particles;
		final IdentityHashMap<Gizmo, UiFieldNames.Ref> refs = UiFieldNames.scan( scene, skip );
		UiTreeWalker.NameLookup lookup = ( parent, child, top ) ->
				UiConcepts.resolve( child, refs.get( child ), UiFieldNames.pathOf( child, refs ), top );
		return UiTreeWalker.walk( scene, skip, cameraNamer( scene ), lookup, UiCam.of( PixelScene.uiCamera ), options );
	}

	private static UiTreeWalker.CameraNamer cameraNamer( Group scene ) {
		final IdentityHashMap<Camera, String> names = new IdentityHashMap<>();
		for (Gizmo g : GroupMembers.snapshot( scene )) {
			if (g instanceof Window && g.camera != null) {
				names.put( g.camera, "wnd:" + UiInspectRules.className( g.getClass() ) );
			}
		}
		return c -> {
			if (c == Camera.main) return "main";
			if (c == PixelScene.uiCamera) return "ui";
			String known = names.get( c );
			if (known != null) return known;
			names.put( c, "cam#" + names.size() );
			return names.get( c );
		};
	}
}
