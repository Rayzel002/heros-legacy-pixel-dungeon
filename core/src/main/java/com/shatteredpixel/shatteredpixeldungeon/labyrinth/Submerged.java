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
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.sprites.CharSprite;
import com.shatteredpixel.shatteredpixeldungeon.ui.BuffIndicator;

//Hidden under cursed water: the creature counts as invisible (the hero will not target it, it is faint on screen) and
//its owner makes it untouchable. Shattered has no submerge, so this borrows Invisibility's counter. Removed when it
//surfaces or the water is cleansed. Saved by class name, so never rename this class.
public class Submerged extends Buff {

	{
		type = buffType.NEUTRAL;
	}

	@Override
	public boolean attachTo( Char target ) {
		if (!super.attachTo( target )) return false;
		target.invisible++;
		return true;
	}

	@Override
	public void detach() {
		if (target.invisible > 0) target.invisible--;
		super.detach();
	}

	@Override
	public int icon() {
		return BuffIndicator.NONE;
	}

	@Override
	public void fx( boolean on ) {
		//the Mother sinks into her own pose instead of fading
		if (target.sprite instanceof MotherSprite) {
			if (on) ( (MotherSprite) target.sprite ).submerge();
			else ( (MotherSprite) target.sprite ).surface();
		} else if (on) {
			target.sprite.add( CharSprite.State.INVISIBLE );
		} else if (target.invisible == 0) {
			target.sprite.remove( CharSprite.State.INVISIBLE );
		}
	}

	@Override
	public String name() {
		return Messages.get( this, "name" );
	}

	@Override
	public String desc() {
		return Messages.get( this, "desc" );
	}
}
