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
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import org.junit.jupiter.api.Test;

class UiHitsTest {

	private static final int ALWAYS = 0, WHEN_ACTIVE = 1, NEVER = 2;

	@Test
	void anActiveAreaEatsTapsOnItself() {
		assertTrue( UiHits.eats( UiRecordTestSupport.hitArea( 0, "a", 0, 0, 10, 10, WHEN_ACTIVE, true, false ) ) );
	}

	@Test
	void anInactiveAreaOnlyEatsWhenItAlwaysBlocks() {
		assertFalse( UiHits.eats( UiRecordTestSupport.hitArea( 0, "a", 0, 0, 10, 10, WHEN_ACTIVE, false, true ) ) );
		assertTrue( UiHits.eats( UiRecordTestSupport.hitArea( 0, "a", 0, 0, 10, 10, ALWAYS, false, true ) ) );
	}

	@Test
	void anAreaThatNeverBlocksNeverEats() {
		assertFalse( UiHits.eats( UiRecordTestSupport.hitArea( 0, "a", 0, 0, 10, 10, NEVER, true, true ) ) );
	}

	@Test
	void theStackListsHitAreasTopmostFirstEvenWhenInvisible() {
		List<UiRecord> r = new ArrayList<>();
		r.add( UiRecordTestSupport.hitArea( 0, "low", 0, 0, 50, 50, WHEN_ACTIVE, true, false ) );
		r.add( UiRecordTestSupport.node( 1, -1, 0, "picture", true, 0, 0, 50, 50 ) );
		r.add( UiRecordTestSupport.hitArea( 2, "high", 10, 10, 20, 20, ALWAYS, true, false ) );
		r.add( UiRecordTestSupport.hitArea( 3, "elsewhere", 80, 80, 5, 5, WHEN_ACTIVE, true, true ) );
		assertEquals( Arrays.asList( 2, 0 ), UiHits.stack( r, 15, 15 ) );
		assertEquals( Arrays.asList( 0 ), UiHits.stack( r, 40, 40 ) );
		assertTrue( UiHits.stack( r, 90, 10 ).isEmpty() );
	}

	@Test
	void theFirstEaterIsTheTopmostAreaThatBlocks() {
		List<UiRecord> r = new ArrayList<>();
		r.add( UiRecordTestSupport.hitArea( 0, "low", 0, 0, 50, 50, WHEN_ACTIVE, true, true ) );
		r.add( UiRecordTestSupport.hitArea( 1, "passes", 0, 0, 50, 50, NEVER, true, true ) );
		r.add( UiRecordTestSupport.hitArea( 2, "idle", 0, 0, 50, 50, WHEN_ACTIVE, false, true ) );
		List<Integer> stack = UiHits.stack( r, 5, 5 );
		assertEquals( Arrays.asList( 2, 1, 0 ), stack );
		assertEquals( 0, UiHits.firstEater( r, stack ) );
		assertEquals( -1, UiHits.firstEater( r, new ArrayList<Integer>() ) );
	}

	@Test
	void theDescriptionSaysHowItBlocksAndWhetherItEats() {
		assertEquals( "hit: blocks always, inactive - eats taps",
				UiHits.describe( UiRecordTestSupport.hitArea( 0, "a", 0, 0, 1, 1, ALWAYS, false, true ) ) );
		assertEquals( "hit: blocks when active, inactive - passes taps",
				UiHits.describe( UiRecordTestSupport.hitArea( 0, "a", 0, 0, 1, 1, WHEN_ACTIVE, false, true ) ) );
		assertEquals( "hit: never blocks, active - passes taps",
				UiHits.describe( UiRecordTestSupport.hitArea( 0, "a", 0, 0, 1, 1, NEVER, true, true ) ) );
	}

	// ---- real listener order ----

	private static List<UiRecord> threeAreas( Object a, Object b, Object c ) {
		List<UiRecord> r = new ArrayList<>();
		r.add( UiRecordTestSupport.hitAreaFor( 0, "a", 0, 0, 50, 50, WHEN_ACTIVE, true, a ) );
		r.add( UiRecordTestSupport.hitAreaFor( 1, "b", 0, 0, 50, 50, WHEN_ACTIVE, true, b ) );
		r.add( UiRecordTestSupport.hitAreaFor( 2, "c", 0, 0, 50, 50, WHEN_ACTIVE, true, c ) );
		return r;
	}

	@Test
	void theRealListenerOrderBeatsTheDrawOrder() {
		Object a = new Object(), b = new Object(), c = new Object();
		//newest listener first: c, then a, then b (draw order would say c, b, a)
		List<Object> listeners = Arrays.asList( c, a, b );
		assertEquals( Arrays.asList( 2, 0, 1 ), UiHits.stack( threeAreas( a, b, c ), 5, 5, listeners ) );
	}

	@Test
	void anAreaThatIsNotListeningGoesLastInDrawOrder() {
		Object a = new Object(), b = new Object(), c = new Object();
		List<Object> listeners = Arrays.asList( b );
		assertEquals( Arrays.asList( 1, 2, 0 ), UiHits.stack( threeAreas( a, b, c ), 5, 5, listeners ) );
		assertFalse( UiHits.listening( threeAreas( a, b, c ).get( 0 ), listeners ) );
		assertTrue( UiHits.listening( threeAreas( a, b, c ).get( 1 ), listeners ) );
	}

	@Test
	void withoutTheListenerListTheOrderIsTheDrawOrderAndSaysEstimated() {
		Object a = new Object(), b = new Object(), c = new Object();
		List<UiRecord> r = threeAreas( a, b, c );
		assertEquals( Arrays.asList( 2, 1, 0 ), UiHits.stack( r, 5, 5, null ) );
		assertEquals( "order: estimated", UiHits.orderText( r.get( 0 ), null ) );
	}

	@Test
	void theOrderTextGivesThePlaceInTheRealList() {
		Object a = new Object(), b = new Object();
		List<UiRecord> r = threeAreas( a, b, new Object() );
		List<Object> listeners = Arrays.asList( new Object(), b, a );
		assertEquals( "order: real, listener 3 of 3", UiHits.orderText( r.get( 0 ), listeners ) );
		assertEquals( "order: real, listener 2 of 3", UiHits.orderText( r.get( 1 ), listeners ) );
		assertEquals( "order: not listening", UiHits.orderText( r.get( 2 ), listeners ) );
	}

	@Test
	void listenersThatAreNotInTheSceneTreeAreOrphans() {
		Object inTree = "tree", leaked = "leak", notAnArea = "other";
		List<Object> listeners = Arrays.asList( leaked, inTree, notAnArea );
		java.util.Set<Object> tree = java.util.Collections.newSetFromMap( new java.util.IdentityHashMap<Object, Boolean>() );
		tree.add( inTree );
		UiHits.Describer d = o -> o == leaked ? new UiHits.Orphan( "Button", 1, 2, 3, 4 ) : o == inTree ? new UiHits.Orphan( "Tree", 0, 0, 1, 1 ) : null;
		List<String> lines = UiHits.orphanLines( listeners, tree, d );
		assertEquals( Arrays.asList( "orphan: Button x 1 y 2 w 3 h 4" ), lines );
		assertTrue( UiHits.orphanLines( null, tree, d ).isEmpty() );
	}
}
