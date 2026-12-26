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
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.BlobImmunity;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Roots;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob;
import com.shatteredpixel.shatteredpixeldungeon.effects.CellEmitter;
import com.shatteredpixel.shatteredpixeldungeon.effects.Flare;
import com.shatteredpixel.shatteredpixeldungeon.effects.Speck;
import com.shatteredpixel.shatteredpixeldungeon.effects.particles.ShadowParticle;
import com.shatteredpixel.shatteredpixeldungeon.items.Heap;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.items.artifacts.HolyTome;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.PotionOfPurity;
import com.shatteredpixel.shatteredpixeldungeon.items.scrolls.ScrollOfRemoveCurse;
import com.shatteredpixel.shatteredpixeldungeon.levels.Level;
import com.shatteredpixel.shatteredpixeldungeon.levels.Terrain;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.tiles.DungeonTilemap;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;
import com.watabou.noosa.Game;
import com.watabou.noosa.Gizmo;
import com.watabou.noosa.Group;
import com.watabou.noosa.particles.Emitter;
import com.watabou.utils.PointF;
import com.watabou.utils.Random;
import java.util.ArrayList;

//The glue for the Drowned Mother's pool (lair 1): the curse wisps, her remains and the picture refreshes. The rules
//are in PoolRules and PoolState; the lair keeps the state.
class DrownedShrine {

	private static final int MOTHER_LAIR = 1;
	//Light motes per cleansed cell.
	private static final int SPARKLES = 3;

	//The causeway of the level being played, or null outside the Mother's lair.
	static Causeway causeway() {
		return Dungeon.level instanceof LairLevel ? ( (LairLevel) Dungeon.level ).causeway() : null;
	}

	//The pool of the level being played, or null outside the Mother's lair.
	static PoolState pool() {
		return Dungeon.level instanceof LairLevel ? ( (LairLevel) Dungeon.level ).pool() : null;
	}

	//The curse wisps of cursed water and puddles: one quiet emitter per water cell and per cell a puddle may lie on, in
	//the level's visuals group, so the scene rebuilds them whenever it is made. Each one decides every frame whether
	//to run, so a cleansed cell goes quiet and a re-cursed one starts again.
	static class CurseWisps extends Emitter {

		//Six particles in ten are the big curse wisps, three the shadow wisps and one a bubble.
		private static final Emitter.Factory FACTORY = new Emitter.Factory() {
			@Override
			public void emit( Emitter emitter, int index, float x, float y ) {
				switch (PoolRules.wispKind( Random.Int( 10 ) )) {
					case PoolRules.WISP_CURSE:
						CurseWispParticle.FACTORY.emit( emitter, index, x, y );
						break;
					case PoolRules.WISP_SHADOW:
						ShadowParticle.CURSE.emit( emitter, index, x, y );
						break;
					default:
						Speck.factory( Speck.BUBBLE ).emit( emitter, index, x, y );
				}
			}
		};

		private final int cell;

		CurseWisps( int cell ) {
			this.cell = cell;
			PointF p = DungeonTilemap.tileToWorld( cell );
			pos( p.x, p.y, DungeonTilemap.SIZE, DungeonTilemap.SIZE );
			//kept alive while quiet, or it would die the first time it stops
			autoKill = false;
			pour( FACTORY, PoolRules.wispInterval( SanctuaryLayout.inArena( MOTHER_LAIR, cell ) ) );
			on = false;
		}

		@Override
		public void update() {
			Level level = Dungeon.level;
			PoolState pool = pool();
			boolean water = level != null && level.water[cell];
			//only published values are read here (MotherView): the render thread never searches the level's own collections
			on = pool != null && ( PoolRules.curseEmits( water, pool.cursed( cell, water ), level.heroFOV[cell] )
					|| level.heroFOV[cell] && ( MotherView.shownPuddle( cell ) || FadingCurse.flashing( cell ) ) );
			super.update();
		}
	}

	//The slow pulse of the curse: every frame it sets the alpha of the cursed water and puddle layers. Lives in the level's
	//visuals group beside the wisps, so it is rebuilt with the scene; the pulse time is not saved.
	static class CursePulse extends Gizmo {

		private float time;

		@Override
		public void update() {
			time += Game.elapsed;
			CursedWaterTilemap.pulse( time );
		}
	}

	//The pointer: motes pour from the lit stand, and three more on the straight line from the hero toward it, so the way is never
	//lost. Shown while she lives and the hero stands in her arena. Rebuilt with the scene; nothing of it is saved.
	static class Pointer extends Group {

		private static final int MOTES = 3;
		private static final float MOTE_INTERVAL = 0.5f;
		private static final float HEAD_INTERVAL = 0.25f;
		private static final float LOOK_EVERY = 0.25f;

		//emitters[0] is the lit stand, the rest follow the line from the hero
		private final Emitter[] emitters = new Emitter[1 + MOTES];
		private int heroCell = -1, litCell = -1;
		private boolean shown;
		//Whether she is awake, looked at a few times a second (the mobs are not searched every frame).
		private boolean phaseTwo;
		private float untilLook;

		Pointer() {
			for (int i = 0; i < emitters.length; i++) {
				emitters[i] = new Emitter();
				emitters[i].autoKill = false;
				emitters[i].on = false;
				add( emitters[i] );
			}
		}

		@Override
		public void update() {
			PoolState pool = pool();
			Hero hero = Dungeon.hero;
			untilLook -= Game.elapsed;
			if (untilLook <= 0f) {
				untilLook = LOOK_EVERY;
				phaseTwo = MotherView.awake();
			}
			int lit = pool == null || hero == null ? -1 : pointerTarget( pool, hero );
			boolean show = lit >= 0 && hero != null && motherAlive( pool ) && SanctuaryLayout.inArena( MOTHER_LAIR, hero.pos );
			if (!show) {
				if (shown) hideAll();
			} else if (!shown || hero.pos != heroCell || lit != litCell) {
				heroCell = hero.pos;
				litCell = lit;
				shown = true;
				point( hero.pos, lit );
			}
			super.update();
		}

		//Phase one: the lit stand. Phase two: the nearest unlit brazier (none once all are lit).
		private int pointerTarget( PoolState pool, Hero hero ) {
			if (!phaseTwo) return pool.litCell( MOTHER_LAIR );
			int[] stands = SanctuaryLayout.lightSpots( MOTHER_LAIR );
			int next = PurifyRules.nextBrazier( hero.pos, stands, pool.braziersLit, Dungeon.level.width() );
			return next < 0 ? -1 : stands[next];
		}

		private void hideAll() {
			shown = false;
			for (Emitter emitter : emitters) emitter.on = false;
		}

		private void point( int from, int to ) {
			pourAt( emitters[0], to, HEAD_INTERVAL );
			int[] cells = PoolRules.pointer( from, to, Dungeon.level.width(), MOTES );
			for (int i = 0; i < MOTES; i++) {
				if (i < cells.length && cells[i] != to) {
					pourAt( emitters[1 + i], cells[i], MOTE_INTERVAL );
				} else {
					emitters[1 + i].on = false;
				}
			}
		}

		private void pourAt( Emitter emitter, int cell, float interval ) {
			PointF p = DungeonTilemap.tileToWorld( cell );
			emitter.pos( p.x, p.y, DungeonTilemap.SIZE, DungeonTilemap.SIZE );
			emitter.pour( Speck.factory( Speck.LIGHT ), interval );
		}
	}

	//She is awake (phase two).
	static boolean inPhaseTwo() {
		SacredBeast mother = mother();
		MotherBehaviour behaviour = mother == null ? null : mother.motherBehaviour();
		return behaviour != null && behaviour.awake();
	}

	//The light has moved to this cell: a burst of light marks it.
	static void lightUp( int cell ) {
		if (cell >= 0 && Dungeon.level.heroFOV[cell]) CellEmitter.get( cell ).burst( Speck.factory( Speck.LIGHT ), SPARKLES );
	}

	//Adds one wisp emitter to every water cell of the Mother's lair and every cell a puddle may lie on.
	static void addWisps( Group visuals, boolean[] water ) {
		for (int cell = 0; cell < water.length; cell++) {
			if (water[cell]) visuals.add( new CurseWisps( cell ) );
		}
		for (int cell : SanctuaryLayout.puddleCells( MOTHER_LAIR )) visuals.add( new CurseWisps( cell ) );
		visuals.add( new CursePulse() );
	}

	//Once per turn: after the Mother falls it lays her remains where she lay, and while she lives it watches for a sacred
	//Purity drunk with her mouth on the hero. It acts before the mobs do, so the strike lands before her next bite.
	static class Ticker extends Actor {

		{
			actPriority = BLOB_PRIO;
		}

		//The game clock is pulled back on every save: the nave's shown stretch moves with it.
		@Override
		public void fixTime( float decrement ) {
			super.fixTime( decrement );
			MotherView.shiftReveal( decrement );
		}

		//What the hero looked like at the last tick (not saved; -1 bottles = not looked yet).
		private int bottles = -1;
		private boolean immune;
		private float immunity;
		private boolean latched;
		private ArrayList<Integer> holders = new ArrayList<>();
		private boolean toldPray;
		@Override
		protected boolean act() {
			PoolState pool = pool();
			if (pool != null) {
				layRemains( pool );
				watchPurity();
				if (inPhaseTwo() && mother() != null) Purification.placeBraziers();
				if (Purification.prayerTick( pool, Dungeon.hero, mother() ) && !toldPray) {
					toldPray = true;
					GLog.i( Messages.get( Purification.class, "pray" ) );
				}
			}
			spend( TICK );
			return true;
		}

		//A Purity drunk while latched (at the last look or now) strikes her, and burns every lamprey that held the hero then
		//(LampreyCounters); any other drink is the ordinary one.
		private void watchPurity() {
			Hero hero = Dungeon.hero;
			SacredBeast mother = mother();
			if (hero == null || !hero.isAlive()) {
				bottles = -1;
				latched = false;
				holders = new ArrayList<>();
				return;
			}
			int count = purityCount( hero );
			BlobImmunity buff = hero.buff( BlobImmunity.class );
			boolean immuneNow = buff != null;
			float immunityNow = buff == null ? 0f : buff.cooldown();
			boolean heldNow = mother != null && HoldVerb.heldBy( mother ) == hero;
			ArrayList<Integer> holdersNow = LampreyCounters.holderIds( hero );
			if (bottles >= 0 && MotherRules.drankPurity( bottles, count, immune, immunity, immuneNow, immunityNow )) {
				if (mother != null && ( latched || heldNow )) purityStrike( mother );
				LampreyCounters.drunk( holders, holdersNow );
			}
			bottles = count;
			immune = immuneNow;
			immunity = immunityNow;
			latched = heldNow;
			holders = holdersNow;
		}
	}

	//How many sacred Purity bottles the hero carries.
	private static int purityCount( Hero hero ) {
		int count = 0;
		for (PotionOfPurity potion : hero.belongings.getAllItems( PotionOfPurity.class )) count += potion.quantity();
		return count;
	}

	//The living Drowned Mother of this level, or null.
	static SacredBeast mother() {
		for (Mob mob : Dungeon.level.mobs) {
			if (mob instanceof SacredBeast && mob.isAlive() && ( (SacredBeast) mob ).kind() == BeastKind.DROWNED_MOTHER) {
				return (SacredBeast) mob;
			}
		}
		return null;
	}

	//The Purity burns her: half her maximum health (never her last point) and her hold on the hero breaks.
	static void purityStrike( SacredBeast mother ) {
		int damage = MotherRules.purityDamage( mother.HP, mother.HT );
		HoldVerb.releaseAllBy( mother );
		Buff.detach( mother, Submerged.class );
		if (damage > 0) mother.damage( damage, new PurityBurn() );
		if (mother.sprite != null) new Flare( 6, 32 ).color( 0xFFFFCC, true ).show( mother.sprite, 2f );
		CellEmitter.get( mother.pos ).burst( ShadowParticle.UP, 12 );
		GLog.p( Messages.get( DrownedShrine.class, "purity_strike" ) );
	}

	//Debug: she is struck down to half her health and wakes at once.
	static void wakeMother() {
		SacredBeast mother = mother();
		MotherBehaviour behaviour = mother == null ? null : mother.motherBehaviour();
		if (behaviour == null || behaviour.awake()) return;
		mother.HP = Math.min( mother.HP, MotherRules.phaseTwoHp( mother.HT ) );
		behaviour.wake( mother );
	}

	//Debug: the lit seal breaks at once (die(), as a third blow would).
	static void breakSeal() {
		for (Mob mob : Dungeon.level.mobs.toArray( new Mob[0] )) {
			if (mob instanceof MotherSeal && ( (MotherSeal) mob ).lit()) {
				mob.die( null );
				return;
			}
		}
	}

	//The damage source of the Purity's burn.
	private static class PurityBurn {
	}

	//The remains lie where she fell, once she is gone from the level (and again after a reload).
	private static void layRemains( PoolState pool ) {
		if (pool.downCell < 0 || Labyrinth.start.saintFreed) return;
		boolean present = false;
		for (Mob mob : Dungeon.level.mobs) {
			if (mob instanceof SacredBeast) return;
			present |= mob instanceof CursedRemains;
		}
		//a scroll that was read early or crumbled when the hero left the lair is given again
		int missing = PoolRules.scrollsMissing( removeCurseHeld( Dungeon.level ) );
		if (PoolRules.needsSpareScroll( present, Labyrinth.start.saintFreed, missing == 0 )) {
			land( Dungeon.level.drop( removeCurse( missing ), SanctuaryLayout.altarCell( MOTHER_LAIR ) ) );
		}
		if (present || Actor.findChar( pool.downCell ) != null) return;
		CursedRemains remains = new CursedRemains();
		remains.pos = pool.downCell;
		GameScene.add( remains );
	}

	//Sanctuary.onMobDeath: the Mother falls. The ending ritual: the stands' light goes out and gathers over the altar as the Remove
	//Curse for her body (RitualVisual shows it; the scroll and the lit rune are final from this moment); the Tome waits for the
	//saint to be freed (openNiche).
	static void onMotherDeath( Mob mother ) {
		PoolState pool = pool();
		if (pool == null) return;
		Level level = Dungeon.level;
		pool.downCell = mother.pos;
		CurseMiasma.disarm( level );
		int missing = PoolRules.ritualScrolls( pool.altarLit, removeCurseHeld( level ) );
		Heap scroll = missing > 0 ? level.drop( removeCurse( missing ), SanctuaryLayout.altarCell( MOTHER_LAIR ) ) : null;
		if (!pool.altarLit) {
			pool.altarLit = true;
			RitualVisual.begin( scroll == null ? null : scroll.sprite, pool.braziersLit );
		}
		clearPuddles();
		refreshGrip();
		PriestStory.onMotherDeath();
	}

	private static void land( Heap heap ) {
		if (heap != null && heap.sprite != null) heap.sprite.drop();
	}

	private static boolean holdsTome() {
		return Dungeon.hero != null && Dungeon.hero.belongings.getItem( HolyTome.class ) != null;
	}

	//How many Remove Curse scrolls the hero carries and lie on the floor of this level.
	private static int removeCurseHeld( Level level ) {
		int count = 0;
		if (Dungeon.hero != null) {
			for (ScrollOfRemoveCurse scroll : Dungeon.hero.belongings.getAllItems( ScrollOfRemoveCurse.class )) count += scroll.quantity();
		}
		for (Heap heap : level.heaps.valueList()) {
			for (Item item : heap.items) {
				if (item instanceof ScrollOfRemoveCurse) count += item.quantity();
			}
		}
		return count;
	}

	//A stack of this many Remove Curse scrolls.
	static Item removeCurse( int count ) {
		Item scrolls = StartItems.make( "ScrollOfRemoveCurse" );
		scrolls.quantity( Math.max( 1, count ) );
		return scrolls;
	}

	//Labyrinth.onPickUp: the first sacred Purity taken in the Mother's lair says what the bottle can do.
	static void onPickUp( Item item ) {
		if (item instanceof PotionOfPurity && Dungeon.level instanceof LairLevel) {
			( (LairLevel) Dungeon.level ).tellPurity();
		}
	}

	//The saint is free: the whole pool stays clean from now on.
	static void purify() {
		PoolState pool = pool();
		if (pool == null) return;
		pool.purifyAll();
		CurseMiasma.disarm( Dungeon.level );
		show( waterCells( Dungeon.level, false ) );
		openNiche( ClassPathRules.dropsTome( Labyrinth.start.kitGranted, MOTHER_LAIR ) );
		PriestStory.onSaintFreed();
	}

	//The saint is free: the sealed cell behind the altar opens, and the chest in the niche holds the Holy Tome when it is
	//owed (once per character, and never to one who already carries it). Does nothing when the niche is already open.
	static void openNiche( boolean withTome ) {
		PoolState pool = pool();
		Level level = Dungeon.level;
		int sealed = SanctuaryLayout.sealedCell( MOTHER_LAIR );
		if (pool == null || sealed < 0 || !PoolRules.opensNiche( pool.purified, level.map[sealed] == Terrain.WALL )) return;
		Level.set( sealed, Terrain.DOOR );
		GameScene.updateMap( sealed );
		Dungeon.observe();
		if (level.heroFOV[sealed]) CellEmitter.get( sealed ).burst( Speck.factory( Speck.LIGHT ), SPARKLES * 2 );
		GLog.p( Messages.get( DrownedShrine.class, "niche_opens" ) );
		if (!withTome || holdsTome() || Labyrinth.start.tomeGiven) return;
		Item tome = StartItems.make( "HolyTome" );
		tome.identify();
		Heap chest = level.drop( tome, SanctuaryLayout.chestCell( MOTHER_LAIR ) );
		if (chest == null) return;
		chest.type = Heap.Type.CHEST;
		Labyrinth.start.tomeGiven = true;
		if (chest.sprite != null) chest.sprite.view( chest );
	}

	//A lair saved after the saint was freed but before the niche existed: the wall is opened quietly on load (the
	//level passed in is the one being restored, not yet the current one).
	static void unsealIfPurified( Level level, PoolState pool ) {
		int sealed = SanctuaryLayout.sealedCell( MOTHER_LAIR );
		if (sealed >= 0 && PoolRules.opensNiche( pool.purified, level.map[sealed] == Terrain.WALL )) {
			Level.set( sealed, Terrain.DOOR, level );
		}
	}

	//Debug: every water cell of her room runs clean.
	static void cleanseAll() {
		PoolState pool = pool();
		if (pool == null) return;
		int[] cells = waterCells( Dungeon.level, true );
		pool.cleanse( cells );
		show( cells );
		Dungeon.observe();
	}

	//Every water cell of the level, or only those of her room, lowest first.
	private static int[] waterCells( Level level, boolean beastRoomOnly ) {
		int[] cells = new int[level.length()];
		int n = 0;
		for (int c = 0; c < cells.length; c++) {
			if (level.water[c] && ( !beastRoomOnly || SanctuaryLayout.inBeastRoom( MOTHER_LAIR, c ) )) cells[n++] = c;
		}
		return java.util.Arrays.copyOf( cells, n );
	}

	//The Mother still stands: her curse holds the water and the puddles.
	private static boolean motherAlive( PoolState pool ) {
		return pool.downCell < 0;
	}

	//True when this cell is black water of her room that grips whoever wades in.
	static boolean grips( PoolState pool, Level level, int cell ) {
		boolean water = level.water[cell];
		return PoolRules.grips( SanctuaryLayout.inBeastRoom( MOTHER_LAIR, cell ), water, pool.cursed( cell, water ),
				motherAlive( pool ) );
	}

	//Hero.move (through LairLevel.onHeroMoved): wading into her black water, or the nave's off the causeway, grips the hero.
	static void onHeroMoved( Hero hero ) {
		PoolState pool = pool();
		if (pool == null) return;
		Causeway causeway = causeway();
		boolean naveWater = causeway != null && Dungeon.level.water[hero.pos] && causeway.isNaveCurse( MOTHER_LAIR, hero.pos );
		if (naveWater || grips( pool, Dungeon.level, hero.pos )) grip( hero.pos );
		layFirstCurse( pool, hero );
	}

	//One stretch of the causeway shows itself: each of its cells shows the dim magic circle (NaveLight draws it from what is
	//published here) for a few turns and sparkles once.
	static void showStretch( int stretch ) {
		Causeway causeway = causeway();
		if (causeway == null) return;
		int[] cells = causeway.stretchCells( stretch );
		MotherView.publishReveal( cells, NaveArt.revealEnd( Actor.now() ) );
		for (int cell : cells) CellEmitter.get( cell ).burst( Speck.factory( Speck.LIGHT ), 2 );
	}

	//The black water or a puddle grips the hero standing on this cell: rooted a moment and drained. Nobody else is
	//gripped.
	static void grip( int cell ) {
		grip( cell, Random.IntRange( PoolRules.GRIP_DRAIN_MIN, PoolRules.GRIP_DRAIN_MAX ) );
	}

	//A hidden curse tile of her room grips for its own, smaller drain.
	static void gripPuddle( int cell ) {
		grip( cell, PoolRules.PUDDLE_DRAIN );
	}

	private static void grip( int cell, int drain ) {
		Hero hero = Dungeon.hero;
		PoolState pool = pool();
		if (pool == null || hero == null || hero.pos != cell || !motherAlive( pool ) || heldByMother( hero )) return;
		Buff.prolong( hero, Roots.class, PoolRules.GRIP_ROOT_TURNS );
		HoldVerb.refreshRooted( hero );
		CellEmitter.get( cell ).burst( ShadowParticle.CURSE, 6 );
		GLog.n( Messages.get( DrownedShrine.class, "grip" ) );
		hero.damage( drain, new Grip() );
	}

	//The Mother's own hold drags the hero into her water; the water's grip must not root them a second time.
	private static boolean heldByMother( Hero hero ) {
		Held held = HoldVerb.holdOn( hero );
		return held != null && held.holder() instanceof SacredBeast;
	}

	//The damage source of the grip.
	private static class Grip implements Hero.Doom {

		@Override
		public void onDeath() {
			Dungeon.fail( this );
			GLog.n( Messages.get( this, "ondeath" ) );
		}
	}

	// ---- the cursed puddles ----

	//The puddles now on the level, by cell.
	private static boolean[] puddles( Level level ) {
		boolean[] lit = new boolean[level.length()];
		for (int cell : SanctuaryLayout.puddleCells( MOTHER_LAIR )) lit[cell] = level.traps.get( cell ) instanceof CursedPuddle;
		return lit;
	}

	private static boolean[] puddleCandidates( Level level ) {
		boolean[] open = new boolean[level.length()];
		for (int cell : SanctuaryLayout.puddleCells( MOTHER_LAIR )) open[cell] = true;
		return open;
	}

	//All the dry floor of her room (not only where puddles may fall): the hero's way to the light runs over it.
	static boolean[] puddleFloor( Level level ) {
		boolean[] floor = new boolean[level.length()];
		for (int c = 0; c < floor.length; c++) {
			int terrain = level.map[c];
			//never a room prop (statue, candle)
			floor[c] = SanctuaryLayout.pickableFloor( MOTHER_LAIR, c, ( Terrain.flags[terrain] & Terrain.SOLID ) != 0,
					terrain == Terrain.WATER );
		}
		//a seal still standing blocks the hero, so the safe route never runs through its stand
		PoolState pool = pool();
		if (pool != null) {
			for (int stand : CageRules.blockingStands( SanctuaryLayout.lightSpots( MOTHER_LAIR ), pool.lightIndex )) floor[stand] = false;
		}
		return floor;
	}

	//A lair saved on an older room map: every arena cell whose water and stone disagree with the layout is redrawn from
	//it (puddles over drained cells go with them). level is the one being restored, not yet the current one.
	//Returns true when a statue cell was skipped because a char or a heap is on it (stamped on a later load).
	static boolean restampRoom( Level level, boolean wipePuddles ) {
		//puddles of an earlier build go first (only on a truly old map: a retry keeps the laid set), wherever they lie; the first step
		//into her room lays the hidden set
		for (int cell = 0; wipePuddles && cell < level.length(); cell++) {
			if (level.traps.get( cell ) instanceof CursedPuddle) {
				level.traps.remove( cell );
				Level.set( cell, Terrain.EMPTY, level );
			}
		}
		boolean[] occupied = new boolean[level.length()];
		for (Mob mob : level.mobs) if (mob.pos >= 0 && mob.pos < occupied.length) occupied[mob.pos] = true;
		for (Heap heap : level.heaps.valueList()) if (heap.pos >= 0 && heap.pos < occupied.length) occupied[heap.pos] = true;
		if (Dungeon.hero != null && Dungeon.hero.pos >= 0 && Dungeon.hero.pos < occupied.length) occupied[Dungeon.hero.pos] = true;
		for (int cell : SanctuaryLayout.restampCells( MOTHER_LAIR, level.map, occupied )) {
			level.traps.remove( cell );
			Level.set( cell, SanctuaryLayout.lairTiles( MOTHER_LAIR )[cell], level );
		}
		return SanctuaryLayout.restampSkipped( MOTHER_LAIR, level.map, occupied );
	}

	//Every puddle dries up (she has woken, or she has fallen).
	static void clearPuddles() {
		Level level = Dungeon.level;
		setPuddles( level, new boolean[level.length()] );
	}

	//Makes the puddles on the level match this layout: drying the ones that are gone, laying the new ones hidden (a secret trap with
	//no AVOID flag, so tap-walking cannot route round them).
	private static void setPuddles( Level level, boolean[] now ) {
		boolean[] before = puddles( level );
		for (int cell : SanctuaryLayout.puddleCells( MOTHER_LAIR )) {
			if (before[cell] && !now[cell]) {
				level.traps.remove( cell );
				Level.set( cell, Terrain.EMPTY, level );
				GameScene.updateMap( cell );
			} else if (!before[cell] && now[cell]) {
				Level.set( cell, Terrain.SECRET_TRAP, level );
				level.setTrap( new CursedPuddle().hide(), cell );
			}
		}
		publishPuddles( level );
	}

	//Tells the render thread which curse tiles have been found (MotherView). Called on the actor thread whenever they change.
	static void publishPuddles( Level level ) {
		if (level == null) return;
		boolean[] found = new boolean[level.length()];
		for (int cell : SanctuaryLayout.puddleCells( MOTHER_LAIR )) {
			found[cell] = level.traps.get( cell ) instanceof CursedPuddle && ( (CursedPuddle) level.traps.get( cell ) ).shown;
		}
		MotherView.publishShown( found );
	}

	//A new set of hidden curse tiles on the stone, from where the hero stands toward the lit stand, always leaving a dry way
	//through. The old set goes first. The tiles flash for a moment (a burst of light and a fading picture), then are invisible
	//until stepped on. Does nothing once she has fallen.
	static void layCurse() {
		PoolState pool = pool();
		Hero hero = Dungeon.hero;
		Level level = Dungeon.level;
		if (pool == null || hero == null || !motherAlive( pool )) return;
		int to = pool.litCell( MOTHER_LAIR );
		int approach = SanctuaryLayout.lockedDoorCell( MOTHER_LAIR ) - level.width();
		int from = SanctuaryLayout.inBeastRoom( MOTHER_LAIR, hero.pos ) ? hero.pos : approach;
		clearPuddles();
		boolean[] curse = PoolRules.curseTiles( puddleFloor( level ), puddleCandidates( level ), level.width(), from, to,
				PoolRules.curseFill( pool.cursesLaid ), new java.util.Random().nextLong() );
		setPuddles( level, curse );
		int set = pool.cursesLaid;
		pool.cursesLaid++;
		CageBeams.onCurseLaid( set );
		int[] cells = new int[level.length()];
		int n = 0;
		for (int c = 0; c < curse.length; c++) {
			if (curse[c]) {
				cells[n++] = c;
				CellEmitter.get( c ).burst( Speck.factory( Speck.LIGHT ), 2 );
			}
		}
		FadingCurse.flash( java.util.Arrays.copyOf( cells, n ), PoolRules.flashTurns( set ) );
		if (n > 0) GLog.w( Messages.get( DrownedShrine.class, set == 0 ? "curse_first" : "curse_flash" ) );
	}

	//The water cells of her pond (her room's water only), where she swims asleep.
	static boolean[] pondCells( Level level ) {
		boolean[] pond = new boolean[level.length()];
		for (int c = 0; c < pond.length; c++) pond[c] = level.water[c] && SanctuaryLayout.inBeastRoom( MOTHER_LAIR, c );
		return pond;
	}

	//The hero walked two steps into her room: the first set of hidden curse tiles is laid, once she has been
	//seen to sleep (not once she is awake, not again after a reload).
	private static void layFirstCurse( PoolState pool, Hero hero ) {
		if (pool.cursesLaid > 0 || !motherAlive( pool ) || !SanctuaryLayout.inArena( MOTHER_LAIR, hero.pos )
				|| !PoolRules.firstCurseReady( hero.pos, SanctuaryLayout.lockedDoorCell( MOTHER_LAIR ), Dungeon.level.width() )) {
			return;
		}
		SacredBeast mother = mother();
		MotherBehaviour behaviour = mother == null ? null : mother.motherBehaviour();
		if (behaviour == null || behaviour.awake()) return;
		layCurse();
	}

	//Redraws these cells at once and lets the ones in view sparkle.
	private static void show( int[] cells ) {
		for (int cell : cells) {
			GameScene.updateMap( cell );
			if (Dungeon.level.heroFOV[cell]) CellEmitter.get( cell ).burst( Speck.factory( Speck.LIGHT ), SPARKLES );
		}
		refreshGrip();
	}

	//The water's grip follows the curse: black water of her room is a hazard to walk through, clean water is not.
	static void refreshGrip() {
		if (Dungeon.level instanceof LairLevel) ( (LairLevel) Dungeon.level ).refreshGrip();
	}
}
