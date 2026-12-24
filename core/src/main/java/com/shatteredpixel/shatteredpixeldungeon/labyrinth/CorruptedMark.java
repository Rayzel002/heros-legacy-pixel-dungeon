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

import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.AllyBuff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.ui.BuffIndicator;
import com.watabou.noosa.Image;
import com.watabou.utils.Bundle;

//Carried by a monster the corruption front has twisted: a dark aura, extra HP (remembered here so it can be
//taken back exactly) and harder hits (CorruptionFront.scaleDamage). Not a ChampionEnemy, so Shattered's
//champion warning and rolls are untouched.
public class CorruptedMark extends Buff {

	private static final String BONUS_HP = "bonus_hp";
	private static final int AURA_COLOR = 0x3A1050;
	private static final int AURA_RAYS = 3;

	//The HP added to the monster's max when it was marked.
	int bonusHp = 0;

	{
		type = buffType.POSITIVE;
		revivePersists = true;
		immunities.add( AllyBuff.class );
	}

	@Override
	public int icon() {
		return BuffIndicator.CORRUPT;
	}

	@Override
	public void tintIcon( Image icon ) {
		icon.hardlight( 0.6f, 0.2f, 0.8f );
	}

	@Override
	public void fx( boolean on ) {
		if (on) target.sprite.aura( AURA_COLOR, AURA_RAYS );
		else target.sprite.clearAura();
	}

	@Override
	public String desc() {
		return Messages.get( this, "desc" );
	}

	@Override
	public void storeInBundle( Bundle bundle ) {
		super.storeInBundle( bundle );
		bundle.put( BONUS_HP, bonusHp );
	}

	@Override
	public void restoreFromBundle( Bundle bundle ) {
		super.restoreFromBundle( bundle );
		bonusHp = bundle.getInt( BONUS_HP );
	}
}
