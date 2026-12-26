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

import org.junit.jupiter.api.Test;

import java.awt.image.BufferedImage;
import java.io.File;
import java.io.IOException;
import javax.imageio.ImageIO;

//The Sacred Deer's sheet: 9 columns of 34x28 cells, 17 frames (see SacredDeerSprite for what each frame is).
class DeerArtTest {

	private static final File SHEET = new File( "src/main/assets/sprites/sacred_deer.png" );

	private static BufferedImage load() throws IOException {
		assertTrue( SHEET.exists(), "missing " + SHEET.getAbsolutePath() );
		return ImageIO.read( SHEET );
	}

	@Test
	void sheetIs306By56() throws IOException {
		BufferedImage sheet = load();

		assertEquals( 9 * SacredDeerSprite.FRAME_WIDTH, sheet.getWidth() );
		assertEquals( 2 * SacredDeerSprite.FRAME_HEIGHT, sheet.getHeight() );
		assertEquals( 306, sheet.getWidth() );
		assertEquals( 56, sheet.getHeight() );
	}

	@Test
	void allSeventeenFramesDrawSomething() throws IOException {
		BufferedImage sheet = load();
		int w = SacredDeerSprite.FRAME_WIDTH, h = SacredDeerSprite.FRAME_HEIGHT;

		for (int frame = 0; frame < SacredDeerSprite.FRAMES; frame++) {
			int ox = frame % 9 * w, oy = frame / 9 * h;
			int opaque = 0;
			for (int y = 0; y < h; y++) {
				for (int x = 0; x < w; x++) {
					if ( ( sheet.getRGB( ox + x, oy + y ) >>> 24 ) != 0 ) opaque++;
				}
			}
			assertTrue( opaque > 20, "frame " + frame + " is empty" );
		}
	}

	@Test
	void theCellsAfterTheLastFrameAreEmpty() throws IOException {
		BufferedImage sheet = load();
		int w = SacredDeerSprite.FRAME_WIDTH, h = SacredDeerSprite.FRAME_HEIGHT;

		for (int frame = SacredDeerSprite.FRAMES; frame < 18; frame++) {
			int ox = frame % 9 * w, oy = frame / 9 * h;
			for (int y = 0; y < h; y++) {
				for (int x = 0; x < w; x++) {
					assertEquals( 0, sheet.getRGB( ox + x, oy + y ) >>> 24, "frame " + frame + " should be empty" );
				}
			}
		}
	}
}
