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
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClass;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.sprites.HeroSprite;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndOptions;

//Asked by the guild clerk once the Goo is beaten: become the class of the core. The choice is forever; "Not yet"
//keeps the offer for the next visit.
public class WndClassOffer extends WndOptions {

	private final HeroClass cls;

	public WndClassOffer( HeroClass cls ) {
		super( HeroSprite.avatar( cls, 0 ), Messages.get( WndClassOffer.class, "title", cls.title() ),
				Messages.get( WndClassOffer.class, "body", cls.title() ),
				Messages.get( WndClassOffer.class, "accept", cls.title() ),
				Messages.get( WndClassOffer.class, "decline" ) );
		this.cls = cls;
	}

	@Override
	protected void onSelect( int index ) {
		if (index == 0) ClassGrant.become( Dungeon.hero, cls );
	}
}
