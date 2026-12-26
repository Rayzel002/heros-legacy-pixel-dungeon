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
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.FlavourBuff;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.ui.BuffIndicator;
import com.watabou.noosa.Image;

//A magic hit hardens a Barbarian's skin: flat extra armour for a few turns. Hit again, the time is set back, the
//armour never adds up. A flavour buff, so the game saves its time left. Saved by class name, so never rename it.
public class HideHardened extends FlavourBuff {

	{
		type = buffType.POSITIVE;
		announced = true;
	}

	//The flat armour the hero has from a hardened hide right now (0 when not hardened).
	static int armorOf( Char ch ) {
		return WarriorRules.hardenArmor( ch != null && ch.buff( HideHardened.class ) != null );
	}

	@Override
	public int icon() {
		return BuffIndicator.ARMOR;
	}

	@Override
	public void tintIcon( Image icon ) {
		icon.hardlight( 0.6f, 0.9f, 0.6f );
	}

	@Override
	public float iconFadePercent() {
		return Math.max( 0, ( WarriorBalance.HARDEN_TURNS - visualcooldown() ) / WarriorBalance.HARDEN_TURNS );
	}

	@Override
	public String desc() {
		return Messages.get( this, "desc", WarriorBalance.HARDEN_ARMOR, dispTurns() );
	}
}
