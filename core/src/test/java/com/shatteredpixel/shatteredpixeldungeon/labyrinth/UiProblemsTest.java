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
import java.util.List;

import org.junit.jupiter.api.Test;

class UiProblemsTest {

	private static List<UiProblems.Problem> find( List<UiRecord> r ) {
		return UiProblems.find( r, new UiConceptView( r ), 160, 355 );
	}

	private static boolean has( List<UiProblems.Problem> ps, UiProblems.Type type, int index ) {
		for (UiProblems.Problem p : ps) if (p.type == type && p.index == index) return true;
		return false;
	}

	@Test
	void aCleanScreenHasNoProblems() {
		List<UiRecord> r = new ArrayList<>();
		r.add( UiRecordTestSupport.node( 0, -1, 0, "Status", true, 0, 0, 80, 40 ) );
		r.add( UiRecordTestSupport.node( 1, -1, 0, "Toolbar", true, 0, 329, 160, 26 ) );
		assertTrue( find( r ).isEmpty() );
	}

	@Test
	void twoSiblingConceptsThatOverlapAreAProblemWithTheOtherNameAndTheSize() {
		List<UiRecord> r = new ArrayList<>();
		r.add( UiRecordTestSupport.node( 0, -1, 0, "Game log", true, 0, 302, 160, 25 ) );
		r.add( UiRecordTestSupport.node( 1, -1, 0, "Target prompt", true, 20, 295, 100, 17 ) );
		List<UiProblems.Problem> ps = find( r );
		assertTrue( has( ps, UiProblems.Type.OVERLAP, 0 ) || has( ps, UiProblems.Type.OVERLAP, 1 ) );
		UiProblems.Problem p = ps.get( 0 );
		assertTrue( p.reason.contains( "overlaps" ), p.reason );
		assertTrue( p.reason.contains( "100x10" ), p.reason );
	}

	@Test
	void onlyRootLevelConceptsAreCheckedForOverlap() {
		List<UiRecord> r = new ArrayList<>();
		r.add( UiRecordTestSupport.node( 0, -1, 0, "Toolbar", true, 0, 329, 160, 26 ) );
		r.add( UiRecordTestSupport.node( 1, 0, 1, "Toolbar: quickslot 1", true, 38, 329, 20, 26 ) );
		r.add( UiRecordTestSupport.node( 2, 0, 1, "Toolbar: quickslot 2", true, 50, 329, 20, 26 ) );
		assertFalse( has( find( r ), UiProblems.Type.OVERLAP, 1 ), "siblings inside a concept are its own business" );
	}

	@Test
	void conceptsMarkedLayeredStackByDesign() {
		List<UiRecord> r = new ArrayList<>();
		r.add( UiRecordTestSupport.keyed( 0, -1, 0, "Game log", "GameScene.log", 0, 302, 160, 25 ) );
		r.add( UiRecordTestSupport.keyed( 1, -1, 0, "Target prompt", "GameScene.prompt", 20, 295, 100, 17 ) );
		assertTrue( find( r ).isEmpty(), "the prompt toast is drawn over the log on purpose" );
	}

	@Test
	void theTablesLayeredAndSmallOkFlagsAreSet() {
		assertTrue( ( UiConcepts.find( "GameScene.prompt" ).moves & UiConcepts.LAYERED ) != 0 );
		assertTrue( ( UiConcepts.find( "StatusPane.heroInfoOnBar" ).moves & UiConcepts.SMALL_OK ) != 0 );
		assertTrue( ( UiConcepts.find( "StatusPane.buffs" ).moves & UiConcepts.SMALL_OK ) != 0 );
	}

	@Test
	void aSmallTapTargetInsideAConceptThatAllowsSmallOnesIsFine() {
		List<UiRecord> r = new ArrayList<>();
		r.add( UiRecordTestSupport.keyed( 0, -1, 0, "HP tap target", "StatusPane.heroInfoOnBar", 30, 5, 40, 6 ) );
		r.add( UiRecordTestSupport.hitAreaIn( 1, 0, "area", 30, 5, 40, 6 ) );
		r.add( UiRecordTestSupport.keyed( 2, -1, 0, "Hero buffs", "StatusPane.buffs", 30, 15, 50, 8 ) );
		r.add( UiRecordTestSupport.hitAreaIn( 3, 2, "buff icon", 30, 15, 7, 8 ) );
		r.add( UiRecordTestSupport.keyed( 4, -1, 0, "Some button", "Toolbar.btnWait", 100, 100, 40, 6 ) );
		r.add( UiRecordTestSupport.hitAreaIn( 5, 4, "other area", 100, 100, 40, 6 ) );
		List<UiProblems.Problem> ps = find( r );
		assertFalse( has( ps, UiProblems.Type.SMALL_TARGET, 1 ) );
		assertFalse( has( ps, UiProblems.Type.SMALL_TARGET, 3 ) );
		assertTrue( has( ps, UiProblems.Type.SMALL_TARGET, 5 ) );
	}

	@Test
	void clippingByAWindowOrScrollCameraIsTheirOwnBusiness() {
		List<UiRecord> r = new ArrayList<>();
		r.add( UiRecordTestSupport.clippedIn( "wnd:WndBag", 0, "Backpack item", 150, 100, 24, 24 ) );
		r.add( UiRecordTestSupport.clippedIn( "cam#2", 1, "Scroll row", 150, 140, 24, 24 ) );
		r.add( UiRecordTestSupport.clippedIn( "ui", 2, "Tag: loot", 150, 233, 24, 24 ) );
		List<UiProblems.Problem> ps = find( r );
		assertFalse( has( ps, UiProblems.Type.CLIPPED, 0 ) );
		assertFalse( has( ps, UiProblems.Type.CLIPPED, 1 ) );
		assertTrue( has( ps, UiProblems.Type.CLIPPED, 2 ) );
	}

	@Test
	void aProblemsKeyHasNoCoordinatesAndSurvivesAMove() {
		List<UiRecord> a = new ArrayList<>();
		a.add( UiRecordTestSupport.keyed( 0, -1, 0, "Boss bar", "GameScene.boss", 48, 32, 64, 16 ) );
		a.add( UiRecordTestSupport.keyed( 1, -1, 0, "Status pane", "GameScene.status", 0, 0, 86, 44 ) );
		List<UiRecord> b = new ArrayList<>();
		b.add( UiRecordTestSupport.keyed( 0, -1, 0, "Boss bar", "GameScene.boss", 50, 33, 64, 16 ) );
		b.add( UiRecordTestSupport.keyed( 1, -1, 0, "Status pane", "GameScene.status", 0, 0, 86, 44 ) );
		UiProblems.Problem pa = find( a ).get( 0 );
		UiProblems.Problem pb = find( b ).get( 0 );
		assertEquals( pa.key( a ), pb.key( b ) );
		assertEquals( "OVERLAP:GameScene.boss|GameScene.status", pa.key( a ) );
	}

	@Test
	void theKeyIsTheSameWhicheverRecordCameFirst() {
		List<UiRecord> a = new ArrayList<>();
		a.add( UiRecordTestSupport.keyed( 0, -1, 0, "A", "K.a", 0, 0, 50, 50 ) );
		a.add( UiRecordTestSupport.keyed( 1, -1, 0, "B", "K.b", 10, 10, 50, 50 ) );
		List<UiRecord> b = new ArrayList<>();
		b.add( UiRecordTestSupport.keyed( 0, -1, 0, "B", "K.b", 10, 10, 50, 50 ) );
		b.add( UiRecordTestSupport.keyed( 1, -1, 0, "A", "K.a", 0, 0, 50, 50 ) );
		assertEquals( find( a ).get( 0 ).key( a ), find( b ).get( 0 ).key( b ) );
	}

	//the portrait HUD hand map with the dictionary keys the live records carry
	@Test
	void thePortraitHandMapHasAtMostThreeProblems() {
		List<UiRecord> r = new ArrayList<>();
		r.add( UiRecordTestSupport.keyed( 0, -1, 0, "Status pane", "GameScene.status", 0, 0, 86, 44 ) );
		r.add( UiRecordTestSupport.keyed( 1, -1, 0, "Menu pane", "GameScene.menu", 114, 0, 46, 21 ) );
		r.add( UiRecordTestSupport.keyed( 2, -1, 0, "Danger indicator", "MenuPane.danger", 136, 22, 24, 16 ) );
		r.add( UiRecordTestSupport.keyed( 3, -1, 0, "DEBUG button", "tag:debug.button", 128, 40, 30, 14 ) );
		r.add( UiRecordTestSupport.keyed( 4, -1, 0, "Boss bar", "GameScene.boss", 48, 32, 64, 16 ) );
		r.add( UiRecordTestSupport.keyed( 5, -1, 0, "Essence bar", "class:EssenceBar", 2, 58, 40, 246 ) );
		r.add( UiRecordTestSupport.keyed( 6, -1, 0, "Tag: attack", "GameScene.attack", 136, 233, 24, 24 ) );
		r.add( UiRecordTestSupport.keyed( 7, -1, 0, "Tag: loot", "GameScene.loot", 136, 257, 24, 24 ) );
		r.add( UiRecordTestSupport.keyed( 8, -1, 0, "Game log", "GameScene.log", 0, 302, 160, 25 ) );
		r.add( UiRecordTestSupport.keyed( 9, -1, 0, "Target prompt", "GameScene.prompt", 20, 295, 100, 17 ) );
		r.add( UiRecordTestSupport.keyed( 10, -1, 0, "Toolbar", "GameScene.toolbar", 0, 329, 160, 26 ) );
		r.add( UiRecordTestSupport.keyed( 11, 10, 1, "Toolbar: quickslot 1", "Toolbar.btnQuick[]", 2, 331, 20, 22 ) );
		r.add( UiRecordTestSupport.keyed( 12, 10, 1, "Toolbar: quickslot 2", "Toolbar.btnQuick[]", 24, 331, 20, 22 ) );
		List<UiProblems.Problem> ps = find( r );
		assertTrue( ps.size() <= 3, ps.size() + " problems: " + ps.get( 0 ).label( r ) );
	}

	@Test
	void aParentAndItsChildNeverCountAsOverlapping() {
		List<UiRecord> r = new ArrayList<>();
		r.add( UiRecordTestSupport.node( 0, -1, 0, "Status", true, 0, 0, 80, 40 ) );
		r.add( UiRecordTestSupport.node( 1, 0, 1, "Buffs", true, 30, 15, 40, 10 ) );
		assertTrue( find( r ).isEmpty() );
	}

	@Test
	void aWindowOverTheHudIsAnIntendedStack() {
		List<UiRecord> r = new ArrayList<>();
		r.add( UiRecordTestSupport.node( 0, -1, 0, "Status", true, 0, 0, 80, 40 ) );
		r.add( UiRecordTestSupport.inWindow( 1, -1, 0, "Window: Game menu", 10, 10, 100, 100 ) );
		assertTrue( find( r ).isEmpty() );
	}

	@Test
	void invisibleBlockersAndTheInsetBarAreNotOverlaps() {
		List<UiRecord> r = new ArrayList<>();
		r.add( UiRecordTestSupport.node( 0, -1, 0, "Menu pane", true, 114, 0, 46, 21 ) );
		r.add( UiRecordTestSupport.hitArea( 1, "Input blocker", 100, 0, 60, 20, 0, true, false ) );
		r.add( UiRecordTestSupport.keyed( 2, -1, 0, "Inset black bar", "rule:inset_bar", 114, 0, 46, 20 ) );
		assertFalse( has( find( r ), UiProblems.Type.OVERLAP, 0 ) );
		assertFalse( has( find( r ), UiProblems.Type.OVERLAP, 2 ) );
	}

	@Test
	void anElementCutOffByItsCameraIsClipped() {
		List<UiRecord> r = new ArrayList<>();
		r.add( UiRecordTestSupport.clippedNode( 0, -1, 0, "Tag: loot", 150, 233, 24, 24 ) );
		assertTrue( has( find( r ), UiProblems.Type.CLIPPED, 0 ) );
	}

	@Test
	void anElementEntirelyOutsideItsCameraIsOffScreen() {
		List<UiRecord> r = new ArrayList<>();
		r.add( UiRecordTestSupport.offScreenNamed( 0, -1, 0, "Boss bar", 500, 0, 64, 16 ) );
		assertTrue( has( find( r ), UiProblems.Type.OFFSCREEN, 0 ) );
	}

	@Test
	void aVisibleElementWithNoWidthIsZeroSize() {
		List<UiRecord> r = new ArrayList<>();
		r.add( UiRecordTestSupport.zeroWidth( 0, -1, 0, "HP bar", 30, 5, 6 ) );
		List<UiProblems.Problem> ps = find( r );
		assertTrue( has( ps, UiProblems.Type.ZERO_SIZE, 0 ) );
		assertFalse( has( ps, UiProblems.Type.OFFSCREEN, 0 ), "zero size is reported once" );
	}

	@Test
	void aTapTargetSmallerThanSixteenByFourteenIsAProblemButAFairOneIsNot() {
		List<UiRecord> r = new ArrayList<>();
		r.add( UiRecordTestSupport.hitArea( 0, "tiny", 0, 40, 12, 10, 1, true, true ) );
		r.add( UiRecordTestSupport.hitArea( 1, "fair", 0, 80, 16, 14, 1, true, true ) );
		r.add( UiRecordTestSupport.hitArea( 2, "never blocks", 0, 120, 5, 5, 2, true, true ) );
		r.add( UiRecordTestSupport.hitArea( 3, "idle", 0, 160, 5, 5, 1, false, true ) );
		List<UiProblems.Problem> ps = find( r );
		assertTrue( has( ps, UiProblems.Type.SMALL_TARGET, 0 ) );
		assertFalse( has( ps, UiProblems.Type.SMALL_TARGET, 1 ) );
		assertFalse( has( ps, UiProblems.Type.SMALL_TARGET, 2 ) );
		assertFalse( has( ps, UiProblems.Type.SMALL_TARGET, 3 ) );
		assertTrue( ps.get( 0 ).reason.contains( "12x10" ) && ps.get( 0 ).reason.contains( "16x14" ), ps.get( 0 ).reason );
	}

	@Test
	void textThatSticksOutOfItsConceptIsAProblem() {
		List<UiRecord> r = new ArrayList<>();
		r.add( UiRecordTestSupport.node( 0, -1, 0, "Toolbar: quickslot 1", true, 10, 329, 20, 26 ) );
		r.add( UiRecordTestSupport.withText( 1, 0, 1, "count", false, "1234567", 10, 335, 30, 6 ) );
		List<UiProblems.Problem> ps = find( r );
		assertTrue( has( ps, UiProblems.Type.TEXT_OVERFLOW, 1 ) );
		assertTrue( ps.get( 0 ).reason.contains( "1234567" ), ps.get( 0 ).reason );
	}

	@Test
	void textInsideItsConceptIsFine() {
		List<UiRecord> r = new ArrayList<>();
		r.add( UiRecordTestSupport.node( 0, -1, 0, "HP bar", true, 10, 10, 50, 8 ) );
		r.add( UiRecordTestSupport.withText( 1, 0, 1, "numbers", false, "10/10", 20, 11, 20, 6 ) );
		assertTrue( find( r ).isEmpty() );
	}

	@Test
	void worldElementsAreNotChecked() {
		List<UiRecord> r = new ArrayList<>();
		r.add( UiRecordTestSupport.leaf( 0, -1, 0, "a", 0, 0, 50, 50, true ) );
		r.add( UiRecordTestSupport.leaf( 1, -1, 0, "b", 10, 10, 50, 50, true ) );
		assertTrue( find( r ).isEmpty() );
	}

	@Test
	void hiddenElementsAreNotChecked() {
		List<UiRecord> r = new ArrayList<>();
		r.add( UiRecordTestSupport.node( 0, -1, 0, "a", true, 0, 0, 50, 50 ) );
		r.add( UiRecordTestSupport.invisible( 1, -1, 0, "b", true, 10, 10, 50, 50 ) );
		assertTrue( find( r ).isEmpty() );
	}

	@Test
	void everyProblemHasAOneLineReasonAndAShortLabel() {
		List<UiRecord> r = new ArrayList<>();
		r.add( UiRecordTestSupport.clippedNode( 0, -1, 0, "Tag: loot", 150, 233, 24, 24 ) );
		for (UiProblems.Problem p : find( r )) {
			assertFalse( p.reason.contains( "\n" ) );
			assertTrue( p.label( r ).startsWith( "Tag: loot" ) );
		}
	}
}
