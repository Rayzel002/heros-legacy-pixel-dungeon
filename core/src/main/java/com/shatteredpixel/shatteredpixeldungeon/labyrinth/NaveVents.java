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
import com.shatteredpixel.shatteredpixeldungeon.effects.CellEmitter;
import com.shatteredpixel.shatteredpixeldungeon.effects.Speck;
import com.shatteredpixel.shatteredpixeldungeon.levels.Level;
import com.watabou.noosa.Game;
import com.watabou.noosa.Group;

//The warning of the nave's vents: while the cloud of a vent is about to puff on the next tick, bubbles rise on its water (the
//black water breathes in). It reads only MotherView, never the actors, so the game never waits on it. Lives in the level's
//visuals group, so a rebuilt scene has it again.
class NaveVents extends Group {

	//seconds between two bursts of bubbles while a warning stands
	private static final float INTERVAL = 0.25f;
	private static final int BUBBLES = 2;

	private int seen = MotherView.ventWarnSeq();
	private float wait = 0f;

	@Override
	public void update() {
		super.update();
		int[] warn = MotherView.ventWarn();
		if (warn.length == 0) {
			wait = 0f;
			return;
		}
		//a new warning starts at once
		if (seen != MotherView.ventWarnSeq()) {
			seen = MotherView.ventWarnSeq();
			wait = 0f;
		}
		wait -= Game.elapsed;
		if (wait > 0f) return;
		wait = INTERVAL;
		Level level = Dungeon.level;
		if (level == null) return;
		for (int cell : warn) {
			if (cell >= 0 && cell < level.heroFOV.length && level.heroFOV[cell]) {
				CellEmitter.get( cell ).burst( Speck.factory( Speck.BUBBLE ), BUBBLES );
			}
		}
	}
}
