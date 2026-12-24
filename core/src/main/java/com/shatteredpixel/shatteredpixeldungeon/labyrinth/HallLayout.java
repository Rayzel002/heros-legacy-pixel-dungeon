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

import com.shatteredpixel.shatteredpixeldungeon.levels.Terrain;

//The Sanctuary hall's map (the Ray-approved mock, art/_preview/sanctuary_hall_mock_final.png): a tall nave of three
//tiers, each with a pair of gates in north-facing alcoves, an apse with the altar at the top, and a stair cut into
//a rock outcrop at the bottom that leads home to the town. Pure data, so it can be tested without the engine.
//The hub has its own parser: SanctuaryLayout.terrainFor reads 'c' as a statue and 'B' as a beast, which are other
//things here.
//
//# rock (carved faces on the upper rows)   . open ground   = a step across the nave   k the shrine keeper
//S a gate statue   B a brazier   c candles   A the altar (three cells wide, solid)
//P the stair's passable cells   E the way home (top step)   0 to 5 the gates of the six lairs
public class HallLayout {

	private static final String[] MAP = {
			"###################",
			"###################",
			"#######.AAA.#######",
			"######B.....B######",
			"######=======######",
			"##S4B#.......#B5S##",
			"##c.............c##",
			"##...............##",
			"######B.....B######",
			"######=======######",
			"######.......######",
			"##S2B#.......#B3S##",
			"##c.............c##",
			"##...............##",
			"######B.....B######",
			"######=======######",
			"######.......######",
			"##S0B#.......#B1S##",
			"##...............##",
			"##.....#####.....##",
			"########PEP#....###",
			"########PPP#...####",
			"#####...k......####",
			"######.......######",
			"###################",
			"###################"
	};

	public static final int WIDTH = MAP[0].length();
	public static final int HEIGHT = MAP.length;

	//Rows at or above this one are carved rock (WALL_DECO); below it the rock is raw (WALL).
	static final int CARVED_ROWS = 4;

	public static int[] tiles() {
		int[] tiles = new int[WIDTH * HEIGHT];
		for (int y = 0; y < HEIGHT; y++) {
			for (int x = 0; x < WIDTH; x++) {
				tiles[y * WIDTH + x] = terrainFor( MAP[y].charAt( x ), y );
			}
		}
		return tiles;
	}

	//The map symbol of a cell, or '#' outside the hall.
	public static char symbol( int cell ) {
		if (cell < 0 || cell >= WIDTH * HEIGHT) return '#';
		return MAP[cell / WIDTH].charAt( cell % WIDTH );
	}

	public static int entranceCell() {
		return find( 'E' );
	}

	//The stair's foot: open ground two cells below the way home, where a hero from the town or a revived hero stands.
	public static int arrivalCell() {
		return entranceCell() + 2 * WIDTH;
	}

	public static int gateCell( int lair ) {
		if (lair < 0 || lair >= SanctuaryRules.LAIRS) {
			throw new IllegalArgumentException( "no lair " + lair );
		}
		return find( (char) ( '0' + lair ) );
	}

	public static int keeperCell() {
		return find( 'k' );
	}

	//The six cells of the stair: the way home and the passable cells round it (columns 8 to 10, rows 20 and 21).
	public static int[] stairCells() {
		int first = entranceCell() - 1;
		return new int[]{ first, first + 1, first + 2, first + WIDTH, first + WIDTH + 1, first + WIDTH + 2 };
	}

	//False for a hub saved before the hall: its cells no longer match this layout.
	public static boolean hasCurrentSize( int width, int height ) {
		return width == WIDTH && height == HEIGHT;
	}

	private static int find( char marker ) {
		for (int y = 0; y < HEIGHT; y++) {
			int x = MAP[y].indexOf( marker );
			if (x >= 0) return y * WIDTH + x;
		}
		throw new IllegalStateException( "hall map has no '" + marker + "'" );
	}

	private static int terrainFor( char c, int y ) {
		switch (c) {
			case '#': return y <= CARVED_ROWS ? Terrain.WALL_DECO : Terrain.WALL;
			case '.':
			case 'k':
			case '=': return Terrain.EMPTY;
			case 'S':
			case 'B':
			case 'c':
			case 'A': return Terrain.CUSTOM_DECO;
			case 'P': return Terrain.CUSTOM_DECO_EMPTY;
			case 'E': return Terrain.ENTRANCE;
			case '0': case '1': case '2': case '3': case '4': case '5': return Terrain.EXIT;
			default: throw new IllegalStateException( "unknown hall map symbol '" + c + "'" );
		}
	}
}
