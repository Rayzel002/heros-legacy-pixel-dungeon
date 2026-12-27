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

import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;

import java.util.HashSet;
import java.util.Set;

//UI inspector: the settings and the selection, kept in statics so they survive a scene switch (the overlay itself does
//not). Plain on/off buttons are handled here; buttons that act on the records (Up, Exp, Copy, Ms) stay in UiInspector.
final class UiToggles {

	private UiToggles() {}

	//what the docked panel shows
	enum Tab {
		INFO, TREE, PROBLEMS, FREE, LEGEND, OFF;

		//the Free tab is only in the cycle while free space is on
		Tab next( boolean freeOn ) {
			Tab t = values()[( ordinal() + 1 ) % values().length];
			return t == FREE && !freeOn ? t.next( freeOn ) : t;
		}
	}

	enum ViewMode {
		CONCEPTS, PARTS, LAYERS;

		ViewMode next() {
			return values()[( ordinal() + 1 ) % values().length];
		}
	}

	static UiInspectRules.Edge edge = UiInspectRules.Edge.BOTTOM;
	static boolean collapsed = true;
	static boolean more;
	static ViewMode viewMode = ViewMode.CONCEPTS;
	static int layer = -1;
	static UiInspectRules.Mode mode = UiInspectRules.Mode.UI;
	static Tab tab = Tab.INFO;
	static boolean pick = true;
	static boolean showHidden;
	static boolean particles;
	static boolean freeze;
	//Hit: taps test PointerAreas (who eats the tap). Measure: two selections and the numbers between them.
	static boolean hit;
	static boolean measure;
	static boolean flash;
	//Free space: on or off, which preset size (UiFreeSpace.PRESETS), and whether to use every remembered layout
	static boolean free;
	static int preset;
	static boolean allRem;
	//how many problems the last refresh found, for the strip badge
	static int problemCount;
	//the Tree tab: the search text, the page, and which nodes are open (node signatures)
	static String query = "";
	//the search the tree last jumped to the first match of (so a recreated inspector does not jump again)
	static String jumpedQuery = "";
	static final Set<String> treeFolded = new HashSet<>();
	static int treePage;
	//which page of the options row is showing, and how many pages there are on this screen
	static int optionsPage;
	static int optionPages = 1;
	static final Set<String> treeOpen = new HashSet<>();
	static String selSig = "";
	static String anchorSig = "";
	static final Set<String> expandedSigs = new HashSet<>();

	//Handles the buttons that only flip a setting. Returns false for the others.
	static boolean toggle( String id ) {
		switch (id) {
			case UiInspectRules.TAB:      collapsed = false; return true;
			case UiInspectRules.COLLAPSE: collapsed = true; return true;
			case UiInspectRules.VIEW:     viewMode = viewMode.next(); return true;
			case UiInspectRules.INFO:     tab = tab.next( free ); return true;
			case UiInspectRules.PROBLEMS: tab = Tab.PROBLEMS; collapsed = false; return true;
			case UiInspectRules.FREE:
				free = !free;
				tab = free ? Tab.FREE : tab == Tab.FREE ? Tab.INFO : tab;
				return true;
			case UiInspectRules.PRESET:   preset = ( preset + 1 ) % UiFreeSpace.PRESETS.length; return true;
			case UiInspectRules.ALLREM:   allRem = !allRem; return true;
			case UiInspectRules.MODE:     mode = mode.next(); return true;
			case UiInspectRules.PICK:     pick = !pick; return true;
			case UiInspectRules.MOVE:     edge = edge.other(); return true;
			case UiInspectRules.MORE:     more = !more; return true;
			case UiInspectRules.PAGER:    optionsPage = ( optionsPage + 1 ) % Math.max( 1, optionPages ); return true;
			case UiInspectRules.HID:      showHidden = !showHidden; return true;
			case UiInspectRules.PX:       particles = !particles; return true;
			case UiInspectRules.FRZ:      freeze = !freeze; return true;
			case UiInspectRules.HIT:      hit = !hit; return true;
			case UiInspectRules.FLASH:    flash = !flash; return true;
			default:                      return false;
		}
	}

	static boolean lit( String id ) {
		switch (id) {
			case UiInspectRules.PICK:    return pick;
			case UiInspectRules.INFO:    return tab != Tab.OFF;
			case UiInspectRules.HID:     return showHidden;
			case UiInspectRules.PX:      return particles;
			case UiInspectRules.FRZ:     return freeze;
			case UiInspectRules.HIT:     return hit;
			case UiInspectRules.MEASURE: return measure;
			case UiInspectRules.FLASH:   return flash;
			case UiInspectRules.FREE:    return free;
			case UiInspectRules.ALLREM:  return allRem;
			case UiInspectRules.MORE:    return more;
			case UiInspectRules.PROBLEMS: return tab == Tab.PROBLEMS;
			default:                     return false;
		}
	}

	//The words on the strip buttons; `label` is the text of the wide name cell.
	static String text( String id, String label ) {
		boolean layers = viewMode == ViewMode.LAYERS;
		switch (id) {
			case UiInspectRules.TAB:      return msg( "tab" );
			case UiInspectRules.UP:       return layers ? "<" : msg( "up" );
			case UiInspectRules.EXP:      return layers ? ">" : msg( "exp" );
			case UiInspectRules.LABEL:    return label;
			case UiInspectRules.INFO:     return msg( tab == Tab.INFO ? "tab_info" : tab == Tab.TREE ? "tab_tree" : tab == Tab.PROBLEMS ? "tab_problems"
					: tab == Tab.FREE ? "tab_free" : tab == Tab.LEGEND ? "tab_legend" : "tab_off" );
			case UiInspectRules.COPY:     return msg( "copy" );
			case UiInspectRules.VIEW:     return msg( viewMode == ViewMode.CONCEPTS ? "view_con"
					: viewMode == ViewMode.PARTS ? "view_prt" : "view_lay" );
			case UiInspectRules.MODE:     return msg( mode == UiInspectRules.Mode.UI ? "mode_ui"
					: mode == UiInspectRules.Mode.WORLD ? "mode_world" : "mode_both" );
			case UiInspectRules.PICK:     return msg( "pick" );
			case UiInspectRules.MOVE:     return msg( "move" );
			case UiInspectRules.COLLAPSE: return "_";
			case UiInspectRules.CLOSE:    return "X";
			case UiInspectRules.MORE:     return more ? "-" : "+";
			case UiInspectRules.PAGER:    return ( optionsPage + 1 ) + "/" + optionPages;
			case UiInspectRules.DUMP:     return msg( "dump" );
			case UiInspectRules.CAPTURE:  return msg( "capture" );
			case UiInspectRules.HID:      return msg( "hid" );
			case UiInspectRules.PX:       return msg( "px" );
			case UiInspectRules.FRZ:      return msg( "frz" );
			case UiInspectRules.HIT:      return msg( "hit" );
			case UiInspectRules.MEASURE:  return msg( "measure" );
			case UiInspectRules.FLASH:    return msg( "flash" );
			case UiInspectRules.PROBLEMS: return "!" + problemCount;
			case UiInspectRules.FREE:     return msg( "free" );
			case UiInspectRules.PRESET:   return UiFreeSpace.PRESETS[preset][0] + "x" + UiFreeSpace.PRESETS[preset][1];
			case UiInspectRules.REM:      return msg( "rem" );
			case UiInspectRules.FORGET:   return msg( "forget" );
			case UiInspectRules.ALLREM:   return msg( "allrem" );
			default:                      return id;
		}
	}

	//Every setting in one string, so a change can be noticed.
	static String key() {
		return edge + "|" + collapsed + "|" + more + "|" + viewMode + "|" + layer + "|" + mode + "|" + tab + "|" + pick + "|"
				+ showHidden + "|" + particles + "|" + freeze + "|" + hit + "|" + measure + "|" + flash + "|" + query + "|" + treePage + "|" + free + "|" + preset + "|" + allRem + "|" + problemCount;
	}

	private static String msg( String key ) {
		return Messages.get( UiInspector.class, key );
	}
}
