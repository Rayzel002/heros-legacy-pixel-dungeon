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
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.effects.CellEmitter;
import com.shatteredpixel.shatteredpixeldungeon.effects.Flare;
import com.shatteredpixel.shatteredpixeldungeon.effects.particles.ShadowParticle;
import com.shatteredpixel.shatteredpixeldungeon.items.scrolls.ScrollOfRemoveCurse;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndOptions;
import com.watabou.noosa.Game;
import com.watabou.utils.Callback;

//What is left of the Drowned Mother: a body the curse still rises from. Read a Scroll of Remove Curse over it and the
//saint inside is free and the black water runs clean for good. It never moves and cannot be hurt. Placed by the pool's
//ticker after she falls; saved by class name, so never rename this class.
public class CursedRemains extends TownNpc {

	{
		spriteClass = MotherSprite.Remains.class;
	}

	@Override
	public boolean interact( Char c ) {
		if (c != Dungeon.hero) return true;
		if (Dungeon.hero.belongings.getItem( ScrollOfRemoveCurse.class ) == null) {
			GLog.w( Messages.get( this, "remains_cursed" ) );
			return true;
		}
		Game.runOnRenderThread( new Callback() {
			@Override
			public void call() {
				GameScene.show( new WndOptions( Messages.get( CursedRemains.class, "confirm_title" ),
						Messages.get( CursedRemains.class, "confirm_body" ),
						Messages.get( CursedRemains.class, "confirm_yes" ),
						Messages.get( CursedRemains.class, "confirm_no" ) ) {
					@Override
					protected void onSelect( int index ) {
						if (index == 0) free();
					}
				} );
			}
		} );
		return true;
	}

	//The scroll is read over the body: one scroll is spent, the curse lifts and the remains are gone.
	private void free() {
		Hero hero = Dungeon.hero;
		ScrollOfRemoveCurse scroll = hero.belongings.getItem( ScrollOfRemoveCurse.class );
		if (scroll == null || !isAlive()) return;
		scroll.identify();
		scroll.detach( hero.belongings.backpack );
		CellEmitter.get( pos ).burst( ShadowParticle.UP, 25 );
		if (sprite != null) new Flare( 6, 32 ).color( 0xFFFFCC, true ).show( sprite, 2f );
		//her soul rises over the cell; purely a picture, the game state below does not wait for it
		SaintSoulSprite.rise( pos );
		GLog.p( Messages.get( this, "freed" ) );
		Labyrinth.start.saintFreed = true;
		DrownedShrine.purify();
		destroy();
		if (sprite != null) sprite.killAndErase();
	}

	@Override
	public String name() {
		return Messages.get( this, "name" );
	}

	@Override
	public String description() {
		return Messages.get( this, "desc" );
	}
}
