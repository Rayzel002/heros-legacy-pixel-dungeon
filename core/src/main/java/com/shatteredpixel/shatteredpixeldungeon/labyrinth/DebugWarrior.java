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
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroSubClass;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Shaman;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.items.TengusMask;
import com.shatteredpixel.shatteredpixeldungeon.levels.Level;
import com.shatteredpixel.shatteredpixeldungeon.mechanics.Ballistica;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;
import com.watabou.utils.PathFinder;

//Debug entries for testing the Warrior's subclasses and milestones before the Prison exists. Debug builds only
//(DebugMenu checks that). The rules live in DebugWarriorRules.
final class DebugWarrior {

	private DebugWarrior() {}

	//Offers each level target; picking one raises the hero the normal way.
	static void openLevelPage() {
		int[] targets = DebugWarriorRules.levelTargets();
		String[] labels = new String[targets.length];
		Runnable[] actions = new Runnable[targets.length];
		for (int i = 0; i < targets.length; i++) {
			final int target = targets[i];
			labels[i] = Messages.get( DebugWarrior.class, "level_to", target );
			actions[i] = () -> setLevel( target );
		}
		DebugPager.show( Messages.get( DebugWarrior.class, "level_title" ),
				Messages.get( DebugWarrior.class, "level_body" ), labels, actions );
	}

	//Same path as the +1 entry: one earnExp(maxExp) per level, so HP, talents and essence slots follow.
	static void setLevel( int target ) {
		Hero hero = Dungeon.hero;
		int gain = DebugWarriorRules.levelsToGain( hero.lvl, target, Hero.MAX_LEVEL );
		if (gain == 0) {
			GLog.w( Messages.get( DebugWarrior.class, "level_already", hero.lvl ) );
			return;
		}
		hero.interrupt();
		for (int i = 0; i < gain; i++) {
			hero.earnExp( hero.maxExp(), DebugMenu.class );
		}
		hero.HP = hero.HT;
		hero.updateHT( false );
		hero.HP = hero.HT;
		GLog.p( Messages.get( DebugWarrior.class, "level_done", hero.lvl ) );
	}

	//Gives a Tengu's mask. A Ram or Barbarian subclass is cleared first so the choice can be made again.
	static void giveMask() {
		Hero hero = Dungeon.hero;
		String refusal = DebugWarriorRules.maskRefusal( Labyrinth.isWarrior(),
				hero.belongings.getItem( TengusMask.class ) != null );
		if (refusal != null) {
			GLog.w( Messages.get( DebugWarrior.class, refusal ) );
			return;
		}
		if (WarriorRules.pathOf( hero.subClass.name() ) != WarriorRules.WarriorPath.NONE) {
			hero.subClass = HeroSubClass.NONE;
			WarriorVerb.syncBuffs( hero );
			GLog.i( Messages.get( DebugWarrior.class, "mask_cleared" ) );
		}
		Item mask = new TengusMask().identify();
		if (!mask.collect()) {
			Dungeon.level.drop( mask, hero.pos );
		}
		GLog.p( Messages.get( DebugMenu.class, "given", mask.name() ) );
	}

	//A blue shaman a few tiles away on a clear line, already hunting the hero.
	static void spawnCaster() {
		int cell = casterCell();
		if (cell == -1) {
			GLog.w( Messages.get( DebugWarrior.class, "no_line" ) );
			return;
		}
		Shaman mob = Labyrinth.scaleForCycle( new Shaman.BlueShaman() );
		mob.pos = cell;
		GameScene.add( mob );
		mob.aggro( Dungeon.hero );
		GLog.i( Messages.get( DebugWarrior.class, "caster_hint" ) );
	}

	//Full heal, then one magic hit through the real damage path: hide cut, cap, Giant's Step and hardening all run.
	static void magicBolt() {
		Hero hero = Dungeon.hero;
		hero.HP = hero.HT;
		int damage = DebugWarriorRules.boltDamage( hero.HT );
		hero.damage( damage, new Shaman.EarthenBolt() );
		GLog.i( Messages.get( DebugWarrior.class, "bolt_hit", damage ) );
	}

	//A free, open cell SPAWN_STEPS away in one of the eight directions with a clear bolt line to the hero; -1 if none.
	private static int casterCell() {
		Level level = Dungeon.level;
		int width = level.width();
		for (int offset : PathFinder.NEIGHBOURS8) {
			int cell = Dungeon.hero.pos;
			boolean clear = true;
			for (int i = 0; i < DebugWarriorRules.SPAWN_STEPS && clear; i++) {
				int next = cell + offset;
				boolean wraps = next < 0 || next >= level.length() || Math.abs( next % width - cell % width ) > 1;
				clear = !wraps && DebugMenu.isFree( next ) && !level.solid[next];
				cell = next;
			}
			if (clear && new Ballistica( cell, Dungeon.hero.pos, Ballistica.MAGIC_BOLT ).collisionPos == Dungeon.hero.pos) {
				return cell;
			}
		}
		return -1;
	}
}
