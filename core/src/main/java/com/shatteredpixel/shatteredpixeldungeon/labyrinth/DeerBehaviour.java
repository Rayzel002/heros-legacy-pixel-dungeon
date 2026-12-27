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
import com.watabou.noosa.Camera;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob;
import com.shatteredpixel.shatteredpixeldungeon.actors.blobs.Blob;
import com.shatteredpixel.shatteredpixeldungeon.actors.blobs.Fire;
import com.shatteredpixel.shatteredpixeldungeon.effects.Beam;
import com.shatteredpixel.shatteredpixeldungeon.effects.CellEmitter;
import com.shatteredpixel.shatteredpixeldungeon.effects.Speck;
import com.shatteredpixel.shatteredpixeldungeon.effects.TargetedCell;
import com.shatteredpixel.shatteredpixeldungeon.items.Heap;
import com.shatteredpixel.shatteredpixeldungeon.items.wands.WandOfBlastWave;
import com.shatteredpixel.shatteredpixeldungeon.levels.Level;
import com.shatteredpixel.shatteredpixeldungeon.mechanics.Ballistica;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.sprites.CharSprite;
import com.shatteredpixel.shatteredpixeldungeon.tiles.DungeonTilemap;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;
import com.watabou.noosa.audio.Sample;
import com.watabou.utils.Bundle;
import com.watabou.utils.PathFinder;
import com.watabou.utils.PointF;
import com.watabou.utils.Random;

import java.util.concurrent.atomic.AtomicInteger;

//The Sacred Deer's fight, phase one: the fawn mirrors. He holds his stand at the centre of the cavern and never walks (his walk mask
//allows no cell and every turn is spent here). His light is a 45 degree wedge, one of eight octants round him; each turn it moves one
//octant clockwise, the next octant is warned on the floor a turn ahead (GameScene.targetedCell, as Shattered's bosses warn), and every
//character on a lit cell of the octant that lands takes damage. His crystal fawns hunt the hero; where the hero kills one, a mirror is
//born (Mob.die, then fawnFell) facing him: it blocks the light and casts a shadow until his light lands on it, and then it goes back along
//the ray into him and the mirror shatters. He calls new fawns from a warned wall cell (the DwarfKing Summoning idiom, FawnCall) that the hero can body-block. Beside him a hero is thrust every other turn and pushed
//(WandOfBlastWave.throwChar, as ClashVerb does). Each turn runs one fixed step order (act). The pure parts are DeerRules, GazePlan,
//GazeRules, GazeClock, MirrorPlan, MirrorField and FawnCall (each unit-tested); this class only reads the level and plays the effects.
//Every cell that is hit was warned a turn earlier; a reload drops any warning or call in flight and keeps the mirrors.
public class DeerBehaviour implements BeastBehaviour {

	private static final int LAIR = DeerRules.LAIR;
	private static final String WAIT = "deer_thrust_wait";
	//Which log lines have been told in full this load (not saved)
	private static final int TOLD_WAKE = 1;
	private static final int TOLD_SELF = 8;
	private static final int TOLD_FELL = 32;
	private static final int TOLD_BORN = 64;
	private static final int TOLD_CALL = 128;
	//The lit cells that get a mote
	private static final int MOTE_EVERY = 3;
	//A walking hero is stopped when a warned cell is this near
	private static final int NEAR = 2;

	//Debug requests from the render thread, taken on the actor thread
	//True while the grace circle runs and he is awake: the fawns sleep (read by CrystalFawn on the actor thread)
	private static volatile boolean fawnsHeld = false;
	private static volatile boolean debugFreeze = false;
	private static final AtomicInteger debugSkips = new AtomicInteger();
	private static final AtomicInteger debugFawns = new AtomicInteger();
	private static final AtomicInteger debugMirrors = new AtomicInteger();
	private static final AtomicInteger debugCalls = new AtomicInteger();
	private static final AtomicInteger debugPhaseTwo = new AtomicInteger();
	private static final AtomicInteger debugBurns = new AtomicInteger();
	private static final AtomicInteger debugRefills = new AtomicInteger();

	private final GazeClock gaze = new GazeClock();
	private final MirrorField mirrors = new MirrorField();
	private final FawnCall call = new FawnCall();
	private final DeerGrove grove = new DeerGrove();
	private GazeArena arena;
	private boolean[] frozen;
	private int wait = DeerRules.THRUST_EVERY;
	private int told;
	//The beast this behaviour belongs to (set on his turns), for the effects a tap on a mirror or a fallen fawn sets off
	private SacredBeast self;
	private boolean synced;
	private int[] shownShadows;

	{
		//a new deer shows no shadows until he is awake and has worked them out
		DeerView.clear();
		fawnsHeld = false;
	}

	@Override
	public boolean act( SacredBeast beast ) {
		if (beast.asleep()) return false;
		beast.holdStand();
		self = beast;
		Hero hero = Dungeon.hero;
		if (hero == null || !hero.isAlive() || Dungeon.level == null) {
			beast.spendTurn( Actor.TICK );
			return true;
		}
		//a lair 4 saved on an older map has none of this: he only thrusts or stands (run sanctuary_reset to rebuild it)
		if (!currentMap()) return thrustOrStand( beast, hero );
		if (cancelIfStunned( beast )) return true;
		resyncOnce( beast, hero );
		fawnsHeld = DeerRules.fawnsHeld( gaze.graceLeft, true );
		takeDebugRequests( beast, hero );
		if (!debugFreeze) landGaze( beast, hero );
		//his grove runs even while the light is frozen for debugging
		grove.turn( beast, arena() );
		if (!debugFreeze) {
			fawnCallTurn( hero );
			warnGaze( beast, hero );
		}
		publishShadows();
		return thrustOrStand( beast, hero );
	}

	// ---- the named steps ----

	//A stunned deer cannot hold a warning: the octant is dropped and warned again when he wakes, landing the turn after.
	private boolean cancelIfStunned( SacredBeast beast ) {
		if (!beast.stunned()) return false;
		gaze.cancel();
		beast.spendTurn( Actor.TICK );
		return true;
	}

	//The first turn after a load or a rebuilt scene: his antlers glow, the mirror mobs are matched to the field (an older save's eight
	//fixed mirrors go, a mirror the field has and the level lacks comes back) and the fawns wake and hunt.
	private void resyncOnce( SacredBeast beast, Hero hero ) {
		if (synced) return;
		synced = true;
		shownShadows = null;
		if (beast.sprite instanceof SacredDeerSprite) ( (SacredDeerSprite) beast.sprite ).alert( true );
		reconcileMirrors();
		//a fight already past the grace circle (a reload) wakes them at once; otherwise they sleep until it ends
		if (DeerRules.fawnsHeld( gaze.graceLeft, true )) return;
		wakeFawns( hero );
	}

	private static void wakeFawns( Hero hero ) {
		for (Mob mob : Dungeon.level.mobs.toArray( new Mob[0] )) {
			if (mob instanceof CrystalFawn && mob.isAlive()) hunt( (CrystalFawn) mob, hero );
		}
	}

	static boolean fawnsHeld() {
		return fawnsHeld;
	}

	private static void hunt( CrystalFawn fawn, Hero hero ) {
		fawn.state = fawn.HUNTING;
		fawn.beckon( hero.pos );
	}

	private void reconcileMirrors() {
		Mob[] mobs = Dungeon.level.mobs.toArray( new Mob[0] );
		int[] cells = new int[mobs.length];
		int n = 0;
		for (Mob mob : mobs) if (mob instanceof Mirror) cells[n++] = mob.pos;
		MirrorField.Reconcile result = mirrors.reconcile( java.util.Arrays.copyOf( cells, n ) );
		boolean[] removed = new boolean[mobs.length];
		for (int stray : result.strays) {
			for (int i = 0; i < mobs.length; i++) {
				if (removed[i] || !( mobs[i] instanceof Mirror ) || mobs[i].pos != stray) continue;
				removed[i] = true;
				( (Mirror) mobs[i] ).shatter();
				break;
			}
		}
		for (int cell : result.missing) addMirrorMob( cell );
	}

	//The warned octant lands: every character on a cell that was warned and is still reached takes the damage (never a fawn or a
	//mirror). A mirror that was warned to reflect sends the light back into him
	//and shatters.
	private void landGaze( SacredBeast beast, Hero hero ) {
		if (!gaze.dueToLand( Actor.now() )) return;
		int octant = gaze.warnedOctant;
		int[] warned = gaze.cells.clone();
		//the first circle after he wakes is drawn but harmless
		boolean grace = gaze.takeGrace();
		GazeRules.Result result = GazeRules.land( gaze, mirrors, arena(), grace );
		if (DeerRules.fawnsWake( grace, gaze.graceLeft )) {
			fawnsHeld = false;
			wakeFawns( hero );
			GLog.w( Messages.get( this, "fawns_wake" ) );
		}
		showLanding( beast, octant, grace ? warned : result.hit, result.shattered );
		boolean heroHit = false;
		for (int cell : result.hit) {
			Char victim = Actor.findChar( cell );
			if (victim == null || victim == beast || victim instanceof Mirror || victim instanceof CrystalFawn) continue;
			if (victim.sprite != null) victim.sprite.flash();
			victim.damage( DeerRules.GAZE_DAMAGE, new DeerHits.DeerGaze() );
			heroHit |= victim == hero;
		}
		if (heroHit && hero.isAlive()) GLog.n( Messages.get( this, "gaze_hit" ) );
		for (int cell : result.shattered) removeMirrorMob( cell );
		if (result.deerHits > 0 && Dungeon.level.heroFOV[beast.pos]) {
			Camera.main.shake( 3f, 0.3f );
			CellEmitter.get( beast.pos ).burst( Speck.factory( Speck.LIGHT ), 12 );
		}
		for (int i = 0; i < result.deerHits && beast.isAlive(); i++) {
			if (beast.sprite != null) beast.sprite.flash();
			beast.damage( DeerRules.REFLECT_DAMAGE, new DeerHits.DeerReflect() );
		}
		if (result.shattered.length > 0) teach( TOLD_SELF, "self_hit" );
	}

	//Release frame, a ray from each antler tip toward the far wall on the octant's centre line, the light going back from each mirror that
	//reflected (Beam.LightRay, as WandOfPrismaticLight shows its bounces), and a few motes.
	private void showLanding( SacredBeast beast, int octant, int[] cells, int[] reflected ) {
		if (!( beast.sprite instanceof SacredDeerSprite )) return;
		SacredDeerSprite sprite = (SacredDeerSprite) beast.sprite;
		Level level = Dungeon.level;
		sprite.fire();
		boolean seen = level.heroFOV[beast.pos];
		for (int cell : cells) seen |= cell != beast.pos && level.heroFOV[cell];
		if (!seen || sprite.parent == null) return;
		GazeArena arena = arena();
		int end = GazePlan.farCell( beast.pos, octant, level.width(), level.height(), arena.inRoom );
		Sample.INSTANCE.play( Assets.Sounds.RAY );
		for (int i = 0; i < SacredDeerSprite.tipCount(); i++) {
			sprite.parent.add( new DeerHits.DeerRay( sprite.tipWorld( i ), DungeonTilemap.raisedTileCenterToWorld( end ) ) );
		}
		for (int mirror : reflected) {
			PointF at = DungeonTilemap.raisedTileCenterToWorld( mirror );
			sprite.parent.add( new Beam.LightRay( at, DungeonTilemap.raisedTileCenterToWorld( beast.pos ) ) );
		}
		for (int i = 0; i < cells.length; i += MOTE_EVERY) {
			if (cells[i] != beast.pos && level.heroFOV[cells[i]]) CellEmitter.get( cells[i] ).burst( Speck.factory( Speck.LIGHT ), 1 );
		}
	}

	//His call for new fawns (FawnCall): a fawn steps out of a glowing wall cell, unless a body stands on it.
	private void fawnCallTurn( Hero hero ) {
		//his light comes first: no call while the grace circle runs
		if (!DeerRules.callTicks( gaze.graceLeft )) return;
		boolean pending = call.pending();
		int alive = fawnCount();
		boolean occupied = pending && Actor.findChar( call.pendingCell() ) != null;
		boolean mayCall = !pending && alive < DeerRules.MAX_FAWNS && call.clock() >= DeerRules.callTurns( grove.shifted() ) - 1;
		int[] candidates = mayCall ? FawnCall.candidates( arena(), occupiedCells() ) : new int[0];
		FawnCall.Outcome outcome = call.turn( alive, occupied, candidates, Random.Int( Integer.MAX_VALUE ), DeerRules.callTurns( grove.shifted() ) );
		switch (outcome.kind) {
			case WARN:
				if (Dungeon.level.heroFOV[outcome.cell]) {
					TargetedCell glow = GameScene.targetedCell( outcome.cell, DeerRules.FAWN_WARN_TURNS );
					if (glow != null) glow.hardlight( DeerRules.FAWN_CALL_COLOR );
				}
				teach( TOLD_CALL, "fawn_call" );
				break;
			case SPAWN:
				spawnFawn( outcome.cell, hero );
				break;
			case BLOCKED:
				if (outcome.cell == hero.pos) GLog.i( Messages.get( this, "fawn_blocked" ) );
				break;
			default:
				break;
		}
	}

	//A fawn steps out of the cell (DwarfKing.Summoning: the mob is placed, added to the scene, and hunts at once).
	private void spawnFawn( int cell, Hero hero ) {
		if (Actor.findChar( cell ) != null) return;
		CrystalFawn fawn = new CrystalFawn();
		fawn.pos = cell;
		fawn.maxLvl = -2;
		GameScene.add( fawn );
		Dungeon.level.occupyCell( fawn );
		hunt( fawn, hero );
		if (Dungeon.level.heroFOV[cell]) CellEmitter.get( cell ).burst( Speck.factory( Speck.LIGHT ), 6 );
	}

	//The next octant is warned with the mirrors as they are now: its cells glow on the floor for one turn. The hero's walk stops when
	//his cell is warned, or when he is walking and a warned cell is within two.
	private void warnGaze( SacredBeast beast, Hero hero ) {
		Level level = Dungeon.level;
		if (!gaze.started()) gaze.start( GazePlan.startOctant( beast.pos, hero.pos, level.width() ) );
		if (!GazeRules.warn( gaze, mirrors, arena(), Actor.now() )) return;
		boolean onHero = false, near = false;
		for (int cell : gaze.cells) {
			onHero |= cell == hero.pos;
			near |= level.distance( cell, hero.pos ) <= NEAR;
			if (!level.heroFOV[cell]) continue;
			TargetedCell glow = GameScene.targetedCell( cell, DeerRules.GAZE_LEAD );
			if (glow != null) glow.hardlight( DeerRules.GAZE_COLOR );
		}
		if (onHero || near && hero.curAction != null) hero.interrupt();
		teach( TOLD_WAKE, "wake" );
	}

	//The shadows are published for the picture, but only when they changed; each mirror mob is told which way it faces.
	private void publishShadows() {
		int[] now = GazeRules.shadowCells( arena(), mirrors );
		if (!java.util.Arrays.equals( now, shownShadows )) {
			shownShadows = now;
			DeerView.publishShadows( SanctuaryRules.branchOf( LAIR ), now );
		}
		for (Mob mob : Dungeon.level.mobs.toArray( new Mob[0] )) {
			if (!( mob instanceof Mirror )) continue;
			boolean lit = GazeRules.facingLit( arena(), mirrors, mob.pos );
			if (( (Mirror) mob ).lit() != lit) ( (Mirror) mob ).setLit( lit );
		}
	}

	//A hero he sees beside him is thrust every other turn (the ordinary melee: false hands the turn to Mob, whose walk mask holds no
	//step); otherwise he stands.
	private boolean thrustOrStand( SacredBeast beast, Hero hero ) {
		Level level = Dungeon.level;
		boolean visible = level.heroFOV[beast.pos] && hero.invisible <= 0;
		boolean adjacent = level.adjacent( beast.pos, hero.pos );
		boolean thrust = DeerRules.choose( visible, adjacent, wait, grove.scorched() ) == DeerRules.Turn.THRUST;
		wait = DeerRules.nextWait( thrust, wait );
		if (thrust) return false;
		beast.spendTurn( Actor.TICK );
		return true;
	}

	// ---- the thrust's push ----

	//The antler thrust throws the hero one tile away from him, into the fast part of the light.
	@Override
	public int attackProc( SacredBeast beast, Char enemy, int damage ) {
		Level level = Dungeon.level;
		if (enemy != Dungeon.hero || level == null) return damage;
		int to = ClashRules.safePushCell( ClashRules.pushCell( beast.pos, enemy.pos, level.width(), level.length() ), level.pit );
		if (to != -1 && enemy.isAlive()) {
			Ballistica path = new Ballistica( enemy.pos, to, Ballistica.MAGIC_BOLT );
			WandOfBlastWave.throwChar( enemy, path, DeerRules.THRUST_PUSH, false, false, DeerBehaviour.class );
		}
		return damage;
	}

	@Override
	public int defenseProc( SacredBeast beast, Char enemy, int damage ) {
		return damage;
	}

	// ---- the mirrors ----

	//A crystal fawn fell on this cell (called from CrystalFawn.die, after Mob.die took it off the cell): its hide still holds his light,
	//so a mirror is born there when the cell is valid and the cap allows; otherwise it shatters. Nothing happens while he sleeps or is dead.
	static void fawnFell( int cell ) {
		SacredBeast deer = deer();
		if (deer == null || deer.asleep() || !deer.isAlive()) return;
		deer.deerBehaviour().fawnDied( deer, cell );
	}

	private void fawnDied( SacredBeast beast, int cell ) {
		self = beast;
		if (!currentMap()) return;
		teach( TOLD_FELL, "fawn_fell", false );
		if (!MirrorPlan.validBirth( arena(), occupiedCells(), cell ) || !mirrors.born( cell )) {
			if (Dungeon.level.heroFOV[cell]) GLog.i( Messages.get( this, "no_mirror" ) );
			return;
		}
		addMirrorMob( cell );
		teach( TOLD_BORN, "mirror_born" );
		publishShadows();
	}

	//A Mirror mob stands on the cell (DwarfKing.Summoning: placed, added to the scene, the cell occupied).
	private void addMirrorMob( int cell ) {
		Mirror mirror = new Mirror();
		mirror.pos = cell;
		GameScene.add( mirror );
		Dungeon.level.occupyCell( mirror );
		mirror.setLit( GazeRules.facingLit( arena(), mirrors, cell ) );
	}

	private static void removeMirrorMob( int cell ) {
		for (Mob mob : Dungeon.level.mobs.toArray( new Mob[0] )) {
			if (mob instanceof Mirror && mob.pos == cell) {
				( (Mirror) mob ).shatter();
				return;
			}
		}
	}

	private static int fawnCount() {
		int found = 0;
		for (Mob mob : Dungeon.level.mobs) if (mob instanceof CrystalFawn && mob.isAlive()) found++;
		return found;
	}

	//Cells holding a character (the hero, a fawn, a mirror) or a heap.
	private static boolean[] occupiedCells() {
		Level level = Dungeon.level;
		boolean[] occupied = new boolean[level.length()];
		for (Char ch : Actor.chars()) if (ch.pos >= 0 && ch.pos < occupied.length) occupied[ch.pos] = true;
		for (Heap heap : level.heaps.valueList()) if (heap.pos >= 0 && heap.pos < occupied.length) occupied[heap.pos] = true;
		return occupied;
	}

	private GazeArena arena() {
		Level level = Dungeon.level;
		if (arena == null || arena.width * arena.height != level.length()) {
			arena = new GazeArena( SanctuaryLayout.beastCell( LAIR ), level.width(), level.height(), level.solid,
					SanctuaryLayout.gazeRoom( LAIR ), SanctuaryLayout.keepClear( LAIR ) );
		}
		return arena;
	}

	private static boolean currentMap() {
		Level level = Dungeon.level;
		return level.width() == SanctuaryLayout.lairWidth( LAIR ) && level.height() == SanctuaryLayout.lairHeight( LAIR );
	}

	//The sprite was rebuilt (a scene rebuild): an awake deer's antlers glow again.
	@Override
	public void updateSprite( SacredBeast beast ) {
		if (!beast.asleep() && beast.sprite instanceof SacredDeerSprite) ( (SacredDeerSprite) beast.sprite ).alert( true );
	}

	//One line in the log and a short word over the deer, the first time only (not saved).
	private void teach( int flag, String key ) {
		teach( flag, key, true );
	}

	private void teach( int flag, String key, boolean status ) {
		if (( told & flag ) != 0) return;
		told |= flag;
		GLog.w( Messages.get( this, key ) );
		if (status && self != null && self.sprite != null) self.sprite.showStatus( CharSprite.WARNING, Messages.get( this, key + "_status" ) );
	}

	//The deer on the current level, or null (called on the actor thread: a tap on a mirror, a fawn that fell).
	static SacredBeast deer() {
		if (Dungeon.level == null) return null;
		for (Mob mob : Dungeon.level.mobs) {
			if (mob instanceof SacredBeast && ( (SacredBeast) mob ).deerBehaviour() != null) return (SacredBeast) mob;
		}
		return null;
	}

	// ---- debug requests (taken on the actor thread) ----

	static boolean toggleFreeze() {
		debugFreeze = !debugFreeze;
		return debugFreeze;
	}

	static void requestSkip() {
		debugSkips.incrementAndGet();
	}

	static void requestFawn() {
		debugFawns.incrementAndGet();
	}

	static void requestMirror() {
		debugMirrors.incrementAndGet();
	}

	static void requestCallNow() {
		debugCalls.incrementAndGet();
	}

	static void requestPhaseTwo() {
		debugPhaseTwo.incrementAndGet();
	}

	static void requestBurnGrove() {
		debugBurns.incrementAndGet();
	}

	static void requestRefillAltar() {
		debugRefills.incrementAndGet();
	}

	private void takeDebugRequests( SacredBeast beast, Hero hero ) {
		while (debugPhaseTwo.get() > 0) {
			debugPhaseTwo.decrementAndGet();
			beast.HP = Math.min( beast.HP, DeerRules.PHASE_TWO_HP );
		}
		while (debugBurns.get() > 0) {
			debugBurns.decrementAndGet();
			GameScene.add( Blob.seed( beast.pos, 4, Fire.class ) );
		}
		while (debugRefills.get() > 0) {
			debugRefills.decrementAndGet();
			grove.refill();
		}
		while (debugSkips.get() > 0) {
			debugSkips.decrementAndGet();
			gaze.skip();
		}
		while (debugCalls.get() > 0) {
			debugCalls.decrementAndGet();
			call.full();
		}
		while (debugFawns.get() > 0) {
			debugFawns.decrementAndGet();
			int[] cells = FawnCall.candidates( arena(), occupiedCells() );
			if (cells.length > 0) spawnFawn( cells[Random.Int( cells.length )], hero );
		}
		while (debugMirrors.get() > 0) {
			debugMirrors.decrementAndGet();
			debugMirrorHere( hero );
		}
	}

	//A mirror on the first valid birth cell next to the hero.
	private void debugMirrorHere( Hero hero ) {
		boolean[] occupied = occupiedCells();
		for (int step : PathFinder.NEIGHBOURS8) {
			int cell = hero.pos + step;
			if (!MirrorPlan.validBirth( arena(), occupied, cell ) || !mirrors.born( cell )) continue;
			addMirrorMob( cell );
			publishShadows();
			GLog.i( Messages.get( DebugDeer.class, "mirror_made" ) );
			return;
		}
		GLog.i( Messages.get( DebugDeer.class, "mirror_none" ) );
	}

	// ---- the rest of the BeastBehaviour contract ----

	//When the deer falls his light goes out: no warning is left and the shadows are gone.
	@Override
	public void afterDamage( SacredBeast beast, int hpBefore, Object source ) {
		if (beast.HP > 0) return;
		gaze.cancel();
		DeerView.clear();
		fawnsHeld = false;
		shownShadows = null;
	}

	//He holds his stand: no cell is walkable for him, so neither hunting nor wandering can find a step.
	@Override
	public boolean[] walkMask( SacredBeast beast ) {
		int length = Dungeon.level.length();
		if (frozen == null || frozen.length != length) frozen = DeerRules.frozenMask( length );
		return frozen;
	}

	//Phase two: he is enraged (his boss bar bleeds) once he has shifted.
	@Override
	public boolean enraged( SacredBeast beast ) {
		return grove.shifted();
	}

	//The game clock was pulled back (Actor.fixTime): a warned octant moves with it (it is never kept across a save).
	void fixTime( float decrement ) {
		gaze.shiftTime( decrement );
	}

	@Override
	public void storeInBundle( Bundle bundle ) {
		gaze.storeInBundle( bundle );
		mirrors.storeInBundle( bundle );
		call.storeInBundle( bundle );
		grove.storeInBundle( bundle );
		bundle.put( WAIT, wait );
	}

	//A reload drops any warned octant and any call in flight (never fired unseen) but keeps which octant is next and the mirrors.
	@Override
	public void restoreFromBundle( Bundle bundle ) {
		gaze.restoreFromBundle( bundle );
		mirrors.restoreFromBundle( bundle );
		call.restoreFromBundle( bundle );
		grove.restoreFromBundle( bundle );
		wait = bundle.contains( WAIT ) ? Math.max( 0, Math.min( DeerRules.THRUST_EVERY, bundle.getInt( WAIT ) ) ) : DeerRules.THRUST_EVERY;
		synced = false;
		shownShadows = null;
		DeerView.clear();
	}
}
