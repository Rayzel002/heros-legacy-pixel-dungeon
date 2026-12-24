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

//Where the hall's light comes from: braziers, candles, niches, the altar's candles, the shaft and the stair's snow.
class HallLightsTest {

	@Test
	void theHallHasTheMocksLights() {
		HallLights.Points p = HallLights.points();

		assertEquals( 12, p.flames.size() );
		assertEquals( 4, p.candles.size() );
		assertEquals( 8, p.niches.size() );
		assertEquals( 10, p.altarCandles.size() );
		assertEquals( 4, p.shaft.length );
		assertEquals( 3, p.snow.length );
	}

	@Test
	void flamesSitAboveEachBrazierAndCandlesAtTheirFeet() {
		HallLights.Points p = HallLights.points();
		int w = HallLayout.WIDTH;
		int brazier = HallLayout.gateCell( 0 ) + 1;     //(4,17)

		boolean found = false;
		for (float[] f : p.flames) {
			if (f[0] == ( brazier % w ) * 16 + 8 && f[1] == ( brazier / w ) * 16 - 2) found = true;
		}
		assertTrue( found, "flame over the brazier of gate 0" );
		float[] candle = p.candles.get( 0 );
		assertEquals( 2 * 16 + 8, candle[0] );
		assertEquals( 6 * 16 + 6, candle[1] );
	}

	@Test
	void nichesAreTheLedgeNichesAndCarvedApseNiches() {
		HallLights.Points p = HallLights.points();
		int w = HallLayout.WIDTH;

		for (float[] n : p.niches) {
			int x = (int) n[0] / 16, y = (int) n[1] / 16;
			assertEquals( '#', HallLayout.symbol( y * w + x ), "niche at " + x + "," + y );
			assertTrue( HallTiles.faceFrame( x, y ) >= 0 );
		}
	}

	@Test
	void altarCandlesStandOnTheAltarAndTheShaftFallsOnIt() {
		HallLights.Points p = HallLights.points();

		for (float[] c : p.altarCandles) {
			assertTrue( c[0] >= 120 && c[0] <= 184, "x " + c[0] );
			assertTrue( c[1] >= 16 && c[1] <= 48, "y " + c[1] );
		}
		assertEquals( 112f, p.shaft[0] );
		assertEquals( 0f, p.shaft[1] );
		assertEquals( 80f, p.shaft[2] );
		assertEquals( 64f, p.shaft[3] );
	}

	@Test
	void snowFallsInTheStairOpening() {
		float[] snow = HallLights.points().snow;

		assertEquals( 132f, snow[0] );
		assertEquals( 324f, snow[1] );
		assertEquals( 40f, snow[2] );
	}

	@Test
	void aDustMoteFadesInAndOutAndNeverShinesPastEightyPercent() {
		assertEquals( 0f, DustMote.fade( DustMote.LIFESPAN, DustMote.LIFESPAN ), 1e-6 );
		assertEquals( 0f, DustMote.fade( 0f, DustMote.LIFESPAN ), 1e-6 );
		assertEquals( 0.8f, DustMote.fade( DustMote.LIFESPAN / 2, DustMote.LIFESPAN ), 1e-6 );
		assertTrue( DustMote.fade( DustMote.LIFESPAN * 0.7f, DustMote.LIFESPAN ) < 0.8f );
	}
}
