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

import com.watabou.noosa.Gizmo;
import com.watabou.noosa.Group;
import com.watabou.noosa.PointerArea;

import java.io.IOException;
import java.lang.reflect.Field;
import java.lang.reflect.Modifier;
import java.lang.reflect.ParameterizedType;
import java.lang.reflect.Type;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import org.junit.jupiter.api.Test;

class UiConceptsTest {

	private static final String PKG = "com.shatteredpixel.shatteredpixeldungeon.";
	//every class whose Gizmo fields must be in the dictionary: a new upstream field fails here, on purpose
	private static final String[] COVERED = { "scenes.GameScene", "ui.StatusPane", "ui.Toolbar", "ui.MenuPane",
			"ui.BossHealthBar", "labyrinth.EssenceBar", "labyrinth.SoulPowerBar", "ui.AttackIndicator", "ui.LootIndicator",
			"ui.ActionIndicator", "ui.ResumeIndicator" };

	private static boolean gizmoType( Class<?> c ) {
		return Gizmo.class.isAssignableFrom( c );
	}

	//"Owner.field" or "Owner.field[]" for each field holding a Gizmo, a Gizmo array or a list of Gizmos
	private static List<String> gizmoFieldKeys( Class<?> c ) {
		List<String> keys = new ArrayList<>();
		for (Field f : c.getDeclaredFields()) {
			if (f.isSynthetic()) continue;
			//a static pointer to the class's own live instance (Toolbar.instance) names nothing
			if (Modifier.isStatic( f.getModifiers() ) && f.getType().isAssignableFrom( f.getDeclaringClass() )) continue;
			String base = f.getDeclaringClass().getSimpleName() + "." + f.getName();
			Class<?> t = f.getType();
			if (gizmoType( t )) {
				keys.add( base );
			} else if (t.isArray() && gizmoType( t.getComponentType() )) {
				keys.add( base + "[]" );
			} else if (java.util.Collection.class.isAssignableFrom( t )) {
				Type g = f.getGenericType();
				if (g instanceof ParameterizedType) {
					Type[] args = ( (ParameterizedType)g ).getActualTypeArguments();
					if (args.length == 1 && args[0] instanceof Class && gizmoType( (Class<?>)args[0] )) keys.add( base + "[]" );
				}
			}
		}
		return keys;
	}

	@Test
	void everyGizmoFieldOfTheHudClassesHasAnEntry() throws ClassNotFoundException {
		List<String> missing = new ArrayList<>();
		for (String name : COVERED) {
			Class<?> c = Class.forName( PKG + name, false, UiConceptsTest.class.getClassLoader() );
			for (String key : gizmoFieldKeys( c )) {
				if (UiConcepts.find( key ) == null) missing.add( key );
			}
		}
		assertTrue( missing.isEmpty(), "dictionary entries missing: " + missing );
	}

	private static String readSource( String file ) throws IOException {
		String rel = "src/main/java/" + PKG.replace( '.', '/' ) + file;
		Path p = Paths.get( rel );
		if (!Files.exists( p )) p = Paths.get( "core/" + rel );
		return new String( Files.readAllBytes( p ), StandardCharsets.UTF_8 );
	}

	@Test
	void everySourceFindOccursExactlyOnceInItsFile() throws IOException {
		List<String> bad = new ArrayList<>();
		for (UiConcepts.Entry e : UiConcepts.entries()) {
			String src = readSource( e.srcFile );
			int count = 0;
			for (int at = src.indexOf( e.srcFind ); at >= 0; at = src.indexOf( e.srcFind, at + 1 )) count++;
			if (count != 1) bad.add( e.key + " -> " + e.srcFile + " [" + e.srcFind + "] x" + count );
		}
		assertTrue( bad.isEmpty(), "srcFind not unique: " + bad );
	}

	@Test
	void keysAreUniqueAndTextsAreFilledAndShort() {
		Set<String> seen = new HashSet<>();
		for (UiConcepts.Entry e : UiConcepts.entries()) {
			assertTrue( seen.add( e.key ), "duplicate key " + e.key );
			assertFalse( e.name.isEmpty(), e.key + " name" );
			assertFalse( e.purpose.isEmpty(), e.key + " purpose" );
			assertTrue( e.purpose.length() <= 80, e.key + " purpose is " + e.purpose.length() + " chars" );
			assertFalse( e.srcFind.contains( "\n" ), e.key + " srcFind spans lines" );
		}
	}

	@Test
	void theDictionaryHasTheFirstEntriesFromThePlan() {
		assertEquals( "Toolbar", UiConcepts.find( "GameScene.toolbar" ).name );
		assertEquals( "Status pane", UiConcepts.find( "GameScene.status" ).name );
		assertEquals( "Game log", UiConcepts.find( "GameScene.log" ).name );
		assertNotNull( UiConcepts.find( "Toolbar.btnQuick[]" ) );
		assertNotNull( UiConcepts.find( "class:EssenceBar" ) );
		assertNotNull( UiConcepts.find( "tag:debug.button" ) );
		assertNull( UiConcepts.find( "No.such" ) );
	}

	// ---- naming ----

	@Test
	void autoNamesSplitCamelCaseKeepAcronymsAndTurnBtnIntoButton() {
		assertEquals( "Journal button", UiConcepts.autoName( "btnJournal", -1 ) );
		assertEquals( "HP text", UiConcepts.autoName( "hpText", -1 ) );
		assertEquals( "Shield HP", UiConcepts.autoName( "shieldHP", -1 ) );
		assertEquals( "Hero info on bar", UiConcepts.autoName( "heroInfoOnBar", -1 ) );
		assertEquals( "Quick button 3", UiConcepts.autoName( "btnQuick", 2 ) );
		assertEquals( "XP bar", UiConcepts.autoName( "xpBar", -1 ) );
	}

	@Test
	void windowsAreNamedFromTheDictionaryElseHumanised() {
		assertEquals( "Window: Game menu", UiConcepts.windowName( "WndGame" ) );
		assertEquals( "Window: Inventory", UiConcepts.windowName( "WndBag" ) );
		assertEquals( "Window: Trade item", UiConcepts.windowName( "WndTradeItem" ) );
		assertEquals( "Window: Debug menu", UiConcepts.windowName( "DebugPager" ) );
	}

	@Test
	void aFieldWithAnEntryIsACuratedConcept() {
		UiFieldNames.Ref ref = new UiFieldNames.Ref( "GameScene", "toolbar", -1, null );
		UiTreeWalker.Naming n = UiConcepts.resolve( new Group(), ref, "GameScene.toolbar", true );
		assertEquals( "Toolbar", n.name );
		assertEquals( "GameScene.toolbar", n.key );
		assertTrue( n.concept );
		assertFalse( n.auto );
	}

	@Test
	void anIndexedEntryFillsInTheNumber() {
		UiFieldNames.Ref ref = new UiFieldNames.Ref( "Toolbar", "btnQuick", 2, null );
		UiTreeWalker.Naming n = UiConcepts.resolve( new Group(), ref, "Toolbar.btnQuick[2]", false );
		assertEquals( "Toolbar: quickslot 3", n.name );
		assertEquals( "Toolbar.btnQuick[]", n.key );
	}

	@Test
	void aFieldWithoutAnEntryGetsAnAutoNameWithATilde() {
		UiFieldNames.Ref ref = new UiFieldNames.Ref( "Nowhere", "btnThing", -1, null );
		UiTreeWalker.Naming n = UiConcepts.resolve( new Group(), ref, "Nowhere.btnThing", false );
		assertEquals( "Thing button~", n.name );
		assertTrue( n.auto );
		//a Group is not a Component: it folds into its parent until someone curates it
		assertFalse( n.concept );
	}

	@Test
	void aTagBeatsTheFieldAndTheClass() {
		Group g = new Group();
		UiConcepts.tag( g, "debug.button" );
		UiTreeWalker.Naming n = UiConcepts.resolve( g, new UiFieldNames.Ref( "A", "b", -1, null ), "A.b", false );
		assertEquals( "DEBUG button", n.name );
		assertTrue( n.concept );
	}

	@Test
	void aTopLevelPointerAreaWithNoFieldIsAnInputBlocker() {
		PointerArea area = new PointerArea( 0, 0, 5, 5 );
		try {
			assertEquals( "Input blocker (screen inset)", UiConcepts.resolve( area, null, "", true ).name );
			assertNull( UiConcepts.resolve( area, null, "", false ) );
		} finally {
			area.destroy();
		}
	}

	@Test
	void anObjectWithNothingToGoOnHasNoNaming() {
		assertNull( UiConcepts.resolve( new Group(), null, "", false ) );
	}

	@Test
	void movesAreListedByName() {
		assertEquals( "size, flipToolbar, toolbarMode", UiConcepts.movesText( UiConcepts.SIZE | UiConcepts.FLIP_TOOLBAR | UiConcepts.TOOLBAR_MODE ) );
		assertEquals( "", UiConcepts.movesText( 0 ) );
		assertEquals( "layered, smallOk", UiConcepts.movesText( UiConcepts.LAYERED | UiConcepts.SMALL_OK ) );
	}

	@Test
	void cutEndsWithTwoDots() {
		assertEquals( "abcd..", UiConcepts.cut( "abcdefgh", 6 ) );
		assertEquals( "abc", UiConcepts.cut( "abc", 6 ) );
	}
}
