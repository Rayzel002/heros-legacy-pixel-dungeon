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

import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob;
import com.watabou.utils.Random;

//A crystal fawn of the Sacred Deer (the deer's descendant): weak melee, hunts the hero, worth no experience and no essence. Its crystal
//hide still holds his light, so where it dies a mirror stands (DeerBehaviour.fawnFell). His light does not hurt it. A plain melee mob in
//the RamBeetle idiom (stats from DeerRules). Saved by class name, so never rename this class.
public class CrystalFawn extends Mob {

	{
		spriteClass = CrystalFawnSprite.class;

		HP = HT = DeerRules.FAWN_HP;
		defenseSkill = DeerRules.FAWN_DEFENSE;

		EXP = 0;
		maxLvl = -2;

		properties.add( Property.BOSS_MINION );
	}

	//In his grace circle the fawns sleep on (revision 7.1: his light first); a blow wakes one, as ever.
	@Override
	protected boolean act() {
		if (state == SLEEPING && DeerBehaviour.fawnsHeld()) {
			spend( TICK );
			return true;
		}
		return super.act();
	}

	@Override
	public int damageRoll() {
		return Random.NormalIntRange( DeerRules.FAWN_DAMAGE_MIN, DeerRules.FAWN_DAMAGE_MAX );
	}

	@Override
	public int attackSkill( Char target ) {
		return DeerRules.FAWN_ATTACK;
	}

	@Override
	public float spawningWeight() {
		return 0;
	}

	@Override
	public boolean reset() {
		return true;
	}

	//Mob.die first (the loot, the hooks, then Char.destroy takes it off the cell), then the mirror is born where it stood.
	@Override
	public void die( Object cause ) {
		int at = pos;
		super.die( cause );
		DeerBehaviour.fawnFell( at );
	}
}
