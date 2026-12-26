/*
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

//Pure numbers behind the nave's picture (NaveLight, IslandTilemap): the magic circle on a safe causeway cell, the dim reveal of a
//stretch, and which dais piece each island cell shows. Sheet: environment/custom_tiles/labyrinth_mother_nave.png, twelve 16x16
//frames (see tools/pixelart/export_mother.py): B_lit, B_lit1, B_reveal, then the nine island frames. No engine imports, so
//they are unit-tested. First guesses, tuned on the phone.
final class NaveArt {

	private NaveArt() {}

	static final String TEXTURE = "environment/custom_tiles/labyrinth_mother_nave.png";
	static final int TILE = 16;

	static final int FRAME_LIT = 0;
	static final int FRAME_LIT1 = 1;
	static final int FRAME_REVEAL = 2;
	//Island frames, in sheet order: left, right, mid dais; then the same three lit; then the same three lit1.
	static final int ISLAND_FIRST = 3;
	static final int PIECE_LEFT = 0, PIECE_RIGHT = 1, PIECE_MID = 2;
	static final int STATE_PLAIN = 0, STATE_LIT = 1, STATE_LIT1 = 2;

	//The circle and the island rim swap tone this often (seconds).
	static final float PULSE_HALF = 0.5f;

	//How far an island's picture sits lower in its cell, in pixels, so the hero seems to stand on the dais. 0 to 6; Ray picked 4 (2026-12-26).
	static final int ISLAND_DROP_PX = 4;
	private static final int MAX_DROP_PX = 6;

	//The halo under the hero on a safe cell: soft, white-blue.
	static final float HALO_RADIUS = 14f;
	static final float HALO_BRIGHTNESS = 0.3f;
	static final int HALO_COLOR = 0xCCE0FF;

	//Frame of the circle under the hero, or -1 when he is not on a safe cell.
	static int circleFrame( boolean onSafeCell, boolean alt ) {
		if (!onSafeCell) return -1;
		return alt ? FRAME_LIT1 : FRAME_LIT;
	}

	//False for the first half second of each second, true for the second half (also for negative times).
	static boolean pulseAlt( float time ) {
		return Math.floorMod( (int) Math.floor( time / PULSE_HALF ), 2 ) == 1;
	}

	//A shown stretch stays drawn this many game turns (as TargetedCell did). The end is a game time, so DrownedShrine.Ticker shifts
	//it when Actor.fixTime pulls the clock back.
	static final float REVEAL_TURNS = 2f;

	static float revealEnd( float shownAt ) {
		return shownAt + REVEAL_TURNS;
	}

	//A shown stretch stays dimly drawn until the turn it was published to end.
	static boolean revealed( float now, float until ) {
		return now < until;
	}

	//The left end of an island has an island cell to its right only, and so on; a lone cell uses the middle piece.
	static int islandPiece( boolean islandToLeft, boolean islandToRight ) {
		if (islandToLeft == islandToRight) return PIECE_MID;
		return islandToRight ? PIECE_LEFT : PIECE_RIGHT;
	}

	//Pulsing while she lives, plain after she has fallen.
	static int islandState( boolean motherAlive, boolean alt ) {
		if (!motherAlive) return STATE_PLAIN;
		return alt ? STATE_LIT1 : STATE_LIT;
	}

	static int islandFrame( int piece, int state ) {
		return ISLAND_FIRST + state * 3 + piece;
	}

	//Frame for this cell, or -1 when it is not an island cell. Neighbours never wrap onto another row.
	static int islandFrameAt( boolean[] islands, int width, int cell, boolean motherAlive, boolean alt ) {
		if (cell < 0 || cell >= islands.length || !islands[cell]) return -1;
		boolean left = cell % width != 0 && islands[cell - 1];
		boolean right = ( cell + 1 ) % width != 0 && cell + 1 < islands.length && islands[cell + 1];
		return islandFrame( islandPiece( left, right ), islandState( motherAlive, alt ) );
	}

	static int clampDrop( int px ) {
		return Math.max( 0, Math.min( MAX_DROP_PX, px ) );
	}
}
