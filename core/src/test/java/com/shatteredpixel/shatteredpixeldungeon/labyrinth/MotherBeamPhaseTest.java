package com.shatteredpixel.shatteredpixeldungeon.labyrinth;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.shatteredpixel.shatteredpixeldungeon.labyrinth.MotherPose.Beam;
import com.shatteredpixel.shatteredpixeldungeon.labyrinth.MotherPose.Busy;
import org.junit.jupiter.api.Test;

class MotherBeamPhaseTest {

	private static Beam step( Beam now, boolean done, boolean charging, boolean firing, boolean sunk ) {
		return MotherPose.stepBeam( now, done, charging, firing, sunk );
	}

	@Test
	void toldWhileOpenRearsUp() {
		assertEquals( Beam.RISE, step( Beam.NONE, false, true, false, false ) );
	}

	@Test
	void toldWhileSunkStaysOnParticlesOnly() {
		assertEquals( Beam.NONE, step( Beam.NONE, false, true, false, true ) );
		assertEquals( Beam.NONE, step( Beam.NONE, false, false, true, true ) );
	}

	@Test
	void riseFinishesBeforeLooping() {
		assertEquals( Beam.RISE, step( Beam.RISE, false, true, false, false ) );
		assertEquals( Beam.LOOP, step( Beam.RISE, true, true, false, false ) );
	}

	@Test
	void riseFinishedAfterCancelRecovers() {
		assertEquals( Beam.RECOVER, step( Beam.RISE, true, false, false, false ) );
	}

	@Test
	void shotWaitsForRiseButCutsTheLoop() {
		assertEquals( Beam.RISE, step( Beam.RISE, false, true, true, false ) );
		assertEquals( Beam.FIRE, step( Beam.RISE, true, true, true, false ) );
		assertEquals( Beam.FIRE, step( Beam.LOOP, false, true, true, false ) );
	}

	@Test
	void loopHoldsWhileToldAndRecoversWhenCancelled() {
		assertEquals( Beam.LOOP, step( Beam.LOOP, false, true, false, false ) );
		assertEquals( Beam.RECOVER, step( Beam.LOOP, false, false, false, false ) );
	}

	@Test
	void fireRunsOutThenRecoversThenIdles() {
		assertEquals( Beam.FIRE, step( Beam.FIRE, false, false, false, false ) );
		assertEquals( Beam.RECOVER, step( Beam.FIRE, true, false, false, false ) );
		assertEquals( Beam.RECOVER, step( Beam.RECOVER, false, false, false, false ) );
		assertEquals( Beam.NONE, step( Beam.RECOVER, true, false, false, false ) );
	}

	@Test
	void shotWithoutATellStillShows() {
		assertEquals( Beam.FIRE, step( Beam.NONE, false, false, true, false ) );
	}

	@Test
	void sinkingWaitsWhileABeamPlays() {
		assertEquals( MotherPose.Action.NONE, MotherPose.decide( true, false, Busy.BEAM ) );
	}

	@Test
	void aShotThatCannotShowIsForgottenNotKept() {
		assertTrue( MotherPose.dropsShot( Beam.NONE, Beam.NONE, true ) );
		assertFalse( MotherPose.dropsShot( Beam.NONE, Beam.FIRE, true ) );
		assertFalse( MotherPose.dropsShot( Beam.RISE, Beam.RISE, true ) );
		assertFalse( MotherPose.dropsShot( Beam.NONE, Beam.NONE, false ) );
	}
}
