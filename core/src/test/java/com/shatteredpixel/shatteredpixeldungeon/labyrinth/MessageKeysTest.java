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

import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.io.FileInputStream;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Properties;

//Every text key our code builds from an enum value must exist, or the game shows "!!!NO TEXT FOUND!!!".
//Messages lowercases keys, so the check does too.
class MessageKeysTest {

	private static final String FILE = "src/main/assets/messages/custom/custom.properties";

	private static final Properties TEXT = new Properties();

	@BeforeAll
	static void load() throws IOException {
		try (InputStreamReader in = new InputStreamReader( new FileInputStream( FILE ), StandardCharsets.UTF_8 )) {
			TEXT.load( in );
		}
	}

	private static boolean has( String key ) {
		return TEXT.containsKey( key.toLowerCase( Locale.ENGLISH ) );
	}

	private static void assertAll( List<String> missing ) {
		assertTrue( missing.isEmpty(), "missing text keys: " + missing );
	}

	@Test
	void everyEssenceTypeHasAName() {
		List<String> missing = new ArrayList<>();
		for (EssenceType type : EssenceType.values()) {
			String key = "labyrinth.essencetype." + type.id() + "_name";
			if (!has( key )) missing.add( key );
		}
		assertAll( missing );
	}

	@Test
	void everyPassiveHasText() {
		List<String> missing = new ArrayList<>();
		for (EssencePassive passive : EssencePassive.values()) {
			String key = "labyrinth.essencepassive." + passive.id();
			if (!has( key )) missing.add( key );
		}
		assertAll( missing );
	}

	@Test
	void everyActiveHasANameAndDescription() {
		List<String> missing = new ArrayList<>();
		for (EssenceActive active : EssenceActive.values()) {
			for (String suffix : new String[]{ "_name", "_desc" }) {
				String key = "labyrinth.essenceactive." + active.id() + suffix;
				if (!has( key )) missing.add( key );
			}
		}
		for (String key : new String[]{ "labyrinth.essenceactive.throw_name", "labyrinth.essenceactive.let_go_name" }) {
			if (!has( key )) missing.add( key );
		}
		assertAll( missing );
	}

	@Test
	void everyStatAndThemeHasText() {
		List<String> missing = new ArrayList<>();
		for (EssenceStat stat : EssenceStat.values()) {
			String key = "labyrinth.essencestat." + stat.name();
			if (!has( key )) missing.add( key );
		}
		if (!has( "labyrinth.essencestat.none" )) missing.add( "labyrinth.essencestat.none" );
		for (EssenceFamily family : EssenceFamily.values()) {
			String key = "labyrinth.essencefamily." + family.theme;
			if (!has( key )) missing.add( key );
		}
		assertAll( missing );
	}

	//DebugEssenceMenu has no parent class, so a missing key here has no fallback (seen in play as NO TEXT FOUND).
	@Test
	void debugEssenceMenuHasItsTexts() {
		List<String> missing = new ArrayList<>();
		for (String k : new String[]{ "body", "give_title", "remove_title", "not_yet", "slot", "slot_core",
				"none_held", "removed" }) {
			String key = "labyrinth.debugessencemenu." + k;
			if (!has( key )) missing.add( key );
		}
		assertAll( missing );
	}

	@Test
	void debugMenuPagesHaveTextForEveryEntry() {
		List<String> missing = new ArrayList<>();
		for (String k : new String[]{ "back", "repeat", "here", "title", "body", "button" }) {
			if (!has( "labyrinth.debugmenu." + k )) missing.add( "labyrinth.debugmenu." + k );
		}
		for (DebugPages.Page page : DebugPages.Page.values()) {
			String key = "labyrinth.debugmenu." + DebugPages.titleKey( page );
			if (!has( key )) missing.add( key );
			key = "labyrinth.debugmenu." + DebugPages.titleKey( page, true );
			if (!has( key )) missing.add( key );
			for (String id : DebugPages.ids( page )) {
				String label = "labyrinth.debugmenu." + DebugPages.labelKey( id );
				if (!has( label )) missing.add( label );
			}
		}
		for (String k : new String[]{ "tp_boss", "tp_strongest" }) {
			if (!has( "labyrinth.debugmenu." + k )) missing.add( k );
		}
		assertAll( missing );
	}

	@Test
	void debugMenuRuntimeLabelKeysExist() {
		List<String> missing = new ArrayList<>();
		for (boolean folded : new boolean[]{ false, true }) {
			for (DebugPages.Page page : DebugPages.Page.values()) {
				for (String id : DebugPages.ids( page, folded )) {
					for (boolean boss : new boolean[]{ false, true }) {
						String key = "labyrinth.debugmenu." + DebugPages.runtimeLabelKey( id, boss );
						if (!has( key )) missing.add( key + " (" + id + ")" );
					}
				}
			}
		}
		assertAll( missing );
	}

	@Test
	void debugWarriorTextsExist() {
		List<String> missing = new ArrayList<>();
		for (String k : new String[]{ "set_level", "tengu_mask", "magic_caster", "magic_bolt" }) {
			String key = "labyrinth.debugmenu." + k;
			if (!has( key )) missing.add( key );
		}
		for (String k : new String[]{ "level_title", "level_body", "level_to", "level_done", "level_already",
				"mask_classless", "mask_held", "mask_cleared", "no_line", "caster_hint", "bolt_hit" }) {
			String key = "labyrinth.debugwarrior." + k;
			if (!has( key )) missing.add( key );
			else if (TEXT.getProperty( key.toLowerCase( Locale.ENGLISH ) ).contains( "\u2014" )) missing.add( key + " (em dash)" );
		}
		assertAll( missing );
	}

	@Test
	void everySwapRefusalAndGreyedReasonHasText() {
		List<String> missing = new ArrayList<>();
		for (SwapRules.Result result : SwapRules.Result.values()) {
			if (result == SwapRules.Result.OK) continue;
			String key = "labyrinth.ratverb.swap_" + result.name();
			if (!has( key )) missing.add( key );
		}
		for (EssenceBarModel.Reason reason : EssenceBarModel.Reason.values()) {
			if (reason == EssenceBarModel.Reason.NONE) continue;
			String key = "labyrinth.essencebarbutton.reason_" + reason.name();
			if (!has( key )) missing.add( key );
		}
		assertAll( missing );
	}

	@Test
	void everyTimeLabelAndTheInstantRefusalHaveText() {
		List<String> missing = new ArrayList<>();
		for (float time : new float[]{ 0f, 0.5f, 1f, 2f }) {
			for (String group : new String[]{ "essencebarbutton", "essenceactive" }) {
				String key = "labyrinth." + group + "." + ActiveTimes.labelKey( time );
				if (!has( key )) missing.add( key );
			}
		}
		for (String key : new String[]{ "labyrinth.essenceactives.instant_used" }) {
			if (!has( key )) missing.add( key );
		}
		assertAll( missing );
	}

	@Test
	void holdAndRakeTextsExist() {
		List<String> missing = new ArrayList<>();
		for (String key : new String[]{ "labyrinth.holdverb.throw_cost",
				"labyrinth.holdverb.throw_short", "labyrinth.brandverb.raked" }) {
			if (!has( key )) missing.add( key );
		}
		assertAll( missing );
	}

	@Test
	void everyBeastHasANameAndDescription() {
		List<String> missing = new ArrayList<>();
		for (BeastKind kind : BeastKind.values()) {
			for (String suffix : new String[]{ "_name", "_desc" }) {
				String key = "labyrinth.sacredbeast." + kind.id() + suffix;
				if (!has( key )) missing.add( key );
			}
			for (String key : new String[]{ "labyrinth.hallproptilemap.name_" + kind.lair(), "labyrinth.hallproptilemap.desc_" + kind.lair() }) {
				if (!has( key )) missing.add( key );
			}
		}
		assertAll( missing );
	}

	@Test
	void gateConfirmWindowTextsExistForAllSixLairs() {
		List<String> missing = new ArrayList<>();
		for (int lair = 0; lair < SanctuaryRules.LAIRS; lair++) {
			for (String prefix : new String[]{ "gate_title_", "gate_body_" }) {
				String key = "labyrinth.sanctuaryhublevel." + prefix + lair;
				if (!has( key )) missing.add( key );
			}
		}
		for (String key : new String[]{ "labyrinth.sanctuaryhublevel.gate_enter", "labyrinth.sanctuaryhublevel.gate_wait" }) {
			if (!has( key )) missing.add( key );
		}
		assertAll( missing );
	}

	@Test
	void sanctuaryTextsExist() {
		List<String> missing = new ArrayList<>();
		for (String key : new String[]{ "labyrinth.shrinekeeper.name", "labyrinth.shrinekeeper.desc",
				"labyrinth.shrinekeeper.line", "labyrinth.shrinekeeper.line_plaques", "labyrinth.shrinekeeper.class_warrior", "labyrinth.shrinekeeper.class_generic", "labyrinth.sanctuaryhublevel.closed", "labyrinth.sanctuaryhublevel.sealed",
				"labyrinth.sanctuary.beast_falls", "labyrinth.sanctuary.twin_fades", "labyrinth.sanctuary.portal_opens",
				"labyrinth.sanctuary.reset", "labyrinth.essenceitem.desc_aspect",
				"labyrinth.debugmenu.jump_hub", "labyrinth.debugmenu.sanctuary_reset" }) {
			if (!has( key )) missing.add( key );
		}
		assertAll( missing );
	}

	@Test
	void motherPoolTextsExist() {
		List<String> missing = new ArrayList<>();
		for (String key : new String[]{ "labyrinth.lairlevel.pool_hint", "labyrinth.drownedshrine$grip.ondeath",
				"labyrinth.drownedshrine$grip.rankings_desc" }) {
			if (!has( key )) missing.add( key );
		}
		assertAll( missing );
	}

	//Phase two v5, the purification (build A): the drag, the braziers and the prayer.
	@Test
	void purificationTextsExist() {
		List<String> bad = new ArrayList<>();
		for (String key : new String[]{ "labyrinth.holybrazier.name", "labyrinth.holybrazier.desc", "labyrinth.holybrazier.desc_lit",
				"labyrinth.holybrazier.hint", "labyrinth.purification.pray", "labyrinth.purification.lit",
				"labyrinth.purification.stunned", "labyrinth.motherbehaviour.drag", "labyrinth.motherstunned.name",
				"labyrinth.motherstunned.desc" }) {
			if (!has( key ) || TEXT.getProperty( key, "" ).contains( "—" )) bad.add( key );
		}
		assertTrue( bad.isEmpty(), "missing, or with an em dash: " + bad );
		assertTrue( TEXT.getProperty( "labyrinth.motherbehaviour.phase2", "" ).toLowerCase( Locale.ENGLISH ).contains( "braziers" ),
				"the wake-up line points to the braziers" );
	}

	//The round-two patterns, the flood and the growing light are gone, and so are their texts.
	@Test
	void theRoundTwoPatternTextsAreGone() {
		for (String key : new String[]{ "labyrinth.motherbehaviour.pattern_tell", "labyrinth.motherbehaviour.paralysed",
				"labyrinth.motherbehaviour.light_grows", "labyrinth.motherbehaviour.endgame", "labyrinth.motherbehaviour.deluge_tell",
				"labyrinth.motherbehaviour.deluge_hit", "labyrinth.motherbehaviour$flood.ondeath",
				"labyrinth.motherbehaviour$flood.name", "labyrinth.motherbehaviour$flood.rankings_desc",
				"labyrinth.debugmenu.mother_endgame" }) {
			assertTrue( !has( key ), "dead text still present: " + key );
		}
	}

	@Test
	void shopWindowTextsExist() {
		List<String> missing = new ArrayList<>();
		for (String k : new String[]{ "buy", "left", "no_gold", "sold_out", "bag_full" }) {
			String key = "labyrinth.wndshop." + k;
			if (!has( key )) missing.add( key );
		}
		assertAll( missing );
	}

	@Test
	void closedShopLinesExist() {
		List<String> missing = new ArrayList<>();
		for (String key : new String[]{ "labyrinth.townsmith.closed", "labyrinth.towntrader.closed" }) {
			if (!has( key )) missing.add( key );
		}
		assertAll( missing );
	}

	@Test
	void townGateAndIntroTextsExist() {
		List<String> missing = new ArrayList<>();
		String[] keys = { "labyrinth.townlevel.shrine_shut", "labyrinth.townlevel.guild_shut",
				"labyrinth.labyrinth.intro_title", "labyrinth.labyrinth.intro_body" };
		for (String key : keys) {
			if (!has( key )) missing.add( key );
		}
		assertAll( missing );
	}

	@Test
	void mentorAndGuideTextsExist() {
		List<String> missing = new ArrayList<>();
		for (String k : new String[]{ "name", "desc" }) {
			String key = "labyrinth.mentor." + k;
			if (!has( key )) missing.add( key );
		}
		for (int step = 0; step <= GuideRules.DONE; step++) {
			String key = "labyrinth.mentor.step_" + step;
			if (!has( key )) missing.add( key );
		}
		if (!has( "labyrinth.guide.journal_title" )) missing.add( "labyrinth.guide.journal_title" );
		if (!has( "labyrinth.guide.filed" )) missing.add( "labyrinth.guide.filed" );
		for (int page = 0; page < GuideRules.PAGES; page++) {
			for (String k : new String[]{ "title", "body" }) {
				String key = "labyrinth.guide.step_" + page + "." + k;
				if (!has( key )) missing.add( key );
			}
		}
		assertAll( missing );
	}

	@Test
	void quarryTextsExist() {
		List<String> missing = new ArrayList<>();
		for (String key : new String[]{ "labyrinth.lairlevel.pillars", "labyrinth.lairlevel.pillar_name",
				"labyrinth.lairlevel.pillar_desc", "labyrinth.sanctuary.door_opens" }) {
			if (!has( key )) missing.add( key );
		}
		assertAll( missing );
	}

	@Test
	void warriorSliceTextsExist() {
		List<String> missing = new ArrayList<>();
		for (String key : new String[]{ "labyrinth.dyingbarbarian.name", "labyrinth.dyingbarbarian.desc",
				"labyrinth.dyingbarbarian.name_body", "labyrinth.dyingbarbarian.desc_body",
				"labyrinth.dyingbarbarian.line_last", "labyrinth.sacreditems.vanish",
				"labyrinth.classkit.granted", "labyrinth.classkit.granted_loose",
				"labyrinth.classgrant.became", "labyrinth.hallproptilemap.desc_0" }) {
			if (!has( key )) missing.add( key );
		}
		assertAll( missing );
	}

	@Test
	void hallTextsExist() {
		List<String> missing = new ArrayList<>();
		for (int lair = 0; lair < SanctuaryRules.LAIRS; lair++) {
			for (String part : new String[]{ "name_", "desc_" }) {
				String key = "labyrinth.hallproptilemap." + part + lair;
				if (!has( key )) missing.add( key );
			}
		}
		for (String what : new String[]{ "statue", "brazier", "altar", "stair" }) {
			for (String part : new String[]{ "name_", "desc_" }) {
				String key = "labyrinth.hallproptilemap." + part + what;
				if (!has( key )) missing.add( key );
			}
		}
		for (String key : new String[]{ "labyrinth.hallcandletilemap.name", "labyrinth.hallcandletilemap.desc" }) {
			if (!has( key )) missing.add( key );
		}
		assertAll( missing );
		//plain short English: no em dashes in anything the hall shows
		for (String key : TEXT.stringPropertyNames()) {
			if (key.startsWith( "labyrinth.hall" ) || key.startsWith( "labyrinth.sanctuaryhublevel.rock_" )
					|| key.startsWith( "labyrinth.sanctuaryhublevel.way_home_" )) {
				assertTrue( !TEXT.getProperty( key ).contains( "\u2014" ), "em dash in " + key );
			}
		}
	}

	private static final String[] GROVE_TILES = { "split", "litter", "fern", "trampled", "trunk" };

	@Test
	void groveTextsExist() {
		List<String> missing = new ArrayList<>();
		for (String tile : GROVE_TILES) {
			for (String part : new String[]{ "_name", "_desc" }) {
				String key = "labyrinth.lairlevel." + tile + part;
				if (!has( key )) missing.add( key );
			}
		}
		assertAll( missing );
	}

	private static final String[] GIANT_KEYS = { "labyrinth.giantstumptilemap.whole_name",
			"labyrinth.giantstumptilemap.whole_desc", "labyrinth.giantstumptilemap.cracked_name",
			"labyrinth.giantstumptilemap.cracked_desc" };

	@Test
	void giantStumpTextsExist() {
		List<String> missing = new ArrayList<>();
		for (String key : GIANT_KEYS) if (!has( key )) missing.add( key );
		assertAll( missing );
	}

	//Lair 0 is a hollow stump grove now: none of its texts may still speak of the old quarry.
	@Test
	void lairZeroTextsSayNoQuarryPillarStone() {
		String[] keys = { "labyrinth.sanctuaryhublevel.gate_body_0", "labyrinth.hallproptilemap.desc_0",
				"labyrinth.sacredbeast.hornfather_desc", "labyrinth.hornfatherbehaviour.pillar",
				"labyrinth.hornfatherbehaviour.rage", "labyrinth.hornfatherbehaviour.rage_hint",
				"labyrinth.hornfatherbehaviour.crack", "labyrinth.hornfatherbehaviour.shatter",
				"labyrinth.lairlevel.pillars", "labyrinth.lairlevel.pillar_name", "labyrinth.lairlevel.pillar_desc",
				"labyrinth.lairlevel.cracked_name", "labyrinth.lairlevel.cracked_desc", "labyrinth.dyingbarbarian.desc",
				"labyrinth.dyingbarbarian.desc_body" };
		List<String> bad = new ArrayList<>();
		List<String> all = new ArrayList<>( java.util.Arrays.asList( keys ) );
		all.addAll( java.util.Arrays.asList( GIANT_KEYS ) );
		for (String tile : GROVE_TILES) {
			all.add( "labyrinth.lairlevel." + tile + "_name" );
			all.add( "labyrinth.lairlevel." + tile + "_desc" );
		}
		for (String key : all) {
			String text = TEXT.getProperty( key, "" ).toLowerCase( Locale.ENGLISH );
			if (text.isEmpty() || text.contains( "quarry" ) || text.contains( "pillar" ) || text.contains( "stone" )
					|| text.contains( "—" )) {
				bad.add( key );
			}
		}
		assertTrue( bad.isEmpty(), "texts still about the quarry, or with an em dash: " + bad );
	}

	//The Drowned Mother's lair: the pool's lines, the puddles, the brood and the hiding buff. No em dashes in player text.
	@Test
	void drownedShrineTextsExist() {
		String[] keys = { "labyrinth.broodlamprey.name", "labyrinth.broodlamprey.desc",
				"labyrinth.submerged.name", "labyrinth.submerged.desc", "labyrinth.debugmenu.jump_lair1",
				"labyrinth.debugmenu.pool_cleanse", "labyrinth.debugmenu.mother_wake",
				"labyrinth.cursedpuddle.name", "labyrinth.cursedpuddle.desc",
				"labyrinth.lairlevel.puddle_name", "labyrinth.lairlevel.puddle_desc",
				"labyrinth.lairlevel.black_water_name", "labyrinth.lairlevel.black_water_desc",
				"labyrinth.drownedshrine.grip", "labyrinth.drownedshrine.purity_strike",
				"labyrinth.drownedshrine.niche_opens" };
		List<String> bad = new ArrayList<>();
		for (String key : keys) {
			if (!has( key ) || TEXT.getProperty( key, "" ).contains( "—" )) bad.add( key );
		}
		assertTrue( bad.isEmpty(), "missing, or with an em dash: " + bad );
	}

	//Phase A: the causeway of memory.
	@Test
	void causewayTextsExist() {
		String[] keys = { "labyrinth.lairlevel.causeway_glow", "labyrinth.sanctuary.shore_door", "labyrinth.churchpriest.line_1", "labyrinth.churchpriest.line_2",
				"labyrinth.churchpriest.line_3", "labyrinth.churchpriest.line_5",
				"labyrinth.lairlevel.island_glow", "labyrinth.drownedshrine.curse_flash", "labyrinth.drownedshrine.curse_first", "labyrinth.lamprey.lets_go", "labyrinth.lamprey.eats" };
		List<String> bad = new ArrayList<>();
		for (String key : keys) {
			if (!has( key ) || TEXT.getProperty( key, "" ).contains( "—" )) bad.add( key );
		}
		assertTrue( bad.isEmpty(), "missing, or with an em dash: " + bad );
		assertTrue( TEXT.getProperty( "labyrinth.churchpriest.line_2" ).contains( "path" ), "the priest tells of the path" );
		String pond = TEXT.getProperty( "labyrinth.churchpriest.line_3" );
		assertTrue( pond.contains( "round pond" ) && pond.contains( "Three blows" ), "the priest tells of the pond and the three blows" );
		assertTrue( TEXT.getProperty( "labyrinth.churchpriest.line_5" ).contains( "taught you the words" ), "the priest says the scroll is known" );
	}

	//The Mother's fight itself: her lines, the hints, the remains and the Remove Curse prompt.
	@Test
	void motherFightTextsExist() {
		String[] keys = { "labyrinth.lairlevel.nave_hint", "labyrinth.lairlevel.pool_hint", "labyrinth.lairlevel.purity_hint",
				"labyrinth.motherbehaviour.latch", "labyrinth.motherbehaviour.hidden",
				"labyrinth.motherbehaviour.surfaced", "labyrinth.motherbehaviour.phase2",
				"labyrinth.cursedremains.name", "labyrinth.cursedremains.desc",
				"labyrinth.cursedremains.confirm_title", "labyrinth.cursedremains.confirm_body",
				"labyrinth.cursedremains.confirm_yes", "labyrinth.cursedremains.confirm_no",
				"labyrinth.cursedremains.freed", "labyrinth.cursedremains.remains_cursed",
				"labyrinth.sacredbeast.drowned_mother_desc" };
		List<String> bad = new ArrayList<>();
		for (String key : keys) {
			if (!has( key ) || TEXT.getProperty( key, "" ).contains( "—" )) bad.add( key );
		}
		assertTrue( bad.isEmpty(), "missing, or with an em dash: " + bad );
	}

	//Phase one v5, the caged mother: the seals, the cage and the corrupted beam.
	@Test
	void cagedMotherTextsExist() {
		String[] keys = { "labyrinth.motherseal.name", "labyrinth.motherseal.desc", "labyrinth.motherseal.desc_inactive",
				"labyrinth.cagebeams.seal_breaks", "labyrinth.cagebeams.cage_gone", "labyrinth.cagebeams.caged",
				"labyrinth.cagebeams.charge", "labyrinth.cagebeams.beam_hit", "labyrinth.cagebeams.held_tell",
				"labyrinth.cagebeams.block_tell", "labyrinth.cagebeams.area_tell",
				"labyrinth.cagebeams$corruptbeam.name", "labyrinth.cagebeams$corruptbeam.rankings_desc",
				"labyrinth.cagebeams$corruptbeam.ondeath", "labyrinth.debugmenu.mother_seal" };
		List<String> bad = new ArrayList<>();
		for (String key : keys) {
			if (!has( key ) || TEXT.getProperty( key, "" ).contains( "—" )) bad.add( key );
		}
		assertTrue( bad.isEmpty(), "missing, or with an em dash: " + bad );
	}

	//The old swim and spit lines are gone with the mechanics they described.
	@Test
	void theRemovedPhaseOneTextsAreGone() {
		for (String key : new String[]{ "labyrinth.motherbehaviour.curse_spit", "labyrinth.drownedshrine$cursespit.ondeath",
				"labyrinth.motherbehaviour.asleep", "labyrinth.motherbehaviour.sinks" }) {
			assertTrue( !has( key ), "dead text still present: " + key );
		}
	}

	//The Mother's description no longer mentions fonts or mist (removed in v3). The Purity hint says nothing of "gas": the bottle's uses are told by the priest.
	@Test
	void motherDescribesTheLightNotTheFonts() {
		String desc = TEXT.getProperty( "labyrinth.sacredbeast.drowned_mother_desc", "" ).toLowerCase( Locale.ENGLISH );
		assertTrue( desc.contains( "holy light" ) && !desc.contains( "font" ), desc );
		String purity = TEXT.getProperty( "labyrinth.lairlevel.purity_hint", "" ).toLowerCase( Locale.ENGLISH );
		assertTrue( purity.contains( "takes hold" ) && !purity.contains( "gas" ), purity );
	}

	//The priest at the Drowned Mother's door. No em dashes in player text.
	@Test
	void churchPriestTextsExist() {
		String[] keys = { "labyrinth.churchpriest.name", "labyrinth.churchpriest.desc",
				"labyrinth.churchpriest.line_1", "labyrinth.churchpriest.line_2", "labyrinth.churchpriest.line_3",
				"labyrinth.churchpriest.line_4", "labyrinth.churchpriest.line_5", "labyrinth.churchpriest.line_gift" };
		List<String> bad = new ArrayList<>();
		for (String key : keys) {
			if (!has( key ) || TEXT.getProperty( key, "" ).contains( "—" )) bad.add( key );
		}
		assertTrue( bad.isEmpty(), "missing, or with an em dash: " + bad );
	}

	//The lair priest's talk follows the fight, one short page per talk, and the curse's log lines.
	@Test
	void priestStageTextsExist() {
		String[] keys = { "labyrinth.churchpriest.line_slain", "labyrinth.churchpriest.line_freed",
				"labyrinth.churchpriest.line_freed_unarmed", "labyrinth.churchpriest.line_freed_spared",
				"labyrinth.prieststory.shatter", "labyrinth.prieststory.spared" };
		List<String> bad = new ArrayList<>();
		for (String key : keys) {
			if (!has( key ) || TEXT.getProperty( key, "" ).contains( "—" )) bad.add( key );
		}
		assertTrue( bad.isEmpty(), "missing, or with an em dash: " + bad );
		assertFalse( has( "labyrinth.prieststory.priest_calls" ), "the call-back is the talk bubble only" );
		assertFalse( has( "labyrinth.churchpriest.line" ), "the one long talk is replaced by pages" );
	}

	//The church reveres runes, never a god: no such words in any priest text (whole words, so "crosses" a path is fine).
	@Test
	void priestTextsSpeakOfRunesNotGod() {
		java.util.regex.Pattern banned = java.util.regex.Pattern.compile( "\\b(god|cross|lord|heaven|amen|jesus)\\b" );
		List<String> bad = new ArrayList<>();
		for (String key : TEXT.stringPropertyNames()) {
			if (!key.startsWith( "labyrinth.churchpriest." ) && !key.startsWith( "labyrinth.townpriest." )
					&& !key.startsWith( "labyrinth.prieststory." )) continue;
			if (banned.matcher( TEXT.getProperty( key ).toLowerCase( Locale.ENGLISH ) ).find()) bad.add( key );
		}
		assertTrue( bad.isEmpty(), "priest texts with a banned word: " + bad );
	}

	//The town church priest: his own name, look and the gift talk. No em dashes in player text.
	@Test
	void townPriestTextsExist() {
		String[] keys = { "labyrinth.townpriest.name", "labyrinth.townpriest.desc", "labyrinth.townpriest.line",
				"labyrinth.townpriest.line_gift", "labyrinth.townpriest.line_after" };
		List<String> bad = new ArrayList<>();
		for (String key : keys) {
			if (!has( key ) || TEXT.getProperty( key, "" ).contains( "—" )) bad.add( key );
		}
		assertTrue( bad.isEmpty(), "missing, or with an em dash: " + bad );
	}

	//Texts added by the power-system slices (power-plan-v2). No em dashes in player text.
	@Test
	void powerPlanTextsExist() {
		String[] keys = {
				"labyrinth.essenceitem.desc_tool", "labyrinth.wndessences.total_core", "labyrinth.wndreplaceessence.body_tool",
				"labyrinth.momentumverb.charge_hit", "labyrinth.momentum.desc", "labyrinth.essencepassive.run_up",
				"labyrinth.essencepassive.coil", "labyrinth.primercards.momentum.body",
				"labyrinth.winded.desc", "labyrinth.essenceitem.fit_locked", "labyrinth.essenceitem.fit_replace",
				"labyrinth.essenceitem.fit_duplicate", "labyrinth.essenceitem.core_locked_level",
				"labyrinth.classlesstalents.waiting", "labyrinth.wndcoreessence.body_tool" };
		assertTrue( !has( "labyrinth.essenceitem.core_locked" ), "core_locked is unused and removed" );
		List<String> bad = new ArrayList<>();
		for (String key : keys) {
			if (!has( key ) || TEXT.getProperty( key, "" ).contains( "—" )) bad.add( key );
		}
		assertTrue( bad.isEmpty(), "missing, or with an em dash: " + bad );
		assertTrue( TEXT.getProperty( "labyrinth.winded.desc" ).contains( "%s" ), "winded.desc shows the turns" );
		assertTrue( TEXT.getProperty( "labyrinth.momentum.desc" ).contains( "%1$s" ), "momentum.desc shows exact quarters" );
	}

	//body_tool once ran over several lines with no escapes, so only its first sentence showed.
	@Test
	void utilityCoreWindowTextIsOneValueWithAllFourArguments() {
		String text = TEXT.getProperty( "labyrinth.wndcoreessence.body_tool", "" );
		assertTrue( text.contains( "Passive: %3$s" ) && text.contains( "%4$s" ) && text.contains( "%1$s" ) && text.contains( "%2$s" ), text );
		assertTrue( !text.contains( "%5$s" ) && !text.contains( "rider" ), "no rider sentence" );
		assertTrue( !has( "labyrinth.wndessences.rider" ), "the rider key is gone" );
	}

	//The class is inherited at the beast now, so no line may say it waits for the Goo.
	@Test
	void classLinesDoNotWaitForTheGoo() {
		for (String key : new String[]{ "labyrinth.shrinekeeper.class_generic", "labyrinth.shrinekeeper.class_warrior",
				"labyrinth.classgrant.became" }) {
			assertTrue( has( key ) && !TEXT.getProperty( key, "" ).contains( "Goo" ), key );
		}
	}

	//Texts added by the Warrior subclass slices (power-plan-v3). No em dashes in player text.
	@Test
	void warriorSubclassKeysExist() {
		List<String> bad = new ArrayList<>();
		for (GuildPrimer.Card card : GuildPrimer.Card.values()) {
			for (String part : new String[]{ ".title", ".body" }) {
				String key = "labyrinth.primercards." + card.name().toLowerCase( Locale.ENGLISH ) + part;
				if (!has( key ) || TEXT.getProperty( key, "" ).contains( "—" )) bad.add( key );
			}
		}
		for (String subclass : new String[]{ "ram_timing", "barbarian_hide" }) {
			for (String suffix : new String[]{ "", "_short_desc", "_desc" }) {
				String key = "actors.hero.herosubclass." + subclass + suffix;
				if (!has( key ) || TEXT.getProperty( key, "" ).contains( "—" )) bad.add( key );
			}
		}
		for (String key : new String[]{ "labyrinth.warriorverb.perfect_status",
				"labyrinth.warriorverb.perfect_fired", "labyrinth.warriorverb.hide_status",
				"labyrinth.warriorverb.hide_fired", "labyrinth.warriorverb.hide_cut", "labyrinth.warriorverb.hide_capped", "labyrinth.warriorverb.barbarian_status", "labyrinth.hidehardened.name",
				"labyrinth.hidehardened.desc", "labyrinth.giantsstep.name", "labyrinth.giantsstep.desc" }) {
			if (!has( key ) || TEXT.getProperty( key, "" ).contains( "—" )) bad.add( key );
		}
		assertTrue( bad.isEmpty(), "missing, or with an em dash: " + bad );
	}

	//Revision 7 of the deer, the fawn mirrors: the teaching lines (each with a short status), the fawn, the mirror and the debug entries.
	@Test
	void sacredDeerRevisionSevenKeysExist() {
		List<String> bad = new ArrayList<>();
		for (String key : new String[]{ "wake", "self_hit", "mirror_born", "fawn_call" }) {
			for (String suffix : new String[]{ "", "_status" }) {
				String full = "labyrinth.deerbehaviour." + key + suffix;
				if (!has( full ) || TEXT.getProperty( full, "" ).contains( "—" )) bad.add( full );
			}
		}
		for (String key : new String[]{ "labyrinth.deerbehaviour.fawn_fell", "labyrinth.deerbehaviour.no_mirror", "labyrinth.deerbehaviour.fawns_wake",
				"labyrinth.deerbehaviour.fawn_blocked", "labyrinth.crystalfawn.name", "labyrinth.crystalfawn.desc", "labyrinth.mirror.name",
				"labyrinth.mirror.desc", "labyrinth.lairlevel.hall_hint",
				"labyrinth.debugmenu.deer_spawn_fawn", "labyrinth.debugmenu.deer_mirror_here",
				"labyrinth.debugmenu.deer_call_now", "labyrinth.debugdeer.fawn_spawned",
				"labyrinth.debugdeer.mirror_made", "labyrinth.debugdeer.mirror_none", "labyrinth.debugdeer.call_now" }) {
			if (!has( key ) || TEXT.getProperty( key, "" ).contains( "—" )) bad.add( key );
		}
		assertTrue( bad.isEmpty(), "missing, or with an em dash: " + bad );
		assertTrue( TEXT.getProperty( "labyrinth.lairlevel.hall_hint", "" ).contains( "crystals" ) );
		assertTrue( TEXT.getProperty( "labyrinth.deerbehaviour.wake", "" ).contains( "glowing slice" ) );
		assertTrue( TEXT.getProperty( "labyrinth.deerbehaviour.fawns_wake", "" ).contains( "wake" ) );
		assertTrue( TEXT.getProperty( "labyrinth.deerbehaviour.fawn_call", "" ).contains( "Stand on the glow" ) );
		assertTrue( TEXT.getProperty( "labyrinth.deerbehaviour.self_hit", "" ).contains( "mirror shatters" ) );
		assertTrue( TEXT.getProperty( "labyrinth.deerbehaviour.mirror_born", "" ).contains( "facing the stag" ) );
		assertTrue( TEXT.getProperty( "labyrinth.mirror.desc", "" ).contains( "hides you" ) );
		assertTrue( TEXT.getProperty( "labyrinth.crystalfawn.desc", "" ).contains( "mirror" ) );
	}

	@Test
	void sacredDeerRevisionSixKeysAreGone() {
		List<String> left = new ArrayList<>();
		for (String key : new String[]{ "labyrinth.mirror.cracked", "labyrinth.mirror.stuck", "labyrinth.mirror.desc_cracked", "labyrinth.mirror.facing",
				"labyrinth.mirror.desc_facing", "labyrinth.deerbehaviour.first_strike", "labyrinth.deerbehaviour.first_strike_status",
				"labyrinth.deerbehaviour.first_square", "labyrinth.deerbehaviour.first_square_status", "labyrinth.deerbehaviour.stall",
				"labyrinth.deerbehaviour.stall_status", "labyrinth.debugmenu.deer_square_all", "labyrinth.debugdeer.squared" }) {
			if (has( key )) left.add( key );
		}
		assertTrue( left.isEmpty(), "removed keys still present: " + left );
	}

	//Lighthouse phase 1 (S10): the hall's hints and the sacred grass.
	@Test
	void sacredDeerLighthouseHallKeysExist() {
		List<String> bad = new ArrayList<>();
		for (String key : new String[]{ "labyrinth.lairlevel.hall_hint", "labyrinth.lairlevel.flame_hint",
				"labyrinth.lairlevel.sacred_grass_name", "labyrinth.lairlevel.sacred_grass_desc" }) {
			if (!has( key ) || TEXT.getProperty( key, "" ).contains( "—" )) bad.add( key );
		}
		assertTrue( bad.isEmpty(), "missing, or with an em dash: " + bad );
	}

	//Phase two of the deer, the antler grove: the one-time lines, the altar's words and the debug entries.
	@Test
	void sacredDeerPhaseTwoKeysExist() {
		List<String> bad = new ArrayList<>();
		for (String key : new String[]{ "labyrinth.deerbehaviour.rooted", "labyrinth.deerbehaviour.rooted_status",
				"labyrinth.deerbehaviour.grove_heal", "labyrinth.deerbehaviour.altar_lit", "labyrinth.deerbehaviour.flame_known",
				"labyrinth.deerbehaviour.grove_burns", "labyrinth.deerbehaviour.grove_burns_status", "labyrinth.deerbehaviour.grove_regrows", "labyrinth.deerbehaviour.altar_relit",
				"labyrinth.lairlevel.flame_hint", "labyrinth.lairlevel.deer_altar_name", "labyrinth.lairlevel.deer_altar_desc",
				"labyrinth.lairlevel.sacred_grass_desc", "labyrinth.debugmenu.deer_phase_two", "labyrinth.debugmenu.deer_burn_grove",
				"labyrinth.debugmenu.deer_refill_altar", "labyrinth.debugdeer.phase_two", "labyrinth.debugdeer.burned",
				"labyrinth.debugdeer.refilled" }) {
			if (!has( key ) || TEXT.getProperty( key, "" ).contains( "—" )) bad.add( key );
		}
		assertTrue( bad.isEmpty(), "missing, or with an em dash: " + bad );
		assertTrue( TEXT.getProperty( "labyrinth.deerbehaviour.rooted", "" ).contains( "takes root" ) );
		assertTrue( TEXT.getProperty( "labyrinth.lairlevel.flame_hint", "" ).contains( "altar" ), "the flame comes from his altar now" );
		assertTrue( TEXT.getProperty( "labyrinth.deerbehaviour.flame_known", "" ).contains( "Liquid Flame" ) );
		assertTrue( TEXT.getProperty( "labyrinth.deerbehaviour.grove_burns", "" ).contains( "open to your blade" ) );
		assertEquals( "the stag's altar", TEXT.getProperty( "labyrinth.lairlevel.deer_altar_name" ) );
	}

	//Build B of the Sacred Deer fight: his beam and arc lines, and the two damage sources.
	@Test
	void sacredDeerBuildBKeysExist() {
		List<String> bad = new ArrayList<>();
		for (String key : new String[]{ "labyrinth.deerbehaviour.gaze_hit",
				"labyrinth.deerbehaviour.crystal_lit", "labyrinth.deerbehaviour.arc_tell",
				"labyrinth.deerbehaviour.arc_hit", "labyrinth.deerhits$deergaze.name", "labyrinth.deerhits$deergaze.rankings_desc",
				"labyrinth.deerhits$deergaze.ondeath", "labyrinth.deerhits$deerarc.name", "labyrinth.deerhits$deerarc.rankings_desc",
				"labyrinth.deerhits$deerarc.ondeath", "labyrinth.debugmenu.deer_gaze_freeze", "labyrinth.debugmenu.deer_skip_octant",
				"labyrinth.debugmenu.deer_charge_all", "labyrinth.debugmenu.give_flame", "labyrinth.debugdeer.freeze_on",
				"labyrinth.debugdeer.freeze_off", "labyrinth.debugdeer.skipped", "labyrinth.debugdeer.charged",
				"labyrinth.debugdeer.flame_given" }) {
			if (!has( key ) || TEXT.getProperty( key, "" ).contains( "—" )) bad.add( key );
		}
		assertTrue( bad.isEmpty(), "missing, or with an em dash: " + bad );
	}

	//Build A of the Sacred Deer fight: the relay crystals, the door that opens on approach, the debug jump and retry.
	@Test
	void sacredDeerBuildAKeysExist() {
		List<String> bad = new ArrayList<>();
		for (String key : new String[]{ "labyrinth.relaycrystal.name", "labyrinth.relaycrystal.desc",
				"labyrinth.sanctuary.approach_door", "labyrinth.debugmenu.jump_lair4", "labyrinth.debugmenu.deer_retry" }) {
			if (!has( key ) || TEXT.getProperty( key, "" ).contains( "—" )) bad.add( key );
		}
		assertTrue( bad.isEmpty(), "missing, or with an em dash: " + bad );
		assertTrue( !TEXT.getProperty( "labyrinth.sacredbeast.sacred_deer_desc", "" ).contains( "white stag" ),
				"the deer is a golden fawn, not a white stag" );
	}
}
