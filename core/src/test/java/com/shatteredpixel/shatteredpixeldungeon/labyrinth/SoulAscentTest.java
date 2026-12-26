package com.shatteredpixel.shatteredpixeldungeon.labyrinth;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.shatteredpixel.shatteredpixeldungeon.labyrinth.SoulAscent.Stage;
import org.junit.jupiter.api.Test;

class SoulAscentTest {

	@Test
	void fadesInThenIdlesThenReleasesThenRises() {
		assertEquals( Stage.FADE_IN, SoulAscent.stage( 0.1f ) );
		assertEquals( Stage.IDLE, SoulAscent.stage( 0.5f ) );
		assertEquals( Stage.RELEASE, SoulAscent.stage( 1.3f ) );
		assertEquals( Stage.RISE, SoulAscent.stage( 1.9f ) );
	}

	@Test
	void overOnlyAfterTheRise() {
		assertFalse( SoulAscent.over( SoulAscent.TOTAL - 0.01f ) );
		assertTrue( SoulAscent.over( SoulAscent.TOTAL ) );
		assertEquals( 0.4f + 0.8f + 0.5f + 1.6f, SoulAscent.TOTAL, 1e-4f );
	}

	@Test
	void alphaRampsToBaseHoldsThenFadesToNothing() {
		assertEquals( 0f, SoulAscent.alpha( 0f ), 1e-4f );
		assertEquals( SoulAscent.SOUL_ALPHA / 2, SoulAscent.alpha( 0.2f ), 1e-4f );
		assertEquals( SoulAscent.SOUL_ALPHA, SoulAscent.alpha( 1.0f ), 1e-4f );
		assertEquals( SoulAscent.SOUL_ALPHA, SoulAscent.alpha( 1.7f ), 1e-4f );
		assertEquals( 0f, SoulAscent.alpha( SoulAscent.TOTAL ), 1e-4f );
		assertEquals( 0f, SoulAscent.alpha( SoulAscent.TOTAL + 5f ), 1e-4f );
	}

	@Test
	void liftIsZeroUntilTheRiseThenTwoCells() {
		assertEquals( 0f, SoulAscent.lift( 1.69f ), 1e-4f );
		assertEquals( 16f, SoulAscent.lift( 1.7f + 0.8f ), 1e-3f );
		assertEquals( 32f, SoulAscent.lift( SoulAscent.TOTAL ), 1e-4f );
		assertEquals( 32f, SoulAscent.lift( 99f ), 1e-4f );
	}

	@Test
	void baseAlphaIsTheAgreedValue() {
		assertEquals( 0.75f, SoulAscent.SOUL_ALPHA, 0f );
	}
}
