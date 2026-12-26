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

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

class MotherViewTest {

	@AfterEach
	void reset() {
		MotherView.publishAwake( false );
		MotherView.publishShown( new boolean[0] );
	}

	@Test
	void snapshotReflectsTheStateTheActorPublished() {
		assertFalse( MotherView.awake() );
		MotherView.publishAwake( true );
		assertTrue( MotherView.awake() );
	}

	@Test
	void shownPuddlesAreACopyNotTheLiveArray() {
		boolean[] cells = new boolean[10];
		cells[4] = true;
		MotherView.publishShown( cells );
		cells[4] = false;
		cells[5] = true;
		assertTrue( MotherView.shownPuddle( 4 ), "the render thread keeps the published picture" );
		assertFalse( MotherView.shownPuddle( 5 ) );
	}

	@Test
	void outOfRangeCellsAreNeverShown() {
		MotherView.publishShown( new boolean[3] );
		assertFalse( MotherView.shownPuddle( -1 ) );
		assertFalse( MotherView.shownPuddle( 99 ) );
	}

	@Test
	void theRitualIsAnEventTheSceneSeesOnceAndTheLitRuneIsAState() {
		int before = MotherView.ritualSeq();
		MotherView.publishRitual( 5 );
		assertTrue( MotherView.ritualSeq() == before + 1, "each death rings the bell once" );
		assertTrue( MotherView.ritualMask() == 5 );
		assertTrue( MotherView.ritualPlaying(), "the stands hold their light until the shot gives it away" );
		MotherView.publishRitualPlaying( false );
		assertFalse( MotherView.altarLit(), "the render side lights the rune when the light has gathered" );
		MotherView.publishAltarLit( true );
		assertTrue( MotherView.altarLit() );
		MotherView.publishAltarLit( false );
		assertFalse( MotherView.altarLit() );
	}

	@Test
	void aStandsSpentLightIsPublishedByCellAndFullWhenNothingIsPublished() {
		MotherView.publishStandDims( new int[0], new float[0] );
		assertTrue( MotherView.standDim( 40 ) == 1f );
		int[] cells = { 40, 52 };
		float[] dims = { 0.25f, 0f };
		MotherView.publishStandDims( cells, dims );
		dims[0] = 1f;
		assertTrue( MotherView.standDim( 40 ) == 0.25f, "a copy, not the live array" );
		assertTrue( MotherView.standDim( 52 ) == 0f );
		assertTrue( MotherView.standDim( 7 ) == 1f, "a cell that is no stand of the ritual" );
		MotherView.publishStandDims( new int[0], new float[0] );
	}
}
