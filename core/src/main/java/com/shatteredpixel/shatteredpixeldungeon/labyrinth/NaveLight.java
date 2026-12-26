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
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.watabou.glwrap.Blending;
import com.watabou.noosa.Game;
import com.watabou.noosa.Group;
import com.watabou.noosa.Halo;
import com.watabou.noosa.Image;
import com.watabou.noosa.TextureFilm;

//The nave's safe-tile light (art/dungeon/mother_room/causeway_opts.px, option B): the magic circle under the hero while he stands
//on a cell of the hidden causeway, pulsing between two tones with a soft halo, and nothing otherwise; and the dim circles of a
//stretch that has just shown itself (MotherView, published by DrownedShrine.showStretch). It reads only the hero's cell, the
//causeway object and MotherView, never the mobs. The glow is the Halo, never drawn into the sheet.
class NaveLight extends Group {

	private final TextureFilm frames = new TextureFilm( NaveArt.TEXTURE, NaveArt.TILE, NaveArt.TILE );
	private final Image circle = image();
	private final java.util.Map<Integer, Image> reveals = new java.util.HashMap<>();
	private final Group lightLayer = new LightLayer();
	private final Halo halo = new Halo( NaveArt.HALO_RADIUS, NaveArt.HALO_COLOR, NaveArt.HALO_BRIGHTNESS );

	NaveLight() {
		circle.visible = false;
		add( circle );
		halo.visible = false;
		lightLayer.add( halo );
		add( lightLayer );
	}

	private Image image() {
		Image image = new Image( NaveArt.TEXTURE );
		image.frame( frames.get( NaveArt.FRAME_LIT ) );
		return image;
	}

	@Override
	public void update() {
		super.update();
		Hero hero = Dungeon.hero;
		Causeway causeway = DrownedShrine.causeway();
		boolean alt = NaveArt.pulseAlt( Game.timeTotal );
		int width = Dungeon.level == null ? 0 : Dungeon.level.width();

		int heroCell = hero == null ? -1 : hero.pos;
		int frame = NaveArt.circleFrame( causeway != null && causeway.contains( heroCell ), alt );
		circle.visible = halo.visible = frame >= 0;
		if (frame >= 0) {
			circle.frame( frames.get( frame ) );
			circle.x = ( heroCell % width ) * NaveArt.TILE;
			circle.y = ( heroCell / width ) * NaveArt.TILE;
			halo.point( circle.x + NaveArt.TILE / 2f, circle.y + NaveArt.TILE / 2f );
		}

		if (causeway != null) updateReveals( causeway, heroCell, width );
	}

	//A dim circle on each cell of a just-shown stretch, but not under the hero (he has the lit one).
	private void updateReveals( Causeway causeway, int heroCell, int width ) {
		float now = Actor.now();
		for (int cell : causeway.cells()) {
			boolean show = cell != heroCell && MotherView.revealedCell( cell, now );
			Image image = reveals.get( cell );
			if (image == null) {
				if (!show) continue;
				image = image();
				image.frame( frames.get( NaveArt.FRAME_REVEAL ) );
				image.x = ( cell % width ) * NaveArt.TILE;
				image.y = ( cell / width ) * NaveArt.TILE;
				reveals.put( cell, image );
				addToBack( image );
			}
			image.visible = show;
		}
	}

	//Draws the halo in light mode so it brightens the water instead of greying it.
	private static class LightLayer extends Group {
		@Override
		public void draw() {
			Blending.setLightMode();
			super.draw();
			Blending.setNormalMode();
		}
	}
}
