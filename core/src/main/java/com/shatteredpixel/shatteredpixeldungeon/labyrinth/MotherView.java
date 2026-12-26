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

//What the Drowned Mother's lair shows on screen, published by the actor thread for the render thread. The game's actors and the
//level's mob sets are changed on the actor thread, so nothing that is drawn (a Gizmo, a Group, an Emitter) may search them: it
//reads these volatile values instead. (It may read references it already holds, such as the hero and his sprite.) Pure data, so it is unit-tested.
final class MotherView {

	private MotherView() {}

	private static volatile boolean awake = false;
	private static volatile boolean[] shownPuddles = new boolean[0];

	//She is awake (phase two). Published by her behaviour each time it changes or loads.
	static void publishAwake( boolean value ) {
		awake = value;
	}

	static boolean awake() {
		return awake;
	}

	//The curse tiles the hero has found, by cell; replaced whole, never changed in place.
	static void publishShown( boolean[] cells ) {
		shownPuddles = cells.clone();
	}

	private static volatile int[] revealedCells = new int[0];
	private static volatile float revealUntil = 0f;

	//The causeway cells a shown stretch lights dimly, until this game time. Copied; replaced whole.
	static void publishReveal( int[] cells, float until ) {
		revealedCells = cells.clone();
		revealUntil = until;
	}

	//Actor.fixTime pulled the game clock back by this much: the end moves with it, so the stretch still shows two turns.
	static void shiftReveal( float decrement ) {
		revealUntil -= decrement;
	}

	static boolean revealedCell( int cell, float now ) {
		if (!NaveArt.revealed( now, revealUntil )) return false;
		for (int c : revealedCells) if (c == cell) return true;
		return false;
	}

	static boolean shownPuddle( int cell ) {
		boolean[] cells = shownPuddles;
		return cell >= 0 && cell < cells.length && cells[cell];
	}

	//The cell her told beam aims at, while it is told (-1 for none); the ward's bars beside it strain.
	private static volatile int beam = -1;

	static void publishBeam( int target ) {
		beam = target;
	}

	static void clearBeam() {
		beam = -1;
	}

	static int beam() {
		return beam;
	}

	//The ending ritual: an event (a counter the scene compares with the one it saw, plus which stands were lit) and a state (the
	//altar's rune is lit). The render thread lights the rune when the light has gathered; a rebuilt scene republishes it from the pool.
	private static volatile int ritualSeq = 0;
	private static volatile int ritualMask = 0;
	private static volatile boolean altarLit = false;

	//Whether the shot is still playing.
	private static volatile boolean ritualPlaying = false;
	//How much light each stand still shows during the shot, by its cell; replaced whole. A cell not in it shows its full light.
	private static volatile StandDims stands = new StandDims( new int[0], new float[0] );

	private static final class StandDims {
		final int[] cells;
		final float[] dims;

		StandDims( int[] cells, float[] dims ) {
			this.cells = cells.clone();
			this.dims = dims.clone();
		}
	}

	static void publishRitual( int litMask ) {
		ritualMask = litMask;
		ritualPlaying = true;
		ritualSeq++;
	}

	//True from her death until the shot is over: the stands keep their light on screen while it runs (their state is already dark).
	static void publishRitualPlaying( boolean value ) {
		ritualPlaying = value;
	}

	static boolean ritualPlaying() {
		return ritualPlaying;
	}

	static void publishStandDims( int[] cells, float[] dims ) {
		stands = new StandDims( cells, dims );
	}

	static float standDim( int cell ) {
		StandDims shown = stands;
		for (int i = 0; i < shown.cells.length && i < shown.dims.length; i++) if (shown.cells[i] == cell) return shown.dims[i];
		return 1f;
	}

	static int ritualSeq() {
		return ritualSeq;
	}

	static int ritualMask() {
		return ritualMask;
	}

	static void publishAltarLit( boolean value ) {
		altarLit = value;
	}

	//Which of the lit rune's two frames shows now (the render thread's own slow clock; the tile reads it).
	private static volatile int altarBeat = 0;

	static void publishAltarBeat( int beat ) {
		altarBeat = beat;
	}

	static int altarBeat() {
		return altarBeat;
	}

	static boolean altarLit() {
		return altarLit;
	}

	//The nave's vents: the cells of the vents still breathing, and the cloud cells that puff on the next tick (the bubbles). Both
	//are replaced whole by the gas blob on the actor thread; the counter says a new warning began, so each is shown once.
	private static volatile int[] ventCells = new int[0];
	private static volatile int[] ventWarn = new int[0];
	private static volatile int ventWarnSeq = 0;

	static void publishVents( int[] cells, int[] warn ) {
		ventCells = cells.clone();
		ventWarn = warn.clone();
		if (warn.length > 0) ventWarnSeq++;
	}

	static int[] ventCells() {
		return ventCells.clone();
	}

	static int[] ventWarn() {
		return ventWarn.clone();
	}

	static int ventWarnSeq() {
		return ventWarnSeq;
	}
}
