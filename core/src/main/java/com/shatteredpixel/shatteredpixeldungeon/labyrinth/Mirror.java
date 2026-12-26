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

import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob;
import com.shatteredpixel.shatteredpixeldungeon.effects.CellEmitter;
import com.shatteredpixel.shatteredpixeldungeon.effects.Speck;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndInfoMob;
import com.watabou.noosa.Game;
import com.watabou.noosa.audio.Sample;
import com.watabou.utils.Callback;

//A mirror left where one of the Sacred Deer's crystals fell: a prop mob in the DM-300 Pylon idiom (neutral, immovable, static, never
//dies by damage, no buffs). It faces him: it blocks his light and casts a shadow until his light lands on it, then it reflects and breaks.
//The deer's DeerBehaviour owns where mirrors stand (MirrorField); this only shows whether his light can reach it. A tap shows its
//description. It breaks as the Sheep is removed (destroy, erase the sprite). Saved by class name, so never rename this class.
public class Mirror extends Mob {

	{
		spriteClass = MirrorSprite.class;

		HP = HT = 1;
		EXP = 0;
		maxLvl = -2;
		defenseSkill = 0;

		properties.add( Property.BOSS_MINION );
		properties.add( Property.INORGANIC );
		properties.add( Property.IMMOVABLE );
		properties.add( Property.STATIC );
		//reachable by tap even when the hero is blind
		properties.add( Property.OBJECT );

		state = PASSIVE;
		alignment = Alignment.NEUTRAL;
	}

	//What it shows: whether his light can reach it (it is not inside another mirror's shadow). The deer sets it from the actor thread
	//(setLit) every turn; a rebuilt sprite shows it again. Not saved.
	private boolean lit = true;

	//Needed by the save system.
	public Mirror() {
		super();
	}

	boolean lit() {
		return lit;
	}

	//The angle its line is drawn at, across the way to him (the same on every thread: it reads the layout, not the level).
	float lineAngle() {
		return MirrorPlan.lineAngle( SanctuaryLayout.beastCell( DeerRules.LAIR ), pos, SanctuaryLayout.lairWidth( DeerRules.LAIR ) );
	}

	//His light can reach it, or not (called on the actor thread only).
	void setLit( boolean reached ) {
		lit = reached;
		if (sprite instanceof MirrorSprite) ( (MirrorSprite) sprite ).show( lit, lineAngle() );
	}

	//It breaks: gone from the level and the scene with a burst of light, as a Sheep is removed. Actor thread only.
	void shatter() {
		int cell = pos;
		boolean seen = Dungeon.level != null && Dungeon.level.heroFOV[cell];
		destroy();
		if (sprite != null) sprite.killAndErase();
		if (seen) {
			CellEmitter.get( cell ).burst( Speck.factory( Speck.LIGHT ), 8 );
			Sample.INSTANCE.play( Assets.Sounds.SHATTER );
		}
	}

	@Override
	protected boolean act() {
		spend( TICK );
		return true;
	}

	@Override
	public void beckon( int cell ) {
		//do nothing
	}

	@Override
	public boolean reset() {
		return true;
	}

	//A tap shows what it is (no turn is spent): it has nothing to turn.
	@Override
	public boolean interact( Char c ) {
		//windows build text, which only the render thread may do (as TownNpc.interact and Shattered's Ghost.interact)
		if (c == Dungeon.hero) {
			final Mirror mirror = this;
			Game.runOnRenderThread( new Callback() {
				@Override
				public void call() {
					GameScene.show( new WndInfoMob( mirror ) );
				}
			} );
		}
		return true;
	}

	@Override
	public String description() {
		return Messages.get( this, "desc" );
	}

	//Immune to every buff and debuff.
	@Override
	public boolean add( Buff buff ) {
		return false;
	}

	@Override
	public boolean isInvulnerable( Class effect ) {
		return true;
	}

	@Override
	public void damage( int dmg, Object src ) {
		//nothing hurts a mirror
	}

	@Override
	public void die( Object cause ) {
		//a mirror never dies by damage: the deer's rules shatter it
	}
}
