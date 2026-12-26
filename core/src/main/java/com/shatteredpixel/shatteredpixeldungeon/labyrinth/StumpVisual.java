/*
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
import com.watabou.noosa.Game;
import com.watabou.noosa.Group;
import com.watabou.noosa.Image;
import com.watabou.noosa.TextureFilm;

//The broken stele of every seal she has lost, drawn on its stand while she is caged. A seal's own sprite fades after it breaks and
//is gone after a reload, so this lives in the level's visuals (rebuilt with the scene, nothing saved) and shows the stump again.
//Reads only the published values (MotherView) and the pool's light index, never the level's mobs.
class StumpVisual extends Group {

	private static final int LAIR = 1;
	private static final float LOOK_EVERY = 0.4f;

	private final int[] stands = SanctuaryLayout.lightSpots( LAIR );
	private final Image[] stumps = new Image[stands.length];
	//Whether she lived when the scene was made (asked once, before any actor runs): a dead one has no cage to show stumps of.
	private final boolean motherAlive;
	private float untilLook = 0f;

	StumpVisual() {
		SacredBeast mother = Dungeon.level == null ? null : DrownedShrine.mother();
		motherAlive = mother != null;
		//the published phase is static and survives reloads and new runs: republish what the level holds before the first frame
		MotherBehaviour behaviour = mother == null ? null : mother.motherBehaviour();
		MotherView.publishAwake( behaviour != null && behaviour.awake() );
		for (int i = 0; i < stumps.length; i++) {
			Image stump = new Image( SealSprite.TEXTURE );
			stump.frame( new TextureFilm( stump.texture, SealArt.STELE_WIDTH, SealArt.STELE_HEIGHT ).get( SealArt.FRAME_BROKEN ) );
			float[] origin = SealArt.spriteOrigin( stands[i], SanctuaryLayout.lairWidth( LAIR ) );
			stump.x = origin[0];
			stump.y = origin[1];
			stump.visible = false;
			stumps[i] = stump;
			add( stump );
		}
	}

	@Override
	public void update() {
		super.update();
		untilLook -= Game.elapsed;
		if (untilLook > 0) return;
		untilLook = LOOK_EVERY;

		PoolState pool = DrownedShrine.pool();
		int light = pool == null ? 0 : pool.lightIndex;
		int[] shown = SealArt.stumpCells( stands, light, MotherView.awake(), motherAlive );
		for (int i = 0; i < stumps.length; i++) stumps[i].visible = i < shown.length;
	}
}
