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

//UI inspector: one element found in the scene. Immutable. Rects are {x, y, width, height}:
//own = in its own camera's space, ui = in ui-camera game pixels, screen = in device pixels (clipped to its camera).
final class UiRecord {

	enum Kind { VISUAL, HIT, COMPONENT, EMITTER, GROUP }

	final int index, layer, slot, depth, parentIndex;
	final String chain, cls, name, cameraName;
	final Kind kind;
	final boolean world;
	final float[] own, ui, screen; //never modified after construction
	final boolean exists, alive, active, visible, effVisible, clipped;
	//dictionary key ("GameScene.toolbar", "" when none), field path ("GameScene.toolbar.btnQuick[2]"), whether this is
	//a named concept (not just a part of one), and whether its name came from the field name (not curated)
	final String key, path;
	final boolean concept, auto;
	//a PointerArea: its blockLevel (0 always, 1 when active, 2 never; -1 for anything else) and whether it and its whole
	//parent chain are active; for a BitmapText: its text ("" for the rest)
	final int blockLevel;
	final boolean effActive;
	final String text;
	//the PointerArea this record stands for (null for anything else); a live reference, so records are never kept or saved
	final Object area;
	//the element's own alpha (1 for anything without one); a nearly invisible element takes no room
	final float alpha;

	UiRecord( int index, int layer, int slot, int depth, int parentIndex, String chain, String cls, String name, Kind kind,
			String cameraName, boolean world, float[] own, float[] ui, float[] screen,
			boolean exists, boolean alive, boolean active, boolean visible, boolean effVisible, boolean clipped,
			String key, String path, boolean concept, boolean auto,
			int blockLevel, boolean effActive, String text, Object area, float alpha ) {
		this.index = index;
		this.layer = layer;
		this.slot = slot;
		this.depth = depth;
		this.parentIndex = parentIndex;
		this.chain = chain;
		this.cls = cls;
		this.name = name;
		this.kind = kind;
		this.cameraName = cameraName;
		this.world = world;
		this.own = own.clone();
		this.ui = ui.clone();
		this.screen = screen.clone();
		this.exists = exists;
		this.alive = alive;
		this.active = active;
		this.visible = visible;
		this.effVisible = effVisible;
		this.clipped = clipped;
		this.key = key;
		this.path = path;
		this.concept = concept;
		this.auto = auto;
		this.blockLevel = blockLevel;
		this.effActive = effActive;
		this.text = text;
		this.area = area;
		this.alpha = alpha;
	}

	//False when the element lies wholly outside its camera, so there is nothing to outline.
	boolean onScreen() {
		return screen[2] > 0 && screen[3] > 0;
	}
}
