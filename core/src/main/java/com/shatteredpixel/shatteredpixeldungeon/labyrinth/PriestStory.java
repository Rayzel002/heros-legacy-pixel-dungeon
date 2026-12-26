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

import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.effects.particles.ShadowParticle;
import com.shatteredpixel.shatteredpixeldungeon.items.KindOfWeapon;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.MagesStaff;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.MeleeWeapon;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;
import com.watabou.noosa.audio.Sample;

//What the Drowned Mother's death does to the priest's story. The talk follows the fight by itself (ChurchPriest reads the
//pool and the saint's flag); these hooks only raise the talk bubble when the stage changes, and the curse
//takes a +0 blade the first time the saint is freed (BladeBreakRules). No onDetach call: it is protected, and no plain melee weapon overrides it.
final class PriestStory {

	private PriestStory() {}

	//DrownedShrine.onMotherDeath: the priest has new words (the scroll).
	static void onMotherDeath() {
		TownNpc.refreshAlerts();
	}

	//DrownedShrine.purify: the saint is free. Runs on the render thread like CursedRemains.free that calls it, so it stays short.
	static void onSaintFreed() {
		Hero hero = Dungeon.hero;
		StartState start = Labyrinth.start;
		if (hero != null) {
			KindOfWeapon weapon = hero.belongings.weapon;
			if (weapon != null) {
				boolean melee = weapon instanceof MeleeWeapon;
				boolean staff = weapon instanceof MagesStaff;
				int outcome = BladeBreakRules.outcome( start.saintFreedOnce, melee, staff, weapon.level() );
				if (outcome == BladeBreakRules.BROKE) {
					shatter( hero, weapon );
				} else if (outcome == BladeBreakRules.SPARED) {
					GLog.i( Messages.get( PriestStory.class, "spared", weapon.name() ) );
				}
				if (!start.saintFreedOnce) start.bladeOutcome = outcome;
			}
		}
		start.saintFreedOnce = true;
		TownNpc.refreshAlerts();
	}

	//The weapon is stripped as the Disarming Trap does (doUnequip refuses cursed items and spends a turn), then it is gone.
	private static void shatter( Hero hero, KindOfWeapon weapon ) {
		hero.belongings.weapon = null;
		Dungeon.quickslot.clearItem( weapon );
		weapon.updateQuickslot();
		if (hero.sprite != null) hero.sprite.emitter().burst( ShadowParticle.CURSE, 6 );
		Sample.INSTANCE.play( Assets.Sounds.CURSED );
		Sample.INSTANCE.play( Assets.Sounds.SHATTER );
		GLog.n( Messages.get( PriestStory.class, "shatter", weapon.name() ) );
	}
}
