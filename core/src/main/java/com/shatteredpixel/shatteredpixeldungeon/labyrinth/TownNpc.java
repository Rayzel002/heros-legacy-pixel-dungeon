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
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.npcs.NPC;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.ui.Window;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndQuest;
import com.watabou.noosa.Game;
import com.watabou.utils.Callback;

//A townsperson who stays on their spot, cannot be hurt or affected, and
//says one line when the hero talks to them. The line is the "line" message
//of the concrete class.
public abstract class TownNpc extends NPC {

	{
		properties.add( Property.IMMOVABLE );
	}

	@Override
	public int defenseSkill( Char enemy ) {
		return INFINITE_EVASION;
	}

	@Override
	protected Char chooseEnemy() {
		return null;
	}

	@Override
	public void damage( int dmg, Object src ) {
		//do nothing
	}

	@Override
	public void die( Object cause ) {
		//townspeople cannot be killed
	}

	@Override
	public boolean add( Buff buff ) {
		return false;
	}

	@Override
	public boolean reset() {
		return true;
	}

	//What this townsperson says; a subclass may change it as the town opens up.
	protected String line() {
		return Messages.get( this, "line" );
	}

	//Runs on the game thread each time the hero talks to this townsperson, before the window opens.
	protected void onTalk() {}

	//The window opened when the hero talks to this townsperson (built on the render thread).
	protected Window talkWindow() {
		return new WndQuest( this, line() );
	}

	//Whether the hero is expected to talk to this townsperson now (NpcAlertRules); shown as the talk bubble over the head.
	protected boolean wantsTalk() {
		return false;
	}

	//Shows or hides the talk bubble to match wantsTalk. It pulses and stays until hidden. Mob.act only removes
	//Alert, Lost and Investigate icons, so it leaves the bubble alone and nothing is recreated each turn.
	public void refreshAlert() {
		if (sprite == null) return;
		if (wantsTalk()) {
			TalkEmo.show( sprite );
		} else {
			TalkEmo.hide( sprite );
		}
	}

	//Refreshes every townsperson on the level; run when guide state changes.
	public static void refreshAlerts() {
		if (Dungeon.level == null) return;
		for (Mob mob : Dungeon.level.mobs.toArray( new Mob[0] )) {
			if (mob instanceof TownNpc) ( (TownNpc) mob ).refreshAlert();
		}
	}

	//runs when the sprite is linked (level load, or the NPC is placed)
	@Override
	public synchronized void updateSpriteState() {
		super.updateSpriteState();
		refreshAlert();
	}

	@Override
	public boolean interact( Char c ) {
		sprite.turnTo( pos, c.pos );

		if (c != Dungeon.hero) {
			return true;
		}

		onTalk();
		refreshAlert();
		Game.runOnRenderThread( new Callback() {
			@Override
			public void call() {
				GameScene.show( talkWindow() );
			}
		} );
		return true;
	}
}
