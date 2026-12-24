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

import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Albino;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Bandit;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.CausticSlime;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Crab;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Gnoll;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.GnollExile;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Goo;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.HermitCrab;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Rat;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Slime;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Snake;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Swarm;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Thief;
import com.shatteredpixel.shatteredpixeldungeon.levels.traps.RockfallTrap;

//Sewer base scale: region 0 enemies are tougher than Shattered's from the first run, before any cycle scaling.
//HP x1.5 (rounded down) and +2 to every hit; Goo has 150 HP. Cycle scaling stacks on top of this base.
public final class SewerBase {

	public static final int GOO_HP = 150;
	static final int BONUS_DAMAGE = 2;
	//Traps act as if this many floors deeper, plus one per later cycle.
	static final int TRAP_DEPTH_BONUS = 3;

	private static final Class<?>[] ROSTER = {
			Rat.class, Albino.class, Snake.class, Gnoll.class, GnollExile.class, Crab.class, HermitCrab.class,
			Swarm.class, Slime.class, CausticSlime.class, Thief.class, Bandit.class, Goo.class };

	private SewerBase() {
	}

	//HP of 0 or less is left alone; otherwise x1.5 rounded down.
	public static int baseHp( int hp ) {
		return hp <= 0 ? hp : hp * 3 / 2;
	}

	//Damage of 0 or less is left alone; otherwise +2.
	public static int baseDamage( int damage ) {
		return damage <= 0 ? damage : damage + BONUS_DAMAGE;
	}

	//Goo is never below 150 HP; Shattered's 100 and its stronger-bosses 120 both become 150.
	public static int gooHp( int hp ) {
		return Math.max( hp, GOO_HP );
	}

	public static int spawnHp( int hp, boolean based, int cycle ) {
		return CycleScaling.scaledHp( based ? baseHp( hp ) : hp, cycle );
	}

	public static int hitDamage( int damage, boolean based, int cycle ) {
		return CycleScaling.scaledDamage( based ? baseDamage( damage ) : damage, cycle );
	}

	//Exact class match, so Labyrinth's own monsters and quest minibosses are left out.
	public static boolean onRoster( Class<?> type ) {
		for (Class<?> c : ROSTER) {
			if (c == type) return true;
		}
		return false;
	}

	//True when a character gets the base: an enemy mob of the roster on a tracked floor of region 0.
	public static boolean applies( boolean tracksPower, int region, boolean isMob, boolean isEnemy, boolean onRoster ) {
		return tracksPower && region == 0 && isMob && isEnemy && onRoster;
	}

	//Traps share the mobs' rule: tracked floors of region 0 only.
	public static boolean trapsApply( boolean tracksPower, int region ) {
		return tracksPower && region == 0;
	}

	//+2 on a trap's direct hit, for every value including 0 or less: armour is already taken off,
	//so (raw - dr) + 2 equals (raw + 2) - dr.
	public static int trapHit( int damage, boolean applies ) {
		return applies ? damage + BONUS_DAMAGE : damage;
	}

	//Depth a trap uses for its power: 3 floors deeper, plus one per later cycle.
	public static int trapDepth( int depth, boolean applies, int cycle ) {
		return applies ? depth + TRAP_DEPTH_BONUS + Math.max( 0, Math.min( cycle, CycleScaling.MAX_CYCLE ) ) : depth;
	}

	//Rockfall (and Gnoll rockfall) already scale their hit by depth, so they only get the +2.
	public static boolean trapUsesDepth( Class<?> type ) {
		return !RockfallTrap.class.isAssignableFrom( type );
	}
}
