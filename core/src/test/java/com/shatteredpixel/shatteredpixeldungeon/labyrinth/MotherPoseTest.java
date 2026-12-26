package com.shatteredpixel.shatteredpixeldungeon.labyrinth;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.shatteredpixel.shatteredpixeldungeon.labyrinth.MotherPose.Action;
import com.shatteredpixel.shatteredpixeldungeon.labyrinth.MotherPose.Busy;
import com.shatteredpixel.shatteredpixeldungeon.sprites.CharSprite;
import org.junit.jupiter.api.Test;

class MotherPoseTest {

	@Test
	void nothingToDoWhenPoseMatches() {
		assertEquals( Action.NONE, MotherPose.decide( true, true, Busy.NONE ) );
		assertEquals( Action.NONE, MotherPose.decide( false, false, Busy.ATTACK ) );
	}

	@Test
	void sinksAtOnceWhenFree() {
		assertEquals( Action.SINK, MotherPose.decide( true, false, Busy.NONE ) );
	}

	@Test
	void sinkWaitsForAttackAndTransition() {
		assertEquals( Action.NONE, MotherPose.decide( true, false, Busy.ATTACK ) );
		assertEquals( Action.NONE, MotherPose.decide( true, false, Busy.TRANSITION ) );
	}

	@Test
	void surfacesWithAnimationWhenFree() {
		assertEquals( Action.SURFACE, MotherPose.decide( false, true, Busy.NONE ) );
	}

	@Test
	void surfaceDuringAttackSwitchesPoseWithoutAnimation() {
		assertEquals( Action.SURFACE_INSTANT, MotherPose.decide( false, true, Busy.ATTACK ) );
	}

	@Test
	void surfaceWaitsForTransition() {
		assertEquals( Action.NONE, MotherPose.decide( false, true, Busy.TRANSITION ) );
	}

	@Test
	void dyingIsNeverInterrupted() {
		for (boolean want : new boolean[]{ true, false }) {
			for (boolean shown : new boolean[]{ true, false }) {
				assertEquals( Action.NONE, MotherPose.decide( want, shown, Busy.DYING ) );
			}
		}
	}

	@Test
	void transitionsDoNotCutAMoveOrIdleButAttackAndDeathDo() {
		assertFalse( MotherPose.mayInterruptTransition( false, false ) );
		assertTrue( MotherPose.mayInterruptTransition( true, false ) );
		assertTrue( MotherPose.mayInterruptTransition( false, true ) );
	}

	@Test
	void raiseKeepsWaterlineOnCellRow11() {
		assertEquals( 3 / 16f, MotherPose.PERSPECTIVE_RAISE, 0f );
	}

	@Test
	void submergedMotherIsNeverDrawnFaint() {
		assertTrue( MotherPose.refusesState( CharSprite.State.INVISIBLE ) );
		assertFalse( MotherPose.refusesState( CharSprite.State.BURNING ) );
	}
}
