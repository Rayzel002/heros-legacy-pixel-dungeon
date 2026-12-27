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
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import org.junit.jupiter.api.Test;

class DebugPagesTest {

	//Every label key the old menu offered: 36 on the hero page, the floor page, the teleport page and the spawn extra.
	private static final String[] OLD_ENTRY_KEYS = {
			"level1", "level5", "heal", "kill", "reveal", "upgrade", "strength", "kit", "essence", "random_essence",
			"remove_essence", "pool", "pool_empty", "clear_essences", "cycle_tier", "open_prison", "corruption_up",
			"corruption_down", "pool_cleanse", "mother_wake", "mother_seal", "set_level", "tengu_mask", "magic_caster",
			"magic_bolt", "deer_retry", "deer_gaze_freeze", "deer_skip_octant", "deer_charge_all", "give_flame",
			"deer_spawn_fawn", "deer_mirror_here", "deer_call_now", "deer_phase_two", "deer_burn_grove", "deer_refill_altar",
			"jump_town", "jump_floor", "jump_boss", "jump_hub", "jump_lair1", "jump_lair4", "sanctuary_reset",
			"tp_tap", "tp_back", "tp_start", "tp_exit", "tp_strongest", "tp_portal", "ui_inspector" };

	private static List<String> allLeafIds() {
		return allLeafIds( false );
	}

	private static List<String> allLeafIds( boolean folded ) {
		List<String> all = new ArrayList<>();
		for (DebugPages.Page page : DebugPages.Page.values()) {
			if (page == DebugPages.Page.MAIN) continue;
			if (folded && page == DebugPages.Page.SPAWN) continue;
			all.addAll( Arrays.asList( DebugPages.ids( page, folded ) ) );
		}
		return all;
	}

	@Test
	void everyOldEntryLandsOnExactlyOnePage() {
		List<String> labelKeys = new ArrayList<>();
		for (String id : allLeafIds()) labelKeys.add( DebugPages.labelKey( id ) );
		for (String old : OLD_ENTRY_KEYS) {
			int count = 0;
			for (String key : labelKeys) if (key.equals( old )) count++;
			//floors share one label key per kind, so only the non-floor keys must appear exactly once
			if (old.equals( "jump_floor" ) || old.equals( "jump_boss" ) || old.equals( "jump_town" )) {
				assertTrue( count >= 1, old + " missing" );
			} else {
				assertEquals( 1, count, old + " appears " + count + " times" );
			}
		}
	}

	@Test
	void noEntryIdRepeatsAcrossPages() {
		List<String> all = allLeafIds();
		assertEquals( new HashSet<>( all ).size(), all.size() );
	}

	@Test
	void floorJumpsFollowTheJumpTargets() {
		List<String> jumps = new ArrayList<>();
		for (String id : DebugPages.ids( DebugPages.Page.JUMP )) if (DebugPages.isFloorId( id )) jumps.add( id );
		assertEquals( DebugJump.targets().length, jumps.size() );
		for (int i = 0; i < jumps.size(); i++) {
			assertEquals( DebugJump.targets()[i], DebugPages.depthOf( jumps.get( i ) ) );
		}
	}

	@Test
	void nothingOnAnyPageIsNew() {
		Set<String> old = new HashSet<>( Arrays.asList( OLD_ENTRY_KEYS ) );
		for (String id : allLeafIds()) {
			String key = DebugPages.labelKey( id );
			assertTrue( old.contains( key ) || key.equals( "tp_boss" ), "unexpected entry " + key );
		}
	}

	@Test
	void mainPageLinksToEveryOtherPage() {
		Set<DebugPages.Page> linked = new HashSet<>( Arrays.asList( DebugPages.mainLinks( false ) ) );
		for (DebugPages.Page page : DebugPages.Page.values()) {
			if (page != DebugPages.Page.MAIN) assertTrue( linked.contains( page ), page + " not linked" );
		}
		assertEquals( 7, DebugPages.mainLinks( false ).length );
	}

	@Test
	void everyPageTitleKeyIsDistinct() {
		Set<String> keys = new HashSet<>();
		for (DebugPages.Page page : DebugPages.Page.values()) assertTrue( keys.add( DebugPages.titleKey( page ) ) );
	}

	@Test
	void deerEntriesKeepTodaysOrderOnTheBossPage() {
		List<String> boss = new ArrayList<>();
		for (String id : DebugPages.ids( DebugPages.Page.BOSSES )) boss.add( DebugPages.labelKey( id ) );
		List<String> deer = Arrays.asList( "deer_retry", "deer_gaze_freeze", "deer_skip_octant", "deer_charge_all",
				"give_flame", "deer_spawn_fawn", "deer_mirror_here", "deer_call_now", "deer_phase_two",
				"deer_burn_grove", "deer_refill_altar" );
		assertEquals( deer, boss.subList( boss.size() - deer.size(), boss.size() ) );
	}

	@Test
	void foldingMovesSpawnIntoTheBossPageAsItsFirstEntry() {
		String[] ids = DebugPages.ids( DebugPages.Page.BOSSES, true );
		assertEquals( "spawn_monster", ids[0] );
		assertEquals( DebugPages.ids( DebugPages.Page.BOSSES, false ).length + 1, ids.length );
		assertEquals( "page_monsters", DebugPages.labelKey( "spawn_monster" ) );
	}

	@Test
	void foldedMainPageDropsTheSpawnLinkAndFitsSevenRowsWithRepeat() {
		Set<DebugPages.Page> links = new HashSet<>( Arrays.asList( DebugPages.mainLinks( true ) ) );
		assertTrue( !links.contains( DebugPages.Page.SPAWN ) );
		assertEquals( 6, DebugPages.mainLinks( true ).length );
		assertEquals( 7, DebugPages.mainLinks( false ).length );
	}

	@Test
	void foldedBossPageIsRenamed() {
		assertEquals( "page_monsters_bosses", DebugPages.titleKey( DebugPages.Page.BOSSES, true ) );
		assertEquals( "page_bosses", DebugPages.titleKey( DebugPages.Page.BOSSES, false ) );
	}

	@Test
	void foldingLosesNothingEitherWay() {
		for (boolean folded : new boolean[]{ false, true }) {
			List<String> keys = new ArrayList<>();
			for (String id : allLeafIds( folded )) keys.add( DebugPages.labelKey( id ) );
			//the spawn page's own list is built by DebugVerbMenu, reached by the spawn entry or the spawn link
			if (folded) keys.add( "magic_caster" );
			for (String old : OLD_ENTRY_KEYS) {
				if (old.equals( "jump_floor" ) || old.equals( "jump_boss" ) || old.equals( "jump_town" )) continue;
				assertEquals( 1, java.util.Collections.frequency( keys, old ), old + " folded=" + folded );
			}
		}
	}

	@Test
	void spawnFoldsOnlyWhenEightRowsDoNotFit() {
		assertTrue( DebugPages.spawnFolded( 7 ) );
		assertTrue( !DebugPages.spawnFolded( 8 ) );
		assertTrue( !DebugPages.spawnFolded( 16 ) );
	}

	@Test
	void runtimeKeyFollowsTheBossOnlyForTheStrongestTeleport() {
		assertEquals( "tp_boss", DebugPages.runtimeLabelKey( "tp_strongest", true ) );
		assertEquals( "tp_strongest", DebugPages.runtimeLabelKey( "tp_strongest", false ) );
		assertEquals( "page_monsters", DebugPages.runtimeLabelKey( "spawn_monster", false ) );
		assertEquals( "jump_floor", DebugPages.runtimeLabelKey( "jump@3", false ) );
		assertEquals( "heal", DebugPages.runtimeLabelKey( "heal", true ) );
	}
}
