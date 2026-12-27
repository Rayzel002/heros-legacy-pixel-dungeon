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

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import org.junit.jupiter.api.Test;

class UiCaptureTest {

	private static final UiCapture.Combo ORIGINAL = new UiCapture.Combo( 1, true, false );

	@Test
	void aScreenThatCannotRunTheBigInterfaceCapturesSizeZeroInFourWays() {
		List<UiCapture.Combo> c = UiCapture.combos( false, false );
		assertEquals( 4, c.size() );
		for (UiCapture.Combo x : c) assertEquals( 0, x.size );
		assertEquals( new UiCapture.Combo( 0, false, false ), c.get( 0 ) );
	}

	@Test
	void aBigScreenAlsoCapturesSizesOneAndTwoWithoutToolbarFlipsWhichTheyIgnore() {
		List<UiCapture.Combo> c = UiCapture.combos( true, true );
		assertEquals( 8, c.size() );
		int sizeOne = 0, sizeTwo = 0;
		for (UiCapture.Combo x : c) {
			if (x.size == 1) sizeOne++;
			if (x.size == 2) sizeTwo++;
			if (x.size > 0) assertTrue( x.flipToolbar, "the player's own toolbar flip is kept" );
		}
		assertEquals( 2, sizeOne );
		assertEquals( 2, sizeTwo );
	}

	@Test
	void everyCombinationIsDifferent() {
		Set<String> seen = new HashSet<>();
		for (UiCapture.Combo x : UiCapture.combos( true, false )) assertTrue( seen.add( x.toString() ), x.toString() );
	}

	private static List<UiCapture.Kind> run( UiCapture.Machine m, int ticks ) {
		List<UiCapture.Kind> kinds = new ArrayList<>();
		for (int i = 0; i < ticks; i++) kinds.add( m.tick().kind );
		return kinds;
	}

	@Test
	void eachCombinationIsAppliedThenGivenTwoRefreshesThenDumped() {
		UiCapture.Machine m = new UiCapture.Machine( UiCapture.combos( false, false ), ORIGINAL, 2 );
		List<UiCapture.Kind> k = run( m, 9 );
		assertEquals( UiCapture.Kind.APPLY, k.get( 0 ) );
		assertEquals( UiCapture.Kind.NONE, k.get( 1 ) );
		assertEquals( UiCapture.Kind.DUMP, k.get( 2 ) );
		assertEquals( UiCapture.Kind.APPLY, k.get( 3 ) );
		assertEquals( UiCapture.Kind.DUMP, k.get( 5 ) );
	}

	@Test
	void afterTheLastDumpTheOriginalSettingsAreRestoredAndNothingMoreHappens() {
		UiCapture.Machine m = new UiCapture.Machine( UiCapture.combos( false, false ), ORIGINAL, 2 );
		int applies = 0, dumps = 0;
		UiCapture.Action restore = null;
		for (int i = 0; i < 40 && restore == null; i++) {
			UiCapture.Action a = m.tick();
			if (a.kind == UiCapture.Kind.APPLY) applies++;
			if (a.kind == UiCapture.Kind.DUMP) dumps++;
			if (a.kind == UiCapture.Kind.RESTORE) restore = a;
		}
		assertEquals( 4, applies );
		assertEquals( 4, dumps );
		assertNotNull( restore );
		assertEquals( ORIGINAL, restore.combo );
		assertTrue( m.restorePending(), "restoring is only done once the driver says so" );
		m.restored();
		assertFalse( m.restorePending() );
		assertFalse( m.running() );
		assertEquals( UiCapture.Kind.NONE, m.tick().kind );
	}

	@Test
	void cancelRestoresAtOnceAndOnlyOnce() {
		UiCapture.Machine m = new UiCapture.Machine( UiCapture.combos( false, false ), ORIGINAL, 2 );
		m.tick();
		UiCapture.Action a = m.cancel();
		assertEquals( UiCapture.Kind.RESTORE, a.kind );
		assertEquals( ORIGINAL, a.combo );
		assertTrue( m.restorePending() );
		assertEquals( UiCapture.Kind.NONE, m.tick().kind );
		m.restored();
		assertEquals( UiCapture.Kind.NONE, m.cancel().kind );
	}

	@Test
	void cancellingBeforeAnythingChangedStillRestoresHarmlessly() {
		UiCapture.Machine m = new UiCapture.Machine( UiCapture.combos( false, false ), ORIGINAL, 2 );
		assertEquals( UiCapture.Kind.RESTORE, m.cancel().kind );
	}

	@Test
	void aRestoreThatFailedStaysPendingSoItIsTriedAgain() {
		UiCapture.Machine m = new UiCapture.Machine( UiCapture.combos( false, false ), ORIGINAL, 2 );
		m.cancel();
		assertTrue( m.restorePending() );
		assertEquals( UiCapture.Kind.RESTORE, m.retryRestore().kind );
		m.restored();
		assertEquals( UiCapture.Kind.NONE, m.retryRestore().kind );
	}

	@Test
	void progressCountsTheCombinationBeingCaptured() {
		UiCapture.Machine m = new UiCapture.Machine( UiCapture.combos( false, false ), ORIGINAL, 2 );
		assertEquals( "cap 1/4", m.progress() );
		run( m, 3 );
		assertEquals( "cap 2/4", m.progress() );
	}

	@Test
	void theRestoreFileHasThreeLinesAndRoundTrips() {
		UiCapture.Combo c = new UiCapture.Combo( 2, true, true );
		assertEquals( c, UiCapture.parse( UiCapture.serialize( c ) ) );
		assertEquals( new UiCapture.Combo( 0, false, true ), UiCapture.parse( "size=0\r\nflipTags=false\r\nflipToolbar=true\r\n" ) );
	}

	@Test
	void aDamagedRestoreFileGivesNothingRatherThanWrongSettings() {
		assertNull( UiCapture.parse( "" ) );
		assertNull( UiCapture.parse( "size=banana\nflipTags=true\nflipToolbar=false" ) );
		assertNull( UiCapture.parse( "size=1\nflipTags=true" ) );
		assertNull( UiCapture.parse( "size=7\nflipTags=true\nflipToolbar=false" ) );
	}

	@Test
	void theFullComboListSupportsTheSizesThatExist() {
		for (UiCapture.Combo x : UiCapture.combos( true, false )) assertTrue( x.size >= 0 && x.size <= 2 );
	}

	@Test
	void aCaptureMayStartOnlyWithNoPendingRestoreAndNoWindowOpen() {
		assertTrue( UiCapture.mayStart( null, false ) );
		assertFalse( UiCapture.mayStart( null, true ), "a window would be closed by the scene rebuild" );
		UiCapture.Machine pending = new UiCapture.Machine( UiCapture.combos( false, false ), ORIGINAL, 2 );
		assertFalse( UiCapture.mayStart( pending, false ), "the player's settings are not back yet" );
		pending.cancel();
		assertFalse( UiCapture.mayStart( pending, false ), "still not back until the driver says so" );
		pending.restored();
		assertTrue( UiCapture.mayStart( pending, false ) );
	}

	@Test
	void theOriginalIsNeverTakenFromACaptureThatIsStillChangingSettings() {
		UiCapture.Machine running = new UiCapture.Machine( UiCapture.combos( false, false ), ORIGINAL, 2 );
		running.tick();
		assertFalse( UiCapture.mayStart( running, false ) );
	}
}
