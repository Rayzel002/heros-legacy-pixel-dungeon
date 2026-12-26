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

//The timeline of the freed saint's soul, free of graphics so it can be tested: it fades in over the remains, hovers,
//opens her arms, then rises two cells while it fades away.
final class SoulAscent {

	enum Stage { FADE_IN, IDLE, RELEASE, RISE }

	//Peak opacity of her light (the additive blend makes it glow, so it stays below full).
	static final float SOUL_ALPHA = 0.75f;
	static final float FADE_IN = 0.4f;
	static final float IDLE = 0.8f;
	static final float RELEASE = 0.5f;
	static final float RISE = 1.6f;
	static final float RISE_PIXELS = 32f;
	static final float TOTAL = FADE_IN + IDLE + RELEASE + RISE;

	private SoulAscent() {}

	static Stage stage( float t ) {
		if (t < FADE_IN) return Stage.FADE_IN;
		if (t < FADE_IN + IDLE) return Stage.IDLE;
		if (t < FADE_IN + IDLE + RELEASE) return Stage.RELEASE;
		return Stage.RISE;
	}

	static boolean over( float t ) {
		return t >= TOTAL;
	}

	static float alpha( float t ) {
		if (t <= 0f) return 0f;
		if (t < FADE_IN) return SOUL_ALPHA * t / FADE_IN;
		float riseStart = TOTAL - RISE;
		if (t < riseStart) return SOUL_ALPHA;
		if (t >= TOTAL) return 0f;
		return SOUL_ALPHA * ( 1f - ( t - riseStart ) / RISE );
	}

	//Pixels risen above the remains' cell.
	static float lift( float t ) {
		float riseStart = TOTAL - RISE;
		if (t <= riseStart) return 0f;
		if (t >= TOTAL) return RISE_PIXELS;
		return RISE_PIXELS * ( t - riseStart ) / RISE;
	}
}
