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
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import org.junit.jupiter.api.Test;

class UiTreeTest {

	//0 Status        1 HP bar (in 0)     3 HP text (in 1)     2 Buffs (in 0)
	//4 Toolbar       5 Toolbar: quickslot 1 (in 4)
	private List<UiRecord> records() {
		List<UiRecord> r = new ArrayList<>();
		r.add( UiRecordTestSupport.withClass( 0, -1, 0, "Status pane", "StatusPane", "GameScene.status", 0, 0, 80, 40 ) );
		r.add( UiRecordTestSupport.withClass( 1, 0, 1, "HP bar", "Image", "StatusPane.hp", 30, 5, 40, 6 ) );
		r.add( UiRecordTestSupport.withClass( 2, 0, 1, "Hero buffs", "BuffIndicator", "StatusPane.buffs", 30, 15, 40, 10 ) );
		r.add( UiRecordTestSupport.withClass( 3, 1, 2, "HP numbers", "BitmapText", "StatusPane.hpText", 32, 5, 20, 6 ) );
		r.add( UiRecordTestSupport.withClass( 4, -1, 0, "Toolbar", "Toolbar", "GameScene.toolbar", 0, 329, 160, 26 ) );
		r.add( UiRecordTestSupport.withClass( 5, 4, 1, "Toolbar: quickslot 1", "QuickslotTool", "Toolbar.btnQuick[0]", 38, 329, 20, 26 ) );
		return r;
	}

	private static List<Integer> indices( List<UiTree.Row> rows ) {
		List<Integer> out = new ArrayList<>();
		for (UiTree.Row r : rows) out.add( r.index );
		return out;
	}

	private static Set<Integer> set( Integer... v ) {
		return new HashSet<>( Arrays.asList( v ) );
	}

	@Test
	void closedNodesHideTheirChildrenAndRootsComeFirstInRecordOrder() {
		UiTree t = new UiTree( records(), null );
		assertEquals( Arrays.asList( 0, 4 ), indices( t.flatten( set(), -1, false ) ) );
	}

	@Test
	void openingANodeShowsItsChildrenDepthFirst() {
		UiTree t = new UiTree( records(), null );
		assertEquals( Arrays.asList( 0, 1, 2, 4 ), indices( t.flatten( set( 0 ), -1, false ) ) );
		assertEquals( Arrays.asList( 0, 1, 3, 2, 4 ), indices( t.flatten( set( 0, 1 ), -1, false ) ) );
	}

	@Test
	void rowsKnowTheirDepthChildCountAndOpenState() {
		List<UiTree.Row> rows = new UiTree( records(), null ).flatten( set( 0 ), -1, false );
		UiTree.Row status = rows.get( 0 );
		assertEquals( 0, status.depth );
		assertEquals( 2, status.childCount );
		assertTrue( status.hasChildren );
		assertTrue( status.open );
		UiTree.Row hp = rows.get( 1 );
		assertEquals( 1, hp.depth );
		assertEquals( 1, hp.childCount );
		assertFalse( hp.open );
		assertFalse( rows.get( 2 ).hasChildren );
	}

	@Test
	void theSelectionIsAlwaysVisibleBecauseItsAncestorsOpen() {
		UiTree t = new UiTree( records(), null );
		List<Integer> rows = indices( t.flatten( set(), 3, false ) );
		assertTrue( rows.contains( 3 ), rows.toString() );
		assertEquals( Arrays.asList( 0, 1, 3, 2, 4 ), rows );
	}

	@Test
	void foldingAnAncestorOfTheSelectionDoesNotHideIt() {
		UiTree t = new UiTree( records(), null );
		assertTrue( indices( t.flatten( set( 1 ), 3, false ) ).contains( 3 ) );
	}

	@Test
	void aNodeWhoseParentIsNotKeptHangsFromTheNearestKeptAncestor() {
		List<UiRecord> r = records();
		//keep 0 and 3 only (1 is gone): 3 hangs from 0
		UiTree t = new UiTree( r, set( 0, 3 ) );
		assertEquals( Arrays.asList( 0, 3 ), indices( t.flatten( set( 0 ), -1, false ) ) );
		assertEquals( 1, t.flatten( set( 0 ), -1, false ).get( 0 ).childCount );
		assertEquals( 1, t.flatten( set( 0 ), -1, false ).get( 1 ).depth );
	}

	@Test
	void searchMatchesNamePathAndClassIgnoringCase() {
		List<UiRecord> r = records();
		assertTrue( UiTree.matches( r.get( 5 ), "QUICK" ) );
		assertTrue( UiTree.matches( r.get( 5 ), "btnquick" ) );
		assertTrue( UiTree.matches( r.get( 5 ), "quickslottool" ) );
		assertFalse( UiTree.matches( r.get( 5 ), "boss" ) );
		assertTrue( UiTree.matches( r.get( 0 ), "" ) );
	}

	@Test
	void theFilterKeepsMatchesAndTheirAncestors() {
		UiTree t = UiTree.filtered( records(), null, "hp" );
		assertEquals( Arrays.asList( 1, 3 ), t.matches() );
		List<Integer> rows = indices( t.flatten( set(), -1, true ) );
		assertEquals( Arrays.asList( 0, 1, 3 ), rows );
	}

	@Test
	void anEmptyQueryKeepsEverythingAndHasNoMatchList() {
		UiTree t = UiTree.filtered( records(), null, "" );
		assertEquals( Arrays.asList( 0, 4 ), indices( t.flatten( set(), -1, false ) ) );
		assertTrue( t.matches().isEmpty() );
	}

	@Test
	void aQueryWithNoMatchGivesAnEmptyTree() {
		UiTree t = UiTree.filtered( records(), null, "zzz" );
		assertTrue( t.flatten( set(), -1, true ).isEmpty() );
		assertTrue( t.matches().isEmpty() );
	}

	@Test
	void theFilterOnlyLooksInsideTheKeptSet() {
		UiTree t = UiTree.filtered( records(), set( 0, 1 ), "hp" );
		assertEquals( Arrays.asList( 1 ), t.matches() );
	}

	@Test
	void nextAndPreviousMatchWrapAround() {
		List<Integer> m = Arrays.asList( 1, 3, 5 );
		assertEquals( 3, UiTree.stepMatch( m, 1, 1 ) );
		assertEquals( 1, UiTree.stepMatch( m, 5, 1 ) );
		assertEquals( 5, UiTree.stepMatch( m, 1, -1 ) );
		assertEquals( 1, UiTree.stepMatch( m, 2, 1 ) );
		assertEquals( 5, UiTree.stepMatch( m, 2, -1 ) );
		assertEquals( -1, UiTree.stepMatch( new ArrayList<Integer>(), 2, 1 ) );
	}

	@Test
	void theMatchPositionIsOneBasedAndZeroWhenTheSelectionIsNotAMatch() {
		List<Integer> m = Arrays.asList( 1, 3, 5 );
		assertEquals( 2, UiTree.matchPosition( m, 3 ) );
		assertEquals( 0, UiTree.matchPosition( m, 4 ) );
	}

	@Test
	void pagesAreCountedAndFoundByRow() {
		assertEquals( 1, UiTree.pageCount( 0, 8 ) );
		assertEquals( 1, UiTree.pageCount( 8, 8 ) );
		assertEquals( 2, UiTree.pageCount( 9, 8 ) );
		assertEquals( 0, UiTree.pageOf( 7, 8 ) );
		assertEquals( 1, UiTree.pageOf( 8, 8 ) );
		assertEquals( 2, UiTree.clampPage( 5, 20, 8 ) );
		assertEquals( 0, UiTree.clampPage( -3, 20, 8 ) );
	}

	@Test
	void rowOfFindsTheSelectionsRowOrMinusOne() {
		List<UiTree.Row> rows = new UiTree( records(), null ).flatten( set( 0 ), -1, false );
		assertEquals( 1, UiTree.rowOf( rows, 1 ) );
		assertEquals( -1, UiTree.rowOf( rows, 3 ) );
	}

	@Test
	void indentGrowsSixPerLevelUpToSixLevelsThenDots() {
		assertEquals( 0f, UiTree.indentOf( 0 ), 0.001f );
		assertEquals( 12f, UiTree.indentOf( 2 ), 0.001f );
		assertEquals( 36f, UiTree.indentOf( 6 ), 0.001f );
		assertEquals( 36f, UiTree.indentOf( 9 ), 0.001f );
		List<UiRecord> r = records();
		UiTree.Row shallow = new UiTree.Row( 0, 3, false, false, 0 );
		UiTree.Row deep = new UiTree.Row( 0, 8, false, false, 0 );
		assertEquals( "Status pane", UiTree.label( shallow, r.get( 0 ) ) );
		assertEquals( "..Status pane", UiTree.label( deep, r.get( 0 ) ) );
	}

	@Test
	void aLabelShowsTheChildCountWhenThereAreChildren() {
		UiTree.Row parent = new UiTree.Row( 0, 0, true, false, 2 );
		assertEquals( "Status pane (2)", UiTree.label( parent, records().get( 0 ) ) );
	}

	private static Set<Integer> none() {
		return new HashSet<>();
	}

	@Test
	void aUserFoldBeatsTheRevealOfTheSelection() {
		UiTree t = new UiTree( records(), null );
		List<UiTree.Row> rows = t.flatten( set(), set( 1 ), 3, false );
		assertEquals( Arrays.asList( 0, 1, 2, 4 ), indices( rows ) );
		UiTree.Row hp = rows.get( 1 );
		assertFalse( hp.open );
		assertTrue( hp.selInside, "the selection shows on the nearest visible ancestor" );
		assertFalse( rows.get( 0 ).selInside );
	}

	@Test
	void aUserFoldBeatsASearchOpeningEverything() {
		UiTree t = UiTree.filtered( records(), null, "hp" );
		List<UiTree.Row> rows = t.flatten( set(), set( 0 ), 3, true );
		assertEquals( Arrays.asList( 0 ), indices( rows ) );
		assertTrue( rows.get( 0 ).selInside );
	}

	@Test
	void foldingAnExplicitlyOpenNodeClosesIt() {
		UiTree t = new UiTree( records(), null );
		assertEquals( Arrays.asList( 0, 4 ), indices( t.flatten( set( 0 ), set( 0 ), -1, false ) ) );
	}

	@Test
	void theMarkerOnlyAppearsWhenTheSelectionIsReallyInsideTheFoldedNode() {
		UiTree t = new UiTree( records(), null );
		assertFalse( t.flatten( none(), set( 1 ), 5, false ).get( 1 ).selInside );
		assertFalse( t.flatten( none(), set( 1 ), -1, false ).get( 1 ).selInside );
	}

	@Test
	void aRowWithTheSelectionInsideSaysSo() {
		UiTree.Row row = new UiTree.Row( 0, 0, true, false, 2, true );
		assertEquals( "Status pane (2) [sel inside]", UiTree.label( row, records().get( 0 ) ) );
	}

	@Test
	void thePageFollowsTheSelectionWhenItIsInTheRows() {
		List<UiTree.Row> rows = new UiTree( records(), null ).flatten( set( 0, 1 ), -1, false );
		//rows: 0 1 3 2 4 with 2 per page: record 2 is row 3, page 1
		assertEquals( 1, UiTree.pageFor( rows, 2, 2, 0 ) );
		assertEquals( 2, UiTree.pageFor( rows, 4, 2, 0 ) );
		assertEquals( 7, UiTree.pageFor( rows, 5, 2, 7 ), "not in the rows: the page stays" );
	}

	@Test
	void aNewSearchJumpsToItsFirstMatchUnlessTheSelectionIsAlreadyOne() {
		List<Integer> matches = Arrays.asList( 1, 3 );
		assertEquals( 1, UiTree.firstMatchJump( "", "hp", matches, 5 ) );
		assertEquals( -1, UiTree.firstMatchJump( "hp", "hp", matches, 5 ), "same query as before" );
		assertEquals( -1, UiTree.firstMatchJump( "", "hp", matches, 3 ), "already on a match" );
		assertEquals( -1, UiTree.firstMatchJump( "", "zzz", new ArrayList<Integer>(), 5 ), "nothing matched" );
	}
}
