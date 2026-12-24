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

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;

//The glue for sacred items (SacredRules): they crumble when the hero leaves their lair or the Sanctuary resets.
//They are plain Shattered items, so the item classes are the mark; floor copies stay in the lair until it is rebuilt.
class SacredItems {

	//Runs on every arrival (also when a game is loaded): leaving the lair purges, entering a lair with gifts holds them.
	static void onArrive() {
		int here = SanctuaryRules.lairOf( Dungeon.depth, Dungeon.branch );
		if (SacredRules.purges( Labyrinth.start.sacredLair, here )) removeAll( Dungeon.hero, true );
		Labyrinth.start.sacredLair = SacredRules.heldAfter( here );
	}

	//The Sanctuary resets: whatever sacred item is held is gone, silently, and the hero holds nothing sacred.
	static void purge( Hero hero ) {
		removeAll( hero, false );
		Labyrinth.start.sacredLair = -1;
	}

	private static void removeAll( Hero hero, boolean tell ) {
		int lair = Labyrinth.start.sacredLair;
		if (hero == null || lair < 0) return;
		boolean removed = false;
		for (String key : SacredRules.itemKeys( lair )) {
			Class<? extends Item> cls = StartItems.make( key ).getClass();
			for (Item item : hero.belongings.getAllItems( cls )) {
				item.detachAll( hero.belongings.backpack );
				removed = true;
			}
		}
		if (removed && tell) GLog.w( Messages.get( SacredItems.class, "vanish" ) );
	}
}
