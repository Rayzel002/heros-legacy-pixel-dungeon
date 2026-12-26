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

//The living crystal's sheet: 15 frames of 16x16 in one row.
class CrystalFawnArtTest {

	private static final File SHEET = new File( "src/main/assets/sprites/living_crystal.png" );

	@Test
	void sheetIs240By16() throws IOException {
		assertTrue( SHEET.exists(), "missing " + SHEET.getAbsolutePath() );
		BufferedImage sheet = ImageIO.read( SHEET );

		assertEquals( CrystalFawnSprite.FRAMES * CrystalFawnSprite.FRAME, sheet.getWidth() );
		assertEquals( 240, sheet.getWidth() );
		assertEquals( 16, sheet.getHeight() );
	}

	@Test
	void everyFrameDrawsSomething() throws IOException {
		BufferedImage sheet = ImageIO.read( SHEET );
		for (int f = 0; f < CrystalFawnSprite.FRAMES; f++) {
			int solid = 0;
			for (int x = 0; x < 16; x++) {
				for (int y = 0; y < 16; y++) if (( sheet.getRGB( f * 16 + x, y ) >>> 24 ) > 0) solid++;
			}
			assertTrue( solid > 20, "frame " + f + " is empty or nearly" );
		}
	}
}
