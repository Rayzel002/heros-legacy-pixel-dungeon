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

import com.watabou.noosa.Camera;

import org.junit.jupiter.api.Test;

class UiCamTest {

	@Test
	void worldPointMapsToScreenWithZoomAndScroll() {
		UiCam cam = new UiCam( 0, 0, 3f, 5f, 7f, 100, 200 );
		assertEquals( 15f, cam.toScreenX( 10f ), 0.001f );
		assertEquals( 21f, cam.toScreenY( 14f ), 0.001f );
	}

	@Test
	void cameraOffsetShiftsTheScreenPoint() {
		UiCam cam = new UiCam( 4, 2, 2f, 0, 0, 50, 50 );
		assertEquals( 24f, cam.toScreenX( 10f ), 0.001f );
		assertEquals( 12f, cam.toScreenY( 5f ), 0.001f );
	}

	@Test
	void mainZoomThreeWithScrollRoundTripsThroughUiZoomSix() {
		UiCam main = new UiCam( 0, 0, 3f, 40f, 25f, 360, 800 );
		UiCam ui = new UiCam( 0, 0, 6f, 0, 0, 180, 400 );
		float sx = main.toScreenX( 77.5f );
		float sy = main.toScreenY( 60.25f );
		float ux = ui.toCamX( sx );
		float uy = ui.toCamY( sy );
		assertEquals( ( 77.5f - 40f ) * 3f / 6f, ux, 0.001f );
		assertEquals( ( 60.25f - 25f ) * 3f / 6f, uy, 0.001f );
		assertEquals( 77.5f, main.toCamX( ui.toScreenX( ux ) ), 0.001f );
		assertEquals( 60.25f, main.toCamY( ui.toScreenY( uy ) ), 0.001f );
	}

	@Test
	void screenRectIsTheCameraBoxInDevicePixels() {
		UiCam cam = new UiCam( 3, 4, 2f, 9f, 9f, 80, 60 );
		float[] r = cam.screenRect();
		assertEquals( 3f, r[0], 0.001f );
		assertEquals( 4f, r[1], 0.001f );
		assertEquals( 160f, r[2], 0.001f );
		assertEquals( 120f, r[3], 0.001f );
	}

	@Test
	void readsTheFieldsOfARealCamera() {
		Camera c = new Camera( 2, 3, 100, 50, 4f );
		c.scroll.set( 6f, 7f );
		UiCam cam = UiCam.of( c );
		assertEquals( 4f, cam.zoom, 0f );
		assertEquals( 6f, cam.scrollX, 0f );
		assertEquals( ( 10f - 6f ) * 4f + 2f, cam.toScreenX( 10f ), 0.001f );
	}
}
