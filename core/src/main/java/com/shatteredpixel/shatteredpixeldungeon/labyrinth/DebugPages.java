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

//Which entries each debug menu page holds, by id. Pure lists, so a test can prove nothing was lost when pages move.
//An id is the message key suffix of its label (labyrinth.debugmenu.<id>), except floor jumps ("jump@3"), which need
//the depth. DebugMenu maps each id to its action; adding an entry is one id here and one line there.
final class DebugPages {

	enum Page { MAIN, JUMP, TELEPORT, HERO, ESSENCES, WORLD, BOSSES, SPAWN }

	private static final String FLOOR_PREFIX = "jump@";

	private static final String[] NONE = {};
	private static final String[] TELEPORT = { "tp_tap", "tp_back", "tp_start", "tp_exit", "tp_strongest", "tp_portal" };
	private static final String[] HERO = { "level1", "level5", "set_level", "heal", "upgrade", "strength", "kit",
			"tengu_mask", "magic_bolt" };
	private static final String[] ESSENCES = { "essence", "random_essence", "remove_essence", "pool", "pool_empty",
			"clear_essences" };
	private static final String[] WORLD = { "kill", "reveal", "cycle_tier", "open_prison", "corruption_up",
			"corruption_down", "sanctuary_reset", "ui_inspector" };
	private static final String[] BOSSES = { "mother_wake", "mother_seal", "pool_cleanse",
			"deer_retry", "deer_gaze_freeze", "deer_skip_octant", "deer_charge_all", "give_flame", "deer_spawn_fawn",
			"deer_mirror_here", "deer_call_now", "deer_phase_two", "deer_burn_grove", "deer_refill_altar" };
	//the monster list itself is built by DebugVerbMenu; this is the one entry that joins it
	private static final String[] SPAWN = { "magic_caster" };
	private static final String[] JUMP_TAIL = { "jump_hub", "jump_lair1", "jump_lair4" };

	private DebugPages() {}

	//Rows the main page needs when "Repeat" is showing and Spawn keeps its own link.
	static final int MAIN_ROWS_WITH_REPEAT = 8;

	//On a screen too short for 8 rows, Spawn joins the Bosses page instead of having its own main-page row.
	static boolean spawnFolded( int maxRows ) {
		return maxRows < MAIN_ROWS_WITH_REPEAT;
	}

	static Page[] mainLinks( boolean folded ) {
		if (folded) return new Page[]{ Page.JUMP, Page.TELEPORT, Page.HERO, Page.ESSENCES, Page.WORLD, Page.BOSSES };
		return new Page[]{ Page.JUMP, Page.TELEPORT, Page.HERO, Page.ESSENCES, Page.WORLD, Page.BOSSES, Page.SPAWN };
	}

	static String titleKey( Page page ) {
		return titleKey( page, false );
	}

	static String titleKey( Page page, boolean folded ) {
		switch (page) {
			case JUMP:      return "page_floors";
			case TELEPORT:  return "page_travel";
			case HERO:      return "page_hero";
			case ESSENCES:  return "page_essences";
			case WORLD:     return "page_world";
			case BOSSES:    return folded ? "page_monsters_bosses" : "page_bosses";
			case SPAWN:     return "page_monsters";
			default:        return "title";
		}
	}

	//A fresh copy of the ids on a page, in display order. The main page has links, not entries.
	static String[] ids( Page page ) {
		return ids( page, false );
	}

	//When folded, the Bosses page starts with the entry that opens the monster list.
	static String[] ids( Page page, boolean folded ) {
		if (folded && page == Page.BOSSES) {
			String[] out = new String[BOSSES.length + 1];
			out[0] = "spawn_monster";
			System.arraycopy( BOSSES, 0, out, 1, BOSSES.length );
			return out;
		}
		switch (page) {
			case JUMP:      return jumpIds();
			case TELEPORT:  return TELEPORT.clone();
			case HERO:      return HERO.clone();
			case ESSENCES:  return ESSENCES.clone();
			case WORLD:     return WORLD.clone();
			case BOSSES:    return BOSSES.clone();
			case SPAWN:     return SPAWN.clone();
			default:        return NONE;
		}
	}

	private static String[] jumpIds() {
		int[] targets = DebugJump.targets();
		String[] out = new String[targets.length + JUMP_TAIL.length];
		for (int i = 0; i < targets.length; i++) out[i] = FLOOR_PREFIX + targets[i];
		System.arraycopy( JUMP_TAIL, 0, out, targets.length, JUMP_TAIL.length );
		return out;
	}

	static boolean isFloorId( String id ) {
		return id.startsWith( FLOOR_PREFIX );
	}

	static int depthOf( String floorId ) {
		return Integer.parseInt( floorId.substring( FLOOR_PREFIX.length() ) );
	}

	//The message key suffix for the label of an entry.
	static String labelKey( String id ) {
		if (id.equals( "spawn_monster" )) return "page_monsters";
		return isFloorId( id ) ? "jump_" + DebugJump.labelKey( depthOf( id ) ) : id;
	}

	//The key the menu really shows for an id: like labelKey, but the strongest-enemy teleport reads "boss" when a boss is here.
	static String runtimeLabelKey( String id, boolean bossPresent ) {
		return id.equals( "tp_strongest" ) ? DebugJump.strongestLabelKey( bossPresent ) : labelKey( id );
	}
}
