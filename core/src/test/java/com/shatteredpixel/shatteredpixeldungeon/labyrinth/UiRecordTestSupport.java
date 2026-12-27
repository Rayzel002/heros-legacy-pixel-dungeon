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

//Test-only builder for UiRecord, so tests do not repeat the long constructor.
final class UiRecordTestSupport {

	private UiRecordTestSupport() {}

	static UiRecord make( int layer, boolean world, boolean effVisible, UiRecord.Kind kind ) {
		return new UiRecord( 0, layer, layer, 1, -1, "", "Thing", "thing", kind, world ? "main" : "ui", world,
				new float[]{ 0, 0, 10, 10 }, new float[]{ 0, 0, 10, 10 }, new float[]{ 0, 0, 10, 10 },
				true, true, true, effVisible, effVisible, false, "", "", false, false, -1, true, "", null, 1f );
	}

	static UiRecord offScreen( int layer ) {
		return new UiRecord( 0, layer, layer, 1, -1, "", "Thing", "thing", UiRecord.Kind.VISUAL, "ui", false,
				new float[]{ 0, 0, 10, 10 }, new float[]{ 0, 0, 10, 10 }, new float[]{ 0, 0, 0, 0 },
				true, true, true, true, true, true, "", "", false, false, -1, true, "", null, 1f );
	}

	//A ui-camera record at a rect; the screen rect is the ui rect times 9 (portrait zoom).
	static UiRecord node( int index, int parent, int depth, String name, boolean concept, float x, float y, float w, float h ) {
		return new UiRecord( index, 0, 0, depth, parent, "", "Cls", name, UiRecord.Kind.VISUAL, "ui", false,
				new float[]{ x, y, w, h }, new float[]{ x, y, w, h }, new float[]{ x * 9, y * 9, w * 9, h * 9 },
				true, true, true, true, true, false, concept ? "K." + name : "", "P." + name, concept, false, -1, true, "", null, 1f );
	}

	static UiRecord nodeWithKey( int index, int parent, int depth, String name, String key, float x, float y, float w, float h ) {
		return new UiRecord( index, 0, 0, depth, parent, "", "Cls", name, UiRecord.Kind.VISUAL, "ui", false,
				new float[]{ x, y, w, h }, new float[]{ x, y, w, h }, new float[]{ x * 9, y * 9, w * 9, h * 9 },
				true, true, true, true, true, false, key, "P." + name, true, false, -1, true, "", null, 1f );
	}

	//a PointerArea record: blockLevel 0 always, 1 when active, 2 never
	static UiRecord hitArea( int index, String name, float x, float y, float w, float h, int blockLevel, boolean effActive, boolean visible ) {
		return new UiRecord( index, 0, 0, 1, -1, "", "PointerArea", name, UiRecord.Kind.HIT, "ui", false,
				new float[]{ x, y, w, h }, new float[]{ x, y, w, h }, new float[]{ x * 9, y * 9, w * 9, h * 9 },
				true, true, effActive, visible, visible, false, "", "", false, false, blockLevel, effActive, "", null, 1f );
	}

	static UiRecord withText( int index, int parent, int depth, String name, boolean concept, String text, float x, float y, float w, float h ) {
		return new UiRecord( index, 0, 0, depth, parent, "", "BitmapText", name, UiRecord.Kind.VISUAL, "ui", false,
				new float[]{ x, y, w, h }, new float[]{ x, y, w, h }, new float[]{ x * 9, y * 9, w * 9, h * 9 },
				true, true, true, true, true, false, concept ? "K." + name : "", "P." + name, concept, false, -1, true, text, null, 1f );
	}

	static UiRecord invisible( int index, int parent, int depth, String name, boolean concept, float x, float y, float w, float h ) {
		return new UiRecord( index, 0, 0, depth, parent, "", "Cls", name, UiRecord.Kind.VISUAL, "ui", false,
				new float[]{ x, y, w, h }, new float[]{ x, y, w, h }, new float[]{ x * 9, y * 9, w * 9, h * 9 },
				true, true, true, false, false, false, concept ? "K." + name : "", "P." + name, concept, false, -1, true, "", null, 1f );
	}

	//a PointerArea record that remembers which (fake) listener object it stands for
	static UiRecord hitAreaFor( int index, String name, float x, float y, float w, float h, int blockLevel, boolean effActive, Object area ) {
		return new UiRecord( index, 0, 0, 1, -1, "", "PointerArea", name, UiRecord.Kind.HIT, "ui", false,
				new float[]{ x, y, w, h }, new float[]{ x, y, w, h }, new float[]{ x * 9, y * 9, w * 9, h * 9 },
				true, true, effActive, false, false, false, "", "", false, false, blockLevel, effActive, "", area, 1f );
	}

	static UiRecord withClass( int index, int parent, int depth, String name, String cls, String path, float x, float y, float w, float h ) {
		return new UiRecord( index, 0, 0, depth, parent, "", cls, name, UiRecord.Kind.VISUAL, "ui", false,
				new float[]{ x, y, w, h }, new float[]{ x, y, w, h }, new float[]{ x * 9, y * 9, w * 9, h * 9 },
				true, true, true, true, true, false, "", path, true, false, -1, true, "", null, 1f );
	}

	private static UiRecord custom( int index, int parent, int depth, String name, boolean concept, String key, String camera,
			float[] own, float[] ui, float[] screen, boolean clipped, UiRecord.Kind kind, int blockLevel, boolean effActive, String text ) {
		return new UiRecord( index, 0, 0, depth, parent, "", "Cls", name, kind, camera, false, own, ui, screen,
				true, true, effActive, true, true, clipped, key, "P." + name, concept, false, blockLevel, effActive, text, null, 1f );
	}

	static UiRecord clippedNode( int index, int parent, int depth, String name, float x, float y, float w, float h ) {
		float[] r = { x, y, w, h };
		return custom( index, parent, depth, name, true, "", "ui", r, r, new float[]{ x * 9, y * 9, w * 9, h * 9 }, true,
				UiRecord.Kind.VISUAL, -1, true, "" );
	}

	static UiRecord offScreenNamed( int index, int parent, int depth, String name, float x, float y, float w, float h ) {
		float[] r = { x, y, w, h };
		return custom( index, parent, depth, name, true, "", "ui", r, new float[4], new float[4], true, UiRecord.Kind.VISUAL, -1, true, "" );
	}

	static UiRecord zeroWidth( int index, int parent, int depth, String name, float x, float y, float h ) {
		return custom( index, parent, depth, name, true, "", "ui", new float[]{ x, y, 0, h }, new float[]{ x, y, 0, h },
				new float[]{ x * 9, y * 9, 0, h * 9 }, false, UiRecord.Kind.VISUAL, -1, true, "" );
	}

	static UiRecord inWindow( int index, int parent, int depth, String name, float x, float y, float w, float h ) {
		float[] r = { x, y, w, h };
		return custom( index, parent, depth, name, true, "", "wnd:WndGame", r, r, new float[]{ x * 9, y * 9, w * 9, h * 9 }, false,
				UiRecord.Kind.VISUAL, -1, true, "" );
	}

	static UiRecord keyed( int index, int parent, int depth, String name, String key, float x, float y, float w, float h ) {
		float[] r = { x, y, w, h };
		return custom( index, parent, depth, name, true, key, "ui", r, r, new float[]{ x * 9, y * 9, w * 9, h * 9 }, false,
				UiRecord.Kind.VISUAL, -1, true, "" );
	}

	static UiRecord leaf( int index, int parent, int depth, String name, float x, float y, float w, float h, boolean world ) {
		float[] r = { x, y, w, h };
		return new UiRecord( index, 0, 0, depth, parent, "", "Cls", name, UiRecord.Kind.VISUAL, world ? "main" : "ui", world, r, r,
				new float[]{ x * 9, y * 9, w * 9, h * 9 }, true, true, true, true, true, false, "", "P." + name, false, false,
				-1, true, "", null, 1f );
	}

	//a UI leaf with its own alpha (a faded-out element)
	static UiRecord faded( int index, int parent, int depth, String name, float x, float y, float w, float h, float alpha ) {
		float[] r = { x, y, w, h };
		return new UiRecord( index, 0, 0, depth, parent, "", "Cls", name, UiRecord.Kind.VISUAL, "ui", false, r, r,
				new float[]{ x * 9, y * 9, w * 9, h * 9 }, true, true, true, true, true, false, "", "P." + name, false, false,
				-1, true, "", null, alpha );
	}

	//a PointerArea inside a parent record
	static UiRecord hitAreaIn( int index, int parent, String name, float x, float y, float w, float h ) {
		float[] r = { x, y, w, h };
		return new UiRecord( index, 0, 0, 2, parent, "", "PointerArea", name, UiRecord.Kind.HIT, "ui", false, r, r,
				new float[]{ x * 9, y * 9, w * 9, h * 9 }, true, true, true, false, false, false, "", "", false, false,
				1, true, "", null, 1f );
	}

	static UiRecord clippedIn( String camera, int index, String name, float x, float y, float w, float h ) {
		float[] r = { x, y, w, h };
		return new UiRecord( index, 0, 0, 0, -1, "", "Cls", name, UiRecord.Kind.VISUAL, camera, false, r, r,
				new float[]{ x * 9, y * 9, w * 9, h * 9 }, true, true, true, true, true, true, "", "P." + name, true, false,
				-1, true, "", null, 1f );
	}
}
