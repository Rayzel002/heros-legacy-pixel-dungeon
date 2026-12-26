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

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

class WardArtTest {

	@AfterEach
	void reset() {
		MotherView.clearBeam();
	}

	// ---- arcs ----

	@Test
	void arcFramesAreLitFirstThenDark() {
		assertEquals( 0, WardArt.arcFrame( 0, true ) );
		assertEquals( 2, WardArt.arcFrame( 2, true ) );
		assertEquals( 3, WardArt.arcFrame( 0, false ), "N dark" );
		assertEquals( 5, WardArt.arcFrame( 2, false ), "W dark" );
	}

	@Test
	void anArcIsLitUntilItsSealBreaks() {
		for (int arc = 0; arc < 3; arc++) assertTrue( WardArt.arcLit( arc, 0, false, true ), "all lit at the start" );
		assertFalse( WardArt.arcLit( 0, 1, false, true ), "light at 1: seal 0 is broken" );
		assertTrue( WardArt.arcLit( 1, 1, false, true ) );
		assertTrue( WardArt.arcLit( 2, 1, false, true ) );
		assertFalse( WardArt.arcLit( 1, 2, false, true ) );
		assertTrue( WardArt.arcLit( 2, 2, false, true ) );
	}

	@Test
	void theWardIsShownOnlyWhileShesCaged() {
		assertTrue( WardArt.shown( false, true ) );
		assertFalse( WardArt.shown( true, true ), "awake: the prison is gone" );
		assertFalse( WardArt.shown( false, false ), "dead" );
	}

	@Test
	void alphasAreSeventyAndFiftyPercent() {
		assertEquals( 0.7f, WardArt.ARC_ALPHA, 0.0001f );
		assertEquals( 0.5f, WardArt.BAR_ALPHA, 0.0001f );
	}

	// ---- bars ----

	@Test
	void everyArcHasThreeBars() {
		for (int arc = 0; arc < 3; arc++) assertEquals( 3, WardArt.barAngles( arc ).length );
		assertArrayEquals( new int[] { 240, 270, 300 }, WardArt.barAngles( 0 ) );
		assertArrayEquals( new int[] { 330, 15, 60 }, WardArt.barAngles( 1 ) );
		assertArrayEquals( new int[] { 120, 165, 210 }, WardArt.barAngles( 2 ) );
	}

	@Test
	void barFeetStandOnTheRimAndOppositeAnglesMirror() {
		for (int angle = 0; angle < 360; angle += 15) {
			float[] o = WardArt.barOffset( angle );
			assertEquals( WardArt.RIM, Math.hypot( o[0], o[1] ), 0.001, "angle " + angle );
			float[] opposite = WardArt.barOffset( angle + 180 );
			assertEquals( -o[0], opposite[0], 0.001f );
			assertEquals( -o[1], opposite[1], 0.001f );
		}
		assertEquals( 0f, WardArt.barOffset( 270 )[0], 0.001f );
		assertEquals( -WardArt.RIM, WardArt.barOffset( 270 )[1], 0.001f, "270 is straight up" );
	}

	@Test
	void barOriginPutsTheFootOnTheRimWithTheBarCentred() {
		float[] origin = WardArt.barOrigin( 270, 100f, 100f );
		assertEquals( 99f, origin[0], 0.001f, "3 px wide: one pixel left of the foot column" );
		assertEquals( 100f - 35 - 19, origin[1], 0.001f, "20 px tall: the bottom row is the foot" );
	}

	@Test
	void shimmerPingPongsThroughThreeFrames() {
		int[] seen = new int[8];
		for (int tick = 0; tick < 8; tick++) seen[tick] = WardArt.barFrame( 0, tick, false );
		assertArrayEquals( new int[] { 0, 1, 2, 1, 0, 1, 2, 1 }, seen );
		assertEquals( 1, WardArt.barFrame( 1, 0, false ), "bars are out of step with each other" );
	}

	@Test
	void aStrainedBarUsesTheVioletFrame() {
		for (int tick = 0; tick < 6; tick++) assertEquals( 3, WardArt.barFrame( 2, tick, true ) );
	}

	@Test
	void strainedMeansWithinToleranceOfTheBeamAndWrapsAround() {
		assertTrue( WardArt.strained( 165, 142, WardArt.STRAIN_TOLERANCE ) );
		assertTrue( WardArt.strained( 120, 142, WardArt.STRAIN_TOLERANCE ) );
		assertFalse( WardArt.strained( 270, 142, WardArt.STRAIN_TOLERANCE ) );
		assertTrue( WardArt.strained( 350, 10, 30 ), "20 degrees apart across zero" );
		assertFalse( WardArt.strained( 165, WardArt.NO_BEAM, 360 ), "no beam strains nothing" );
	}

	@Test
	void beamAngleIsTheScreenAngleFromHerToTheTarget() {
		int w = 20;
		int her = 5 * w + 5;
		assertEquals( 0f, WardArt.angleTo( her, her + 3, w ), 0.001f, "right" );
		assertEquals( 90f, WardArt.angleTo( her, her + 3 * w, w ), 0.001f, "down" );
		assertEquals( 270f, WardArt.angleTo( her, her - 3 * w, w ), 0.001f, "up" );
		assertEquals( WardArt.NO_BEAM, WardArt.angleTo( her, -1, w ), 0.001f );
		assertEquals( WardArt.NO_BEAM, WardArt.angleTo( her, her, w ), 0.001f, "no direction on her own cell" );
	}

	@Test
	void flickerAlternatesBetweenFullAndDimmed() {
		assertEquals( WardArt.BAR_ALPHA, WardArt.flickerAlpha( 0 ), 0.0001f );
		assertTrue( WardArt.flickerAlpha( 1 ) < WardArt.BAR_ALPHA );
	}

	// ---- the beam the render thread reads ----

	@Test
	void theBeamIsPublishedAndCleared() {
		assertEquals( -1, MotherView.beam() );
		MotherView.publishBeam( 123 );
		assertEquals( 123, MotherView.beam() );
		MotherView.clearBeam();
		assertEquals( -1, MotherView.beam() );
	}

	@Test
	void aReloadDropsAPublishedBeam() {
		MotherView.publishBeam( 77 );
		new BeamClock().restored();
		assertEquals( -1, MotherView.beam(), "a beam told before quitting must not strain the bars after loading" );
	}

	// ---- front and back ----

	@Test
	void barsSouthOfTheCentreStandInFrontOfHer() {
		assertTrue( WardArt.inFront( 90 ), "straight down the screen" );
		assertTrue( WardArt.inFront( 15 ) );
		assertTrue( WardArt.inFront( 165 ) );
		assertFalse( WardArt.inFront( 270 ), "straight up is behind her" );
		assertFalse( WardArt.inFront( 330 ) );
		assertFalse( WardArt.inFront( 210 ) );
	}

	@Test
	void theHorizonLineIsBehindHer() {
		assertFalse( WardArt.inFront( 0 ) );
		assertFalse( WardArt.inFront( 180 ) );
	}

	@Test
	void theNorthArcIsAllBehindAndTheOthersAreSplit() {
		for (int angle : WardArt.barAngles( 0 )) assertFalse( WardArt.inFront( angle ), "N arc " + angle );
		assertTrue( WardArt.inFront( WardArt.barAngles( 1 )[2] ), "E arc 60" );
		assertFalse( WardArt.inFront( WardArt.barAngles( 1 )[0] ), "E arc 330" );
		assertTrue( WardArt.inFront( WardArt.barAngles( 2 )[0] ), "W arc 120" );
		assertFalse( WardArt.inFront( WardArt.barAngles( 2 )[2] ), "W arc 210" );
	}
}
