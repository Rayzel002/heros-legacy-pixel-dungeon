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
import com.shatteredpixel.shatteredpixeldungeon.effects.Beam;
import com.shatteredpixel.shatteredpixeldungeon.effects.Flare;
import com.shatteredpixel.shatteredpixeldungeon.effects.Speck;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.scenes.PixelScene;
import com.shatteredpixel.shatteredpixeldungeon.sprites.CharSprite;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSprite;
import com.watabou.noosa.Camera;
import com.watabou.noosa.Game;
import com.watabou.noosa.Group;
import com.watabou.noosa.Visual;
import com.watabou.noosa.audio.Sample;
import com.watabou.noosa.particles.Emitter;
import com.watabou.utils.PointF;

//The Drowned Mother's ending, as it is shown (the timeline is RitualShot): every stand fires a beam of light into the pond where she
//fell and goes dark, the light swells there into a ball, the ball travels north to the altar with the camera on it, and becomes the
//Remove Curse scroll that drops on the altar; the rune stays lit and breathes. The state is final at her death (the scroll lies
//hidden on the altar, PoolState.altarLit is set); this only reveals it, on the render thread, from the values MotherView publishes.
//A scene rebuilt later (a reload) shows the end at once. Rebuilt with the scene, nothing saved.
class RitualVisual extends Group {

	private static final int LAIR = 1;
	private static final float RUNE_RADIUS = 11f, RUNE_BRIGHTNESS = 0.22f;
	private static final float BALL_BRIGHTNESS = 0.55f;
	private static final float ORBIT_EVERY = 0.06f;
	private static final float PAN_SPEED = 5f;
	private static final float SHAKE_MAGNITUDE = 1f, SHAKE_TIME = 0.3f;
	private static final int HOLY = 0xFFFFE0;

	//The scroll sprite hidden until the light has gathered; set by the actor thread when she falls, taken by this on the render thread.
	private static volatile ItemSprite hidden;

	private final int[] stands = SanctuaryLayout.lightSpots( LAIR );
	private final int width = SanctuaryLayout.lairWidth( LAIR );
	private final int altar = SanctuaryLayout.altarCell( LAIR );

	private final SealSprite.LightHalo ball = new SealSprite.LightHalo();
	private final SealSprite.LightHalo rune = new SealSprite.LightHalo();
	//What the camera follows: a point with no picture that rides with the ball.
	private final Visual marker = new Visual( 0, 0, 0, 0 ) {
		@Override
		public void draw() {
		}
	};

	private int seen;
	private boolean playing = false;
	private float clock = 0f;
	private float untilMote = 0f;
	private boolean fired = false;
	private boolean shook = false;
	private boolean revealed = false;
	private int[] sources = new int[0];
	private float[] pond = { 0f, 0f };
	private float[] target = { 0f, 0f };
	private RitualShot.Pan panned = RitualShot.Pan.KEEP;
	private RitualShot.HeroWatch hero = new RitualShot.HeroWatch();
	//Holds the shot back while a window is open (the hero is reading), so it plays only once the player is looking.
	private RitualShot.Gate gate = new RitualShot.Gate();

	//A rebuilt scene shows what the pool says: lit for good once the ritual has run. Asked by the altar's tiles and by this.
	static void syncAltar() {
		PoolState pool = DrownedShrine.pool();
		MotherView.publishAltarLit( pool != null && pool.altarLit );
	}

	RitualVisual() {
		syncAltar();
		//a scene that ends mid-shot leaves the stands as the pool says: dark
		MotherView.publishRitualPlaying( false );
		MotherView.publishStandDims( new int[0], new float[0] );
		seen = MotherView.ritualSeq();
		float[] centre = RitualArt.gatherPoint( altar, width );
		ball.point( centre[0], centre[1] );
		ball.radius( RitualShot.BALL_RADIUS_FULL );
		ball.alpha( 0f );
		rune.point( ( altar % width + 0.5f ) * RitualArt.TILE, ( altar / width + 0.5f ) * RitualArt.TILE );
		rune.radius( RUNE_RADIUS );
		rune.alpha( 0f );
		add( ball );
		add( rune );
	}

	//Called on the actor thread when she falls: hides the new scroll (if one was made) and rings the bell for the scene.
	static void begin( ItemSprite scroll, int litMask ) {
		hidden = scroll;
		if (scroll != null) scroll.alpha( 0f );
		MotherView.publishRitual( litMask );
	}

	@Override
	public void update() {
		super.update();
		if (MotherView.ritualSeq() != seen) {
			seen = MotherView.ritualSeq();
			start();
		}
		if (playing) step();
		boolean lit = MotherView.altarLit();
		rune.alpha( lit ? RUNE_BRIGHTNESS * RitualArt.runePulse( Game.timeTotal ) : 0f );
		//the lit rune's two frames swap each half breath: one cell redrawn
		int beat = lit ? RitualArt.beat( Game.timeTotal ) : 0;
		if (beat != MotherView.altarBeat()) {
			MotherView.publishAltarBeat( beat );
			GameScene.updateMap( altar );
		}
	}

	private void start() {
		playing = true;
		fired = false;
		shook = false;
		revealed = false;
		hero = new RitualShot.HeroWatch();
		gate = new RitualShot.Gate();
		panned = RitualShot.Pan.KEEP;
		clock = 0f;
		untilMote = 0f;
		sources = RitualArt.sources( MotherView.ritualMask(), stands.length );
		pond = RitualShot.pondPoint( SanctuaryLayout.pondCentreCell( LAIR ), width );
		target = RitualArt.gatherPoint( altar, width );
		marker.x = pond[0];
		marker.y = pond[1];
		//the rune stays dark until the light has gathered
		MotherView.publishAltarLit( false );
		GameScene.updateMap( altar );
	}

	private void step() {
		if (!gate.advance( Game.elapsed, GameScene.showingWindow() )) return;
		clock += Game.elapsed;
		watchHero();
		if (!fired && RitualShot.beamsFired( clock )) fireBeams();
		if (!shook && RitualShot.shakeDue( clock )) {
			shook = true;
			PixelScene.shake( SHAKE_MAGNITUDE, SHAKE_TIME );
		}
		publishStands();
		moveBall();
		motes();
		followCamera();
		if (!revealed && RitualShot.scrollShown( clock )) reveal();
		if (RitualShot.over( clock )) finish();
	}

	//The hero acting (a step, or a new order) ends the camera's trip at once; the rest of the shot still plays.
	private void watchHero() {
		Hero player = Dungeon.hero;
		CharSprite sprite = player == null ? null : player.sprite;
		if (sprite == null) return;
		hero.observe( clock, sprite.x, sprite.y, player.curAction, sprite.isMoving );
	}

	//Every source stand fires a beam from its glow into the pond, all at once.
	private void fireBeams() {
		fired = true;
		for (int index : sources) {
			float[] origin = BrazierArt.spriteOrigin( stands[index], width );
			float[] from = BrazierArt.glowCentre( origin[0], origin[1] );
			add( new Beam.LightRay( new PointF( from[0], from[1] ), new PointF( pond[0], pond[1] ) ) );
		}
		Sample.INSTANCE.play( Assets.Sounds.CHARGEUP, 1f, 0.9f );
	}

	//How much light each source stand still shows, for the stands' sprites.
	private void publishStands() {
		int[] cells = new int[sources.length];
		float[] dims = new float[sources.length];
		float dim = RitualShot.standDim( clock );
		for (int i = 0; i < sources.length; i++) {
			cells[i] = stands[sources[i]];
			dims[i] = dim;
		}
		MotherView.publishStandDims( cells, dims );
	}

	private void moveBall() {
		float[] at = RitualShot.ballPoint( pond[0], pond[1], target[0], target[1], clock );
		marker.x = at[0];
		marker.y = at[1];
		ball.point( at[0], at[1] );
		ball.radius( RitualShot.ballRadius( clock ) );
		ball.alpha( BALL_BRIGHTNESS * RitualShot.ballGlow( clock ) );
	}

	//Light motes circle the swelling ball, then trail behind it on its way.
	private void motes() {
		boolean orbiting = fired && clock < RitualShot.TRAVEL_AT;
		if (!orbiting && !RitualShot.travelling( clock )) return;
		untilMote -= Game.elapsed;
		if (untilMote > 0f) return;
		untilMote = orbiting ? ORBIT_EVERY : RitualShot.TRAIL_EVERY;
		float[] at = orbiting ? RitualShot.orbitPoint( pond[0], pond[1], clock ) : new float[] { marker.x, marker.y };
		Emitter mote = GameScene.emitter();
		if (mote == null) return;
		mote.pos( at[0] - 2, at[1] - 2, 4, 4 );
		mote.burst( Speck.factory( Speck.LIGHT ), orbiting ? 1 : 2 );
	}

	//The camera follows the light (as the summon of a spirit hawk does) and goes back to the hero; with no hero sprite it stays put.
	private void followCamera() {
		Hero player = Dungeon.hero;
		if (player == null || player.sprite == null || Camera.main == null) return;
		RitualShot.Pan want = RitualShot.pan( clock, hero.acted() );
		if (want == panned || want == RitualShot.Pan.KEEP) return;
		if (want == RitualShot.Pan.BALL) {
			Camera.main.panFollow( marker, PAN_SPEED );
		} else if (Camera.main.followTarget() == marker) {
			Camera.main.panFollow( player.sprite, PAN_SPEED );
		}
		panned = want;
	}

	//The ball has arrived: it flares and becomes the scroll, which drops on the altar, and the rune lights.
	private void reveal() {
		revealed = true;
		new Flare( 8, 26 ).color( HOLY, true ).show( this, new PointF( target[0], target[1] ), 1.0f );
		ItemSprite scroll = hidden;
		hidden = null;
		if (scroll != null) {
			scroll.alpha( 1f );
			//picked up while hidden: the sprite was recycled (no heap), so there is nothing to drop
			if (RitualArt.canDrop( scroll.alive, scroll.heap != null && scroll.heap.sprite == scroll )) scroll.drop();
		}
		MotherView.publishAltarLit( true );
		GameScene.updateMap( altar );
		Sample.INSTANCE.play( Assets.Sounds.BEACON, 1f, 1.1f );
	}

	private void finish() {
		playing = false;
		MotherView.publishRitualPlaying( false );
		MotherView.publishStandDims( new int[0], new float[0] );
		ball.alpha( 0f );
		//a camera still on the ball when the shot ends comes back to the hero
		Hero player = Dungeon.hero;
		if (player != null && player.sprite != null && Camera.main != null && Camera.main.followTarget() == marker) {
			Camera.main.panFollow( player.sprite, PAN_SPEED );
		}
	}

	@Override
	public void destroy() {
		//a scroll still hidden when the scene goes (a reload mid-ritual) must not stay invisible
		ItemSprite scroll = hidden;
		hidden = null;
		if (scroll != null) scroll.alpha( 1f );
		MotherView.publishRitualPlaying( false );
		MotherView.publishStandDims( new int[0], new float[0] );
		super.destroy();
	}
}
