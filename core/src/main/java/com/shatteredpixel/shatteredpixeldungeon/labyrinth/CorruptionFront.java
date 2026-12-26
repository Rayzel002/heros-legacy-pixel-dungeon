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
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob;
import com.shatteredpixel.shatteredpixeldungeon.levels.Level;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;

import java.util.ArrayList;

//The engine side of the corruption: marks and unmarks monsters, and pushes the front back when a corrupted
//boss falls. The rules are in CorruptionRules.
class CorruptionFront {

	private static boolean eligible( Mob mob ) {
		return mob != null && mob.alignment == Char.Alignment.ENEMY;
	}

	private static boolean covers( int depth, int branch ) {
		return CorruptionRules.isCovered( depth, branch, Labyrinth.corruption.step() );
	}

	static boolean marked( Char ch ) {
		return ch != null && ch.buff( CorruptedMark.class ) != null;
	}

	//A mob Level.createMob just made.
	static void onSpawn( Mob mob ) {
		apply( mob, covers( Dungeon.depth, Dungeon.branch ) );
	}

	//The hero arrived: every mob on this floor matches the front, so a floor left behind clears and a newly
	//covered one fills. A mob that already carries its mark (a reload) is left alone.
	static void onArrive( Level level ) {
		if (level == null) return;
		boolean covered = covers( Dungeon.depth, Dungeon.branch );
		for (Mob mob : new ArrayList<>( level.mobs )) {
			apply( mob, covered );
		}
	}

	private static void apply( Mob mob, boolean covered ) {
		switch (CorruptionRules.markAction( covered, eligible( mob ), marked( mob ) )) {
			case ADD:
				mark( mob );
				break;
			case REMOVE:
				unmark( mob );
				break;
			default:
				break;
		}
	}

	static void mark( Mob mob ) {
		if (marked( mob )) return;
		int bonus = CorruptionRules.hpBonus( mob.HT );
		CorruptedMark mark = Buff.affect( mob, CorruptedMark.class );
		if (!marked( mob )) return;
		mark.bonusHp = bonus;
		mob.HT += bonus;
		mob.HP += bonus;
	}

	static void unmark( Mob mob ) {
		CorruptedMark mark = mob.buff( CorruptedMark.class );
		if (mark == null) return;
		mob.HT = Math.max( 1, mob.HT - mark.bonusHp );
		mob.HP = CorruptionRules.hpAfterUnmark( mob.HP, mob.HT );
		mark.detach();
	}

	//A mob is starting to die: a marked boss beats the corruption back one step.
	static void onMobDeath( Mob mob ) {
		if (!CorruptionRules.bossKillPushesBack( Char.hasProp( mob, Char.Property.BOSS ), marked( mob ) )) return;
		Labyrinth.corruption.onCorruptedBossKill();
		GLog.p( Messages.get( CorruptionFront.class, "boss_pushed" ) );
	}

	//The damage a monster deals to the hero, harder when it is corrupted.
	static int scaleDamage( Char attacker, int damage ) {
		return CorruptionRules.hitDamage( damage, marked( attacker ) );
	}

	//Back in town alive: how close the corruption is. Nothing is said while it is at zero.
	static void warnInTown() {
		int step = Labyrinth.corruption.step();
		if (step <= 0) return;
		if (CorruptionRules.townFallen( step )) {
			GLog.n( Messages.get( CorruptionFront.class, "town_fallen" ) );
		} else {
			GLog.w( Messages.get( CorruptionFront.class, "town_climbing", lineArgs( step ) ) );
		}
	}

	//The arguments of the "reached X, next Y, deaths left" lines (town warning and guild clerk).
	static Object[] lineArgs( int step ) {
		int next = CorruptionRules.nextRegion( step );
		return new Object[]{
				regionName( CorruptionRules.frontRegion( step ) ),
				next >= 0 ? regionName( next ) : Messages.get( CorruptionFront.class, "region_town" ),
				CorruptionRules.deathsLeft( step ) };
	}

	private static String regionName( int region ) {
		return Messages.get( CorruptionFront.class, "region_" + Math.max( 0, region ) );
	}
}
