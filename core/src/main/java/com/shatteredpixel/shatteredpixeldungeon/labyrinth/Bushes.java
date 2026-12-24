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
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.effects.CellEmitter;
import com.shatteredpixel.shatteredpixeldungeon.effects.particles.LeafParticle;
import com.watabou.noosa.Game;
import com.watabou.noosa.audio.Sample;
import com.watabou.noosa.particles.Emitter;
import com.watabou.utils.Callback;
import com.watabou.utils.ColorMath;
import com.watabou.utils.Random;

//Breaks the town's dead bushes under the hero. Called from the hero's move hook (EssenceHooks) on the game thread;
//the picture and the effect are changed on the render thread, like the footprints.
public class Bushes {

	//dry brown leaves, not the level's green: these bushes are dead
	private static final Emitter.Factory DEAD_LEAVES = new Emitter.Factory() {
		@Override
		public void emit( Emitter emitter, int index, float x, float y ) {
			LeafParticle p = (LeafParticle) emitter.recycle( LeafParticle.class );
			p.color( ColorMath.random( 0x4A3C2A, 0x9A8A66 ) );
			p.reset( x, y );
		}
	};

	//Hero.move, through EssenceHooks: the hero stepped from a cell (-1 when it was not a walk).
	public static void onHeroMoved( Hero hero, int from ) {
		if (!(Dungeon.level instanceof TownLevel) || from < 0) return;
		final TownLevel town = (TownLevel) Dungeon.level;
		final int cell = hero.pos;
		if (!town.breakBushAt( cell )) return;
		Game.runOnRenderThread( new Callback() {
			@Override
			public void call() {
				//the level may have changed since the step
				if (Dungeon.level != town) return;
				town.refreshBushes();
				Emitter leaves = CellEmitter.get( cell );
				if (leaves != null) leaves.burst( DEAD_LEAVES, 4 );
				Sample.INSTANCE.play( Assets.Sounds.TRAMPLE, 1, Random.Float( 0.96f, 1.05f ) );
			}
		} );
	}
}
