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
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Paralysis;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.glyphs.AntiMagic;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.sprites.CharSprite;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;

//Glue for the Warrior's abilities (power-plan-v3): Beast's Hide on every active's first landed hit and on magic
//damage taken. The numbers are in WarriorBalance, the arithmetic in WarriorRules.
final class WarriorVerb {

	//The enemy a perfect hit will stagger once the active has ended (paralysing it before the damage lands would
	//let that very damage shake it off).
	private static Char staggerTarget;

	private WarriorVerb() {}

	//The hero lands a hit while an active runs (a melee blow, or a detonation): the first one gets the damage of
	//the momentum the active started with. A Whirlwind step's blows are not the active's. Returns the damage to deal.
	static int onActiveHit( Hero hero, Char enemy, int damage ) {
		if (enemy == null || !ActiveContext.isOpen() || MomentumVerb.striking() || !Labyrinth.isWarrior()) return damage;
		WarriorRules.Strike strike = WarriorRules.strike( damage, ActiveContext.momentum(), ActiveContext.cost(),
				Labyrinth.warriorPath(), Labyrinth.warriorStage(), ActiveContext.takeFirstHit() );
		if (strike.bonus > 0) announce( hero, "hide_status", "hide_fired", strike.bonus );
		if (strike.perfect) {
			int gained = strike.refund > 0 ? Labyrinth.essences.pool().refund( strike.refund, EssenceHooks.poolMax() ) : 0;
			announce( hero, "perfect_status", "perfect_fired", gained );
		}
		if (strike.stagger) staggerTarget = enemy;
		return strike.damage;
	}

	//Hero.damage hook, after the trap bonus: a magic hit on a Warrior loses a tenth, and hardens a Barbarian's
	//skin. Magic is Shattered's own test, the set Anti-Magic armour resists. The resist buff is made sure of first,
	//so it already halves this very hit when Char.damage reads it.
	static int onHeroDamaged( int damage, Object source ) {
		Hero hero = Dungeon.hero;
		if (source == null || hero == null || !Labyrinth.isWarrior()) return damage;
		syncBuffs( hero );
		boolean magic = AntiMagic.RESISTS.contains( source.getClass() );
		int taken = WarriorRules.magicTaken( damage, magic );
		if (taken < damage) announce( hero, "hide_status", "hide_cut", damage - taken );
		int limit = WarriorRules.spellLimit( Labyrinth.warriorPath(), hero.HT, hero.resist( source.getClass() ), Labyrinth.warriorStage() );
		if (magic && taken > limit) {
			announce( hero, "barbarian_status", "hide_capped", taken - limit );
			taken = limit;
		}
		if (WarriorRules.givesGiantStep( Labyrinth.warriorPath(), Labyrinth.warriorStage(), magic )) {
			Buff.prolong( hero, GiantsStep.class, WarriorBalance.GIANT_STEP_TURNS );
		}
		if (WarriorRules.hardens( Labyrinth.warriorPath(), magic )) {
			HideHardened hardened = hero.buff( HideHardened.class );
			int left = hardened == null ? 0 : (int) Math.ceil( hardened.cooldown() );
			Buff.prolong( hero, HideHardened.class, WarriorRules.hardenTurns( left ) );
		}
		return taken;
	}

	//Keeps the path's permanent buff right: the Barbarian's resist is on while the hero is on that path.
	static void syncBuffs( Hero hero ) {
		if (hero == null) return;
		BarbarianHide resist = hero.buff( BarbarianHide.class );
		boolean barbarian = Labyrinth.warriorPath() == WarriorRules.WarriorPath.BARBARIAN;
		if (barbarian && resist == null) Buff.affect( hero, BarbarianHide.class );
		else if (!barbarian && resist != null) resist.detach();
	}

	//Tiles a power with this range reaches further because of Giant's Step.
	static int extraReach( Hero hero, int range ) {
		return WarriorRules.extraReach( hero != null && hero.buff( GiantsStep.class ) != null, range );
	}

	//An active has ended: Giant's Step, if the hero had it, is spent.
	static void onActiveFinished( Hero hero ) {
		if (staggerTarget != null && staggerTarget.isAlive()) {
			Buff.prolong( staggerTarget, Paralysis.class, WarriorBalance.STAGGER_TURNS );
		}
		staggerTarget = null;
		GiantsStep step = hero == null ? null : hero.buff( GiantsStep.class );
		if (step != null && !WarriorRules.stepRemains( true, true )) step.detach();
	}

	//The ability's name over the hero and a green log line. n fills the line's number.
	private static void announce( Hero hero, String statusKey, String firedKey, int n ) {
		if (hero.sprite != null && hero.sprite.visible) {
			hero.sprite.showStatus( CharSprite.POSITIVE, Messages.get( WarriorVerb.class, statusKey ) );
		}
		GLog.p( Messages.get( WarriorVerb.class, firedKey, n ) );
		PrimerCards.trigger( GuildPrimer.Card.SUBCLASS_ABILITY );
	}
}
