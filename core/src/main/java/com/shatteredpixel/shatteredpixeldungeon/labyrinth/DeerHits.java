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
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.effects.Beam;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;
import com.watabou.utils.PointF;

//The Sacred Deer's damage sources and the picture of his light.
class DeerHits {

	//The light's picture: the Cleric's Sunray in the deer's pale gold.
	static class DeerRay extends Beam.SunRay {

		DeerRay( PointF from, PointF to ) {
			super( from, to );
			tint( 1f, 0.96f, 0.82f, 1f );
		}
	}

	//The damage source of his gaze.
	static class DeerGaze implements Hero.Doom {

		@Override
		public void onDeath() {
			Dungeon.fail( this );
			GLog.n( Messages.get( this, "ondeath" ) );
		}
	}

	//The damage source of a discharge: his own light led through him from one crystal to its twin. The only thing that wounds him.
	//It is not a Doom: it only ever hurts the deer.
	static class DeerDischarge {
	}

	//The damage source of his own light coming back to him through a square-on mirror. Not a Doom: it only ever hurts the deer.
	static class DeerReflect {
	}

	//The damage source of the lightning between his crystals.
	static class DeerArc implements Hero.Doom {

		@Override
		public void onDeath() {
			Dungeon.fail( this );
			GLog.n( Messages.get( this, "ondeath" ) );
		}
	}
}
