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

import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.FlavourBuff;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.ui.BuffIndicator;
import com.watabou.noosa.Image;

//Giant's Step: the next ranged essence active reaches one tile further. Spent by the next active, or gone after
//a few turns. A flavour buff, so the game saves its time left. Saved by class name, so never rename it.
public class GiantsStep extends FlavourBuff {

	{
		type = buffType.POSITIVE;
		announced = true;
	}

	@Override
	public int icon() {
		return BuffIndicator.FURY;
	}

	@Override
	public void tintIcon( Image icon ) {
		icon.hardlight( 0.7f, 0.8f, 1f );
	}

	@Override
	public float iconFadePercent() {
		return Math.max( 0, ( WarriorBalance.GIANT_STEP_TURNS - visualcooldown() ) / WarriorBalance.GIANT_STEP_TURNS );
	}

	@Override
	public String desc() {
		return Messages.get( this, "desc", WarriorBalance.GIANT_STEP_TILES, dispTurns() );
	}
}
