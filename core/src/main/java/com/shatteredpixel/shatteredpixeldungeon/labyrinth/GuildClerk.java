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

import com.shatteredpixel.shatteredpixeldungeon.Statistics;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClass;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.ui.Window;

public class GuildClerk extends TownNpc {

	{
		spriteClass = GuildClerkSprite.class;
	}

	@Override
	protected String line() {
		int step = Labyrinth.corruption.step();
		String key = CorruptionRules.clerkLineKey(
				TownUnlocks.vialsOpen( Labyrinth.expedition.divesStarted(), Labyrinth.expedition.inDive() ),
				TownUnlocks.forgeOpen( Labyrinth.regions.everCleared( 0 ) ), step );
		return Messages.get( this, key, CorruptionFront.firstCovered( step ), Statistics.deepestFloor,
				CorruptionRules.deathsLeft( step ) );
	}

	@Override
	protected boolean wantsTalk() {
		return NpcAlertRules.clerk( ClassPathRules.offeredClass( Labyrinth.start.classChosen,
				Labyrinth.regions.everCleared( 0 ), Labyrinth.start.coreBeast ) != null );
	}

	//Once the Goo is beaten the clerk offers the class of the core; until then, the usual line.
	@Override
	protected Window talkWindow() {
		String route = ClassPathRules.offeredClass( Labyrinth.start.classChosen, Labyrinth.regions.everCleared( 0 ),
				Labyrinth.start.coreBeast );
		return route != null ? new WndClassOffer( HeroClass.valueOf( route ) ) : super.talkWindow();
	}
}
