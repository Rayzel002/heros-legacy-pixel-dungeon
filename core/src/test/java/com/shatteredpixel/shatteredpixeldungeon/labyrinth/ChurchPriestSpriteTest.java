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

//The church priest's sheet: three 16x16 frames in one row (stand, breath in, a small movement).
class ChurchPriestSpriteTest {

	private static final File SHEET = new File( "src/main/assets/sprites/church_priest.png" );

	private static BufferedImage load() throws IOException {
		assertTrue( SHEET.exists(), "missing " + SHEET.getAbsolutePath() );
		return ImageIO.read( SHEET );
	}

	@Test
	void sheetIsThreeSixteenPixelFramesInOneRow() throws IOException {
		BufferedImage sheet = load();

		assertEquals( 48, sheet.getWidth() );
		assertEquals( 16, sheet.getHeight() );
	}

	@Test
	void everyFrameHasOpaquePixels() throws IOException {
		BufferedImage sheet = load();

		for (int frame = 0; frame < 3; frame++) {
			int opaque = 0;
			for (int y = 0; y < 16; y++) {
				for (int x = 0; x < 16; x++) {
					if ( ( sheet.getRGB( frame * 16 + x, y ) >>> 24 ) != 0 ) opaque++;
				}
			}
			assertTrue( opaque > 20, "frame " + frame + " is empty" );
		}
	}

	@Test
	void theSpriteClassUsesTheNewSheet() {
		assertEquals( "sprites/church_priest.png", ChurchPriestSprite.TEXTURE );
		assertEquals( ChurchPriestSprite.class, new ChurchPriest().spriteClass );
	}
}
