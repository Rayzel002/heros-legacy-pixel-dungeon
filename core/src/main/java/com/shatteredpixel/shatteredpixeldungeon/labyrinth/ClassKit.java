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
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClass;
import com.shatteredpixel.shatteredpixeldungeon.items.BrokenSeal;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.Armor;
import com.shatteredpixel.shatteredpixeldungeon.journal.Catalog;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;

//The Warrior's class, inherited when a Hornfather core is set, and its kit, given once with it (ClassPathRules): the
//seal on the armour (or loose without armour), and Healing and Rage known. The sword stays as it is,
//and the throwing stones fall from the dying beast instead (Sanctuary.dropStones).
class ClassKit {

	static void grant( Hero hero ) {
		if (hero == null) return;
		//the class comes first, then the kit; a save that already has the kit but no class inherits here too
		String route = ClassPathRules.inheritsClass( Labyrinth.start.classChosen, Labyrinth.start.sanctuaryDone,
				Labyrinth.start.coreBeast );
		if (route != null) ClassGrant.become( hero, HeroClass.valueOf( route ) );
		if (!ClassPathRules.grantsKit( Labyrinth.start.kitGranted, Labyrinth.start.sanctuaryDone,
				Labyrinth.start.coreBeast )) {
			return;
		}
		Labyrinth.start.kitGranted = true;

		boolean affixed = giveSeal( hero );
		for (String key : ClassPathRules.knownKeys()) StartItems.make( key ).identify();

		GLog.p( Messages.get( ClassKit.class, affixed ? "granted" : "granted_loose" ) );
	}

	//A save from before the kit existed has the core already: it gets the kit on its next arrival.
	static void lateGrant() {
		grant( Dungeon.hero );
	}

	//True when the seal went onto the armour.
	private static boolean giveSeal( Hero hero ) {
		Armor armor = hero.belongings.armor;
		BrokenSeal seal = new BrokenSeal();
		boolean affix = ClassPathRules.sealPlacement( armor != null, armor != null && armor.checkSeal() != null )
				== ClassPathRules.Seal.AFFIX;
		if (affix) {
			armor.affixSeal( seal );
			Catalog.setSeen( BrokenSeal.class );
		} else if (!seal.collect()) {
			Dungeon.level.drop( seal, hero.pos ).sprite.drop();
		}
		return affix;
	}
}
