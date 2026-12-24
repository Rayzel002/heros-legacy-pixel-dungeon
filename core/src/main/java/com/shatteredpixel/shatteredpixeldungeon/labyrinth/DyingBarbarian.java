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
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.PotionOfHealing;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.watabou.utils.Bundle;

//The barbarian who lost to the Hornfather, lying in the quarry's beetle room. The first time the hero talks to him
//he gives a Potion of Healing (sacred: it crumbles when the hero leaves the quarry) and points at the scroll.
public class DyingBarbarian extends TownNpc {

	private static final String GIVEN = "given";

	{
		spriteClass = DyingBarbarianSprite.class;
	}

	//the gift was given (once per built quarry); from then on he is a body that stays where it lies
	private boolean given = false;

	@Override
	protected void onTalk() {
		if (DyingBarbarianRules.givesPotion( given )) {
			PotionOfHealing potion = new PotionOfHealing();
			potion.identify();
			if (!potion.collect()) Dungeon.level.drop( potion, Dungeon.hero.pos ).sprite.drop();
		}
		if (DyingBarbarianRules.diesAfter( given )) {
			given = true;
			if (sprite != null) sprite.die();
		}
	}

	@Override
	protected boolean wantsTalk() {
		return NpcAlertRules.barbarian( given );
	}

	@Override
	protected String line() {
		return Messages.get( this, "line_last" );
	}

	@Override
	public boolean interact( Char c ) {
		if (DyingBarbarianRules.reply( given ) == DyingBarbarianRules.Reply.BODY) {
			//a body does not talk: examining it is the description
			if (c == Dungeon.hero) GLog.i( description() );
			return true;
		}
		return super.interact( c );
	}

	@Override
	public String name() {
		return Messages.get( this, given ? "name_body" : "name" );
	}

	@Override
	public String description() {
		return Messages.get( this, given ? "desc_body" : "desc" );
	}

	@Override
	public synchronized void updateSpriteState() {
		super.updateSpriteState();
		if (given && sprite instanceof DyingBarbarianSprite) ( (DyingBarbarianSprite) sprite ).lieDown();
	}

	@Override
	public void storeInBundle( Bundle bundle ) {
		super.storeInBundle( bundle );
		bundle.put( GIVEN, given );
	}

	@Override
	public void restoreFromBundle( Bundle bundle ) {
		super.restoreFromBundle( bundle );
		given = bundle.getBoolean( GIVEN );
	}
}
