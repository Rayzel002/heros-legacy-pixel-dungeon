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

import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;

//The keeper of the old pilgrim shrine, who greets the hero at the foot of the Sanctuary. Talking to him is the
//second step of the new-player guide (the save key keeps its old name, talked_clerk). Once the hero has a core he
//teaches the class the beast grants.
public class ShrineKeeper extends TownNpc {

	{
		spriteClass = ShrineKeeperSprite.class;
	}

	@Override
	protected void onTalk() {
		Guide.onClerkTalked();
		if (Labyrinth.start.sanctuaryDone) Guide.onClassTaught();
	}

	@Override
	protected boolean wantsTalk() {
		return NpcAlertRules.keeper( Labyrinth.guide.talkedClerk, Labyrinth.start.sanctuaryDone, Labyrinth.guide.taughtClass );
	}

	//The route of the class the hero's core makes of them, once the core is set and its road is built.
	private static String classRoute() {
		return ClassPathRules.classTalk( Labyrinth.start.sanctuaryDone, Labyrinth.start.coreBeast );
	}

	@Override
	protected String line() {
		String route = classRoute();
		if (route != null) return Messages.get( this, "class_" + route.toLowerCase( java.util.Locale.ROOT ) );
		if (Labyrinth.start.sanctuaryDone) return Messages.get( this, "class_generic" );
		return Messages.get( this, "line" ) + "\n\n" + Messages.get( this, "line_plaques" );
	}
}
