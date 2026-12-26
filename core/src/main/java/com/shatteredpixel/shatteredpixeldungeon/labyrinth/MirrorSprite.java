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

import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.effects.Speck;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.sprites.PylonSprite;
import com.shatteredpixel.shatteredpixeldungeon.tiles.DungeonTilemap;
import com.watabou.noosa.ColorBlock;
import com.watabou.noosa.particles.Emitter;
import com.watabou.utils.PointF;

//A mirror's picture: Shattered's pylon, tinted, stands in until it is drawn (the Pylon idiom, as RelayCrystalSprite). A pale line across its
//cell shows it faces him. Two looks: bright with a glint while his light can reach it (it will work), dull and still while it sits inside
//another mirror's shadow (it waits). The line is a plain block added to the scene's effects layer (above the mobs), so it is rebuilt with
//the scene. show() is called only from the actor thread (Mirror.setLit) and when the sprite is linked to its mirror, so it holds no game
//state and has no update().
public class MirrorSprite extends PylonSprite {

	private static final int LINE = 0xFFCFF0FF;
	private static final float LENGTH = 14f;
	private static final float THICKNESS = 2f;
	private static final float BRIGHT = 0.95f;
	private static final float MIDDLE = 0.55f;
	private static final float GLINT_EVERY = 0.35f;
	private static final float DULL_R = 0.45f, DULL_G = 0.6f, DULL_B = 0.75f, DULL_A = 0.6f;
	private static final float LIT_R = 0.8f, LIT_G = 0.95f, LIT_B = 1f, LIT_A = 0.45f;

	private ColorBlock line;
	private Emitter glint;
	private boolean lit = true;
	private float angle;
	private boolean shown;

	public MirrorSprite() {
		super();
		tint( LIT_R, LIT_G, LIT_B, LIT_A );
	}

	//Shows whether his light can reach it, with the line at this angle (degrees on screen).
	public void show( boolean reached, float lineAngle ) {
		lit = reached;
		angle = lineAngle;
		shown = true;
		showLine();
	}

	//Linked to its mirror (when the scene is built): the mirror's own state is shown at once.
	@Override
	public void link( Char ch ) {
		super.link( ch );
		if (ch instanceof Mirror) show( ( (Mirror) ch ).lit(), ( (Mirror) ch ).lineAngle() );
	}

	private void showLine() {
		if (!shown || parent == null || ch == null) return;
		if (line == null || line.parent == null) {
			line = new ColorBlock( LENGTH, THICKNESS, LINE );
			//a 1 x 1 texture scaled up: its origin is the middle of that texel, so the line turns about its own centre
			line.origin.set( 0.5f, 0.5f );
			PointF centre = DungeonTilemap.tileCenterToWorld( ch.pos );
			line.x = centre.x - 0.5f;
			line.y = centre.y - 0.5f;
			//in the scene's effects layer: above the mobs (the pylon would hide it) and under the fog, rebuilt with the scene
			GameScene.effect( line );
		}
		line.angle = angle;
		line.alpha( lit ? BRIGHT : MIDDLE );
		if (lit) {
			tint( LIT_R, LIT_G, LIT_B, LIT_A );
			if (glint == null) {
				glint = emitter();
				if (glint != null) glint.pour( Speck.factory( Speck.LIGHT ), GLINT_EVERY );
			}
		} else {
			tint( DULL_R, DULL_G, DULL_B, DULL_A );
			stopGlint();
		}
	}

	private void stopGlint() {
		if (glint != null) glint.on = false;
		glint = null;
	}

	//The mirror broke: its line goes with it.
	@Override
	public void killAndErase() {
		if (line != null) line.killAndErase();
		stopGlint();
		super.killAndErase();
	}
}
