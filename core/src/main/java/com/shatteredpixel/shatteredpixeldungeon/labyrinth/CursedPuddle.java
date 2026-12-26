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

import com.shatteredpixel.shatteredpixeldungeon.levels.traps.Trap;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.watabou.utils.Bundle;

//A tile of the Drowned Mother's hidden curse on the stone of her room: it is laid hidden (a secret trap with no glyph), shows
//for a moment, then is invisible again; stepping on it roots and drains the hero and shows it for good (CursedWaterTilemap
//draws only shown ones). It never goes off for good.
//Saved by class name, so never rename this class.
public class CursedPuddle extends Trap {

	private static final String SHOWN = "dm_puddle_shown";

	{
		color = BLACK;
		shape = WAVES;
		disarmedByActivation = false;
		canBeSearched = false;
	}

	//Whether the tile is drawn: false while it is hidden, true once the hero has found it. Not the trap's own glyph.
	boolean shown = false;

	//Finding it draws the tile, never the trap glyph.
	@Override
	public Trap reveal() {
		shown = true;
		DrownedShrine.publishPuddles( com.shatteredpixel.shatteredpixeldungeon.Dungeon.level );
		GameScene.updateMap( pos );
		return this;
	}

	@Override
	public void activate() {
		DrownedShrine.gripPuddle( pos );
	}

	@Override
	public void storeInBundle( Bundle bundle ) {
		super.storeInBundle( bundle );
		bundle.put( SHOWN, shown );
	}

	@Override
	public void restoreFromBundle( Bundle bundle ) {
		super.restoreFromBundle( bundle );
		shown = bundle.contains( SHOWN ) && bundle.getBoolean( SHOWN );
	}
}
