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

import com.watabou.noosa.Camera;

//UI inspector: an immutable copy of a camera, with float versions of Camera.screenToCamera / cameraToScreen
//(the real cameraToScreen truncates to int, which would shift thin borders by up to a pixel).
final class UiCam {

	final float x, y, zoom, scrollX, scrollY, width, height;

	UiCam( float x, float y, float zoom, float scrollX, float scrollY, float width, float height ) {
		this.x = x;
		this.y = y;
		this.zoom = zoom;
		this.scrollX = scrollX;
		this.scrollY = scrollY;
		this.width = width;
		this.height = height;
	}

	static UiCam of( Camera c ) {
		return new UiCam( c.x, c.y, c.zoom, c.scroll.x, c.scroll.y, c.width, c.height );
	}

	float toScreenX( float cx ) {
		return ( cx - scrollX ) * zoom + x;
	}

	float toScreenY( float cy ) {
		return ( cy - scrollY ) * zoom + y;
	}

	float toCamX( float sx ) {
		return ( sx - x ) / zoom + scrollX;
	}

	float toCamY( float sy ) {
		return ( sy - y ) / zoom + scrollY;
	}

	//The camera's box on the device screen: x, y, width, height in device pixels.
	float[] screenRect() {
		return new float[]{ x, y, width * zoom, height * zoom };
	}
}
