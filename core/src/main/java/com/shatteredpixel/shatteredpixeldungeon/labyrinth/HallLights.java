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
import java.util.List;

//Where the hall's light comes from (pure; HallLightVisuals builds the Halos and particles). Every point is in world
//pixels (16 to a cell): {x, y, radius} for the glows, {x, y, width, height} for the shaft picture and
//{x, y, width} for the snow the stair's opening lets in. The positions are the mock's own light pass
//(art/_preview/_hall_mock12.py).
public class HallLights {

	static final int SIZE = 16;

	//Radii in pixels.
	static final float BRAZIER_RADIUS = 22, CANDLE_RADIUS = 13, NICHE_RADIUS = 14, ALTAR_CANDLE_RADIUS = 7;

	//The altar's ten candles as (x offset from the altar's left edge at 120, height of the flame above its base).
	private static final int[][] ALTAR_CANDLES = { { 4, 7 }, { 7, 5 }, { 56, 5 }, { 59, 7 }, { 14, 3 }, { 19, 4 },
			{ 42, 4 }, { 47, 3 }, { 24, 2 }, { 37, 2 } };
	private static final int ALTAR_LEFT = 120, ALTAR_BASE = 16 + 15 - 2;

	//The light shaft's picture (labyrinth_hall_shaft.png) hangs from the top edge over the apse.
	private static final float[] SHAFT = { 112, 0, 80, 64 };
	//Flakes fall from just above the stair's opening, over columns 132 to 172.
	private static final float[] SNOW = { 132, 324, 40 };

	static class Points {
		final List<float[]> flames = new ArrayList<>();
		final List<float[]> candles = new ArrayList<>();
		final List<float[]> niches = new ArrayList<>();
		final List<float[]> altarCandles = new ArrayList<>();
		final float[] shaft = SHAFT.clone();
		final float[] snow = SNOW.clone();
	}

	static Points points() {
		Points p = new Points();
		int w = HallLayout.WIDTH;
		for (int c = 0; c < w * HallLayout.HEIGHT; c++) {
			int x = c % w, y = c / w;
			char s = HallLayout.symbol( c );
			if (s == 'B') p.flames.add( new float[]{ x * SIZE + 8, y * SIZE - 2, BRAZIER_RADIUS } );
			if (s == 'c') p.candles.add( new float[]{ x * SIZE + 8, y * SIZE + 6, CANDLE_RADIUS } );
			if (s == '#' && HallLayout.symbol( c + w ) != '#' && HallTiles.faceFrame( x, y ) >= 0) {
				p.niches.add( new float[]{ x * SIZE + 8, y * SIZE + 8, NICHE_RADIUS } );
			}
		}
		for (int[] candle : ALTAR_CANDLES) {
			p.altarCandles.add( new float[]{ ALTAR_LEFT + candle[0], ALTAR_BASE - candle[1], ALTAR_CANDLE_RADIUS } );
		}
		return p;
	}
}
