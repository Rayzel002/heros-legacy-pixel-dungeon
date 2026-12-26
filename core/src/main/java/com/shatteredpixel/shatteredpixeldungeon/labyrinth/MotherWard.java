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
import com.shatteredpixel.shatteredpixeldungeon.effects.Speck;
import com.shatteredpixel.shatteredpixeldungeon.tiles.DungeonTilemap;
import com.watabou.noosa.Game;
import com.watabou.noosa.Group;
import com.watabou.noosa.Image;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.watabou.noosa.TextureFilm;
import com.watabou.noosa.Visual;
import com.watabou.noosa.particles.Emitter;
import com.watabou.utils.PointF;

//The rune ward round the caged Mother (art/mobs/rune_ward.px, light_bar.px): three faint arcs of a runic circle on the pond, one
//per seal, each going dark when its seal breaks, with three light shafts on each lit arc that shimmer, and strain violet (and
//flicker) beside her told beam. Motes rise from every lit arc. Gone once she wakes or dies. Lives in the level's visuals (rebuilt
//with the scene, nothing saved) and looks at the fight a couple of times a second, reading only the published values (MotherView)
//and the pool, never the level's mobs. Glow and flicker are alpha and particles in code, never drawn frames.
class MotherWard extends Group {

	static final String ARC_TEXTURE = "environment/custom_tiles/labyrinth_mother_ward.png";
	static final String BAR_TEXTURE = "environment/custom_tiles/labyrinth_mother_bar.png";

	private static final int LAIR = 1;
	private static final float LOOK_EVERY = 0.4f;
	private static final float MOTE_INTERVAL = 0.7f;
	private static final float FLICKER_STEP = 0.08f;

	private final int home = SanctuaryLayout.beastCell( LAIR );
	private final int width;
	private final PointF centre;

	private final TextureFilm arcFilm;
	private final TextureFilm barFilm;
	private final Image[] arcs = new Image[WardArt.ARCS];
	private final Image[][] bars = new Image[WardArt.ARCS][];
	private final int[][] barAngle = new int[WardArt.ARCS][];
	private final Emitter[] motes = new Emitter[WardArt.ARCS];

	//The bars south of her (WardArt.inFront) and their motes live here, drawn in the scene's effect layer above the mobs.
	private final Group front = new Group();
	private final FrontHost host = new FrontHost( front );

	private final boolean[] lit = new boolean[WardArt.ARCS];
	private final boolean[] litShown = new boolean[WardArt.ARCS];
	private boolean shown = true;
	private float untilLook = 0f;

	MotherWard() {
		width = Dungeon.level.width();
		centre = DungeonTilemap.tileCenterToWorld( home );
		arcFilm = new TextureFilm( ARC_TEXTURE, WardArt.SIZE, WardArt.SIZE );
		barFilm = new TextureFilm( BAR_TEXTURE, WardArt.BAR_WIDTH, WardArt.BAR_HEIGHT );

		for (int arc = 0; arc < WardArt.ARCS; arc++) {
			Image image = new Image( ARC_TEXTURE );
			image.frame( arcFilm.get( WardArt.arcFrame( arc, true ) ) );
			image.x = centre.x - WardArt.SIZE / 2f;
			image.y = centre.y - WardArt.SIZE / 2f;
			image.alpha( WardArt.ARC_ALPHA );
			arcs[arc] = image;
			add( image );
		}
		for (int arc = 0; arc < WardArt.ARCS; arc++) {
			barAngle[arc] = WardArt.barAngles( arc );
			bars[arc] = new Image[barAngle[arc].length];
			for (int i = 0; i < bars[arc].length; i++) {
				Image bar = new Image( BAR_TEXTURE );
				bar.frame( barFilm.get( 0 ) );
				float[] origin = WardArt.barOrigin( barAngle[arc][i], centre.x, centre.y );
				bar.x = origin[0];
				bar.y = origin[1];
				bar.alpha( WardArt.BAR_ALPHA );
				bars[arc][i] = bar;
				add( bar );
			}
			motes[arc] = moteEmitter( arc );
		}
		look();
	}

	//Light motes rise from the middle bar of a lit arc.
	private Emitter moteEmitter( int arc ) {
		float[] foot = WardArt.barOffset( barAngle[arc][1] );
		Emitter emitter = new Emitter();
		emitter.autoKill = false;
		emitter.pos( centre.x + foot[0] - 3, centre.y + foot[1] - 6, 6, 4 );
		emitter.pour( Speck.factory( Speck.LIGHT ), MOTE_INTERVAL );
		emitter.on = false;
		( WardArt.inFront( barAngle[arc][1] ) ? front : this ).add( emitter );
		return emitter;
	}

	@Override
	public void update() {
		if (host.parent == null) GameScene.effect( host ); //the scene's effect layer may not exist yet when the visuals are made
		untilLook -= Game.elapsed;
		if (untilLook <= 0f) {
			untilLook = LOOK_EVERY;
			look();
		}
		if (shown) animateBars();
		super.update();
	}

	@Override
	public void destroy() {
		host.killAndErase();
		front.destroy();
		super.destroy();
	}

	//Carries the front group in the effect layer (which takes Visuals); it updates and draws the group and takes itself out when
	//the ward is gone.
	private static class FrontHost extends Visual {
		private final Group group;

		FrontHost( Group group ) {
			super( 0, 0, 0, 0 );
			this.group = group;
		}

		@Override
		public void update() {
			group.update();
		}

		@Override
		public void draw() {
			group.draw();
		}
	}

	//Which arcs are lit and whether the ward shows at all; only published values are read.
	private void look() {
		PoolState pool = DrownedShrine.pool();
		boolean alive = pool != null && pool.downCell < 0;
		int light = pool == null ? 0 : pool.lightIndex;
		shown = WardArt.shown( MotherView.awake(), alive );
		for (int arc = 0; arc < WardArt.ARCS; arc++) {
			lit[arc] = WardArt.arcLit( arc, light, MotherView.awake(), alive );
			if (lit[arc] != litShown[arc]) {
				litShown[arc] = lit[arc];
				arcs[arc].frame( arcFilm.get( WardArt.arcFrame( arc, lit[arc] ) ) );
			}
			arcs[arc].visible = shown;
			motes[arc].on = shown && lit[arc];
			for (Image bar : bars[arc]) bar.visible = shown && lit[arc];
		}
	}

	//Each bar shimmers, three frames and back; the ones beside her told beam are violet and flicker.
	private void animateBars() {
		int tick = (int) ( Game.timeTotal / WardArt.SHIMMER_STEP );
		int flicker = (int) ( Game.timeTotal / FLICKER_STEP );
		float beam = WardArt.angleTo( home, MotherView.beam(), width );
		for (int arc = 0; arc < WardArt.ARCS; arc++) {
			if (!lit[arc]) continue;
			for (int i = 0; i < bars[arc].length; i++) {
				boolean strained = WardArt.strained( barAngle[arc][i], beam, WardArt.STRAIN_TOLERANCE );
				bars[arc][i].frame( barFilm.get( WardArt.barFrame( i + arc * 3, tick, strained ) ) );
				bars[arc][i].alpha( strained ? WardArt.flickerAlpha( flicker ) : WardArt.BAR_ALPHA );
			}
		}
	}
}
