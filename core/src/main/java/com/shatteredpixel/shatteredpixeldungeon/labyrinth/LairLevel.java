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
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Blindness;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Shadows;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Gnoll;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Rat;
import com.shatteredpixel.shatteredpixeldungeon.levels.Level;
import com.shatteredpixel.shatteredpixeldungeon.levels.SewerLevel;
import com.shatteredpixel.shatteredpixeldungeon.levels.Terrain;
import com.shatteredpixel.shatteredpixeldungeon.levels.features.LevelTransition;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;
import com.watabou.noosa.Group;
import com.watabou.noosa.audio.Music;
import com.watabou.utils.Bundle;
import com.watabou.utils.Reflection;

//One lair of the Sanctuary: a small fixed floor with its beast and the creatures that descend from it.
//The lair is the branch (SanctuaryRules.lairOf). The fog of war is on. Lairs 1 to 5 use one template and differ
//in tileset and in who lives there; lair 0 is the stump grove (still "quarry" in code): a beetle room, a locked door that opens when the last
//beetle dies, and the Hornfather's round room of sap stumps.
public class LairLevel extends Level {

	private static final String LAIR = "lair";
	private static final String PILLAR_HINT = "pillar_hint";
	private static final String NAVE_HINT = "nave_hint";
	private static final String POOL_HINT = "pool_hint";
	private static final String PURITY_HINT = "purity_hint";
	private static final String DEER_HINT = "deer_hall_hint";
	private static final String FLAME_HINT = "deer_flame_hint";

	{
		color1 = 0x48763c;
		color2 = 0x59994a;
	}

	private int lair = SanctuaryRules.lairOf( Dungeon.depth, Dungeon.branch );
	//The pillar hint is told once, the first time the hero steps into the boss room.
	private boolean pillarHint;

	//The Drowned Mother's pool: which water is cleansed. Null in every other lair (and in a
	//lair 1 saved before the pool, whose map is another size).
	private PoolState pool;
	private DrownedShrine.Ticker ticker;
	//The Mother's lair tells each of these once: the nave, the pool in her room, the Purity.
	private boolean naveHint;
	private boolean poolHint;
	private boolean purityHint;
	//The deer's lair tells these once: the hall's first step, the first Liquid Flame taken.
	private boolean deerHint;
	private boolean flameHint;

	public int lair() {
		return lair;
	}

	PoolState pool() {
		return pool;
	}

	//The hidden causeway across the nave: null outside the Mother's lair (and in a lair saved on an older map).
	private Causeway causeway;

	Causeway causeway() {
		return causeway;
	}

	//The hero has arrived (not a game load): a new causeway is rolled, keeping off the brood where they swim now and the hero.
	void rollCauseway() {
		if (pool == null) return;
		boolean[] blocked = new boolean[length()];
		for (Mob mob : mobs) {
			if (mob instanceof BroodLamprey) blocked[mob.pos] = true;
		}
		if (Dungeon.hero != null && Dungeon.hero.pos >= 0 && Dungeon.hero.pos < blocked.length) blocked[Dungeon.hero.pos] = true;
		causeway = Causeway.roll( new java.util.Random(), blocked );
		java.util.Arrays.fill( stretchShown, false );
		//the nave breathes curse gas while she lives (MiasmaRules); this runs before the actors are gathered, so the blob is picked up
		if (MiasmaRules.armed( pool.downCell < 0, pool.purified )) CurseMiasma.arm( this, MiasmaRules.pickVents( causeway ) );
		else CurseMiasma.disarm( this );
		//the priest has one Purity for each arrival
		for (Mob mob : mobs) {
			if (mob instanceof ChurchPriest) ( (ChurchPriest) mob ).resetGift();
		}
	}

	//Called after the map is known: the pool and its look exist only when the saved or built map is the current one.
	private void setUpPool() {
		boolean current = lair == 1 && width() == SanctuaryLayout.lairWidth( lair ) && height() == SanctuaryLayout.lairHeight( lair );
		pool = current ? new PoolState( length() ) : null;
		//her room's look as CityBossLevel draws its arena (ground, terrain, walls over one atlas), plus the pond, curse and islands
		MotherRoomTiles.ensureLayers( customTiles, customTerrain, customWalls, current, width(), height() );
		//no fog in her room: the hero sees as far as in Tengu's arena, and the override below lights the whole room
		if (current) viewDistance = Math.max( viewDistance, MotherRules.ARENA_VIEW );
	}

	//The deer's cavern is seen whole, as the Mother's room is: from the door to his stand is farther than the default view.
	//Only a map of the current size (an older lair 4 is the old template).
	private void setUpDeerHall() {
		if (lair == DeerRules.LAIR && width() == SanctuaryLayout.lairWidth( lair ) && height() == SanctuaryLayout.lairHeight( lair )) {
			viewDistance = Math.max( viewDistance, DeerRules.ARENA_VIEW );
		}
	}

	static final String NAVE_TILES = "environment/labyrinth_nave_tiles.png";

	//Tilesets by lair: the stump grove, prison, caves, city, halls, sewers.
	@Override
	public String tilesTex() {
		if (GroveTiles.isGrove( lair )) return GroveTiles.TILES;
		switch (lair) {
			//the same prison tiles but with the floor of the nave's islands see-through (their cells are EMPTY_SP, nothing else is)
			case 1: return NAVE_TILES;
			case 2: return Assets.Environment.TILES_CAVES;
			case 3: return Assets.Environment.TILES_CITY;
			case 4: return Assets.Environment.TILES_HALLS;
			default: return Assets.Environment.TILES_SEWERS;
		}
	}

	@Override
	public String waterTex() {
		return lair == 0 || lair == 5 ? Assets.Environment.WATER_SEWERS : Assets.Environment.WATER_PRISON;
	}

	@Override
	public void playLevelMusic() {
		Music.INSTANCE.playTracks( SewerLevel.SEWER_TRACK_LIST, SewerLevel.SEWER_TRACK_CHANCES, false );
	}

	@Override
	protected boolean build() {
		setSize( SanctuaryLayout.lairWidth( lair ), SanctuaryLayout.lairHeight( lair ) );
		System.arraycopy( SanctuaryLayout.lairTiles( lair ), 0, map, 0, length() );
		transitions.add( new LevelTransition( this, SanctuaryLayout.lairEntranceCell( lair ), LevelTransition.Type.BRANCH_ENTRANCE,
				0, SanctuaryRules.HUB_BRANCH, LevelTransition.Type.BRANCH_EXIT ) );
		GroveTiles.ensureLayers( customTiles, customWalls, lair, width(), height() );
		setUpPool();
		setUpDeerHall();
		if (pool != null) causeway = Causeway.roll( new java.util.Random(), new boolean[0] );
		if (pool != null) DrownedShrine.publishPuddles( this );
		return true;
	}

	//The creatures that descend from each beast. The Mother's brood live in her nave's water; the other lairs
	//(beyond the grove) still have PLACEHOLDERS.
	static Class<? extends Mob>[] descendantsOf( int lair ) {
		switch (lair) {
			case 0: return classes( RamBeetle.class, RamBeetle.class, RamBeetle.class, RamBeetle.class );
			case 1: return classes( BroodLamprey.class, BroodLamprey.class, BroodLamprey.class, BroodLamprey.class, BroodLamprey.class,
					BroodLamprey.class );
			case 2: return classes( BrandTick.class, BrandTick.class, BrandTick.class );
			case 3: return classes( Rat.class, Rat.class );
			case 4: return classes( CrystalFawn.class, CrystalFawn.class );
			default: return classes( Gnoll.class, Gnoll.class );
		}
	}

	@SafeVarargs
	private static Class<? extends Mob>[] classes( Class<? extends Mob>... list ) {
		return list;
	}

	@Override
	protected void createMobs() {
		if (lair < 0 || lair >= SanctuaryRules.LAIRS) return;
		place( new SacredBeast( BeastKind.ofLair( lair ) ), SanctuaryLayout.beastCell( lair ) );
		Class<? extends Mob>[] descendants = descendantsOf( lair );
		int[] cells = SanctuaryLayout.descendantCells( lair );
		for (int i = 0; i < descendants.length && i < cells.length; i++) {
			place( Reflection.newInstance( descendants[i] ), cells[i] );
		}
		int barbarian = SanctuaryLayout.barbarianCell( lair );
		if (barbarian >= 0) place( new DyingBarbarian(), barbarian );
		int priest = SanctuaryLayout.priestCell( lair );
		if (priest >= 0) place( new ChurchPriest(), priest );
		if (lair == 1) {
			int[] stands = SanctuaryLayout.lightSpots( lair );
			for (int i = 0; i < stands.length && i < CageRules.SEAL_COUNT; i++) place( new MotherSeal( i ), stands[i] );
		}
		int[] crystals = SanctuaryLayout.crystalCells( lair );
		for (int i = 0; i < crystals.length; i++) place( new RelayCrystal( i ), crystals[i] );
	}

	private void place( Mob mob, int cell ) {
		mob.pos = cell;
		mobs.add( mob );
	}

	//The grove's stumps, litter, ferns and trunk walls have their own names (the stumps are gouged by horns).
	@Override
	public String tileName( int tile ) {
		String key = tileKey( tile );
		return key != null ? Messages.get( this, key + "_name" ) : super.tileName( tile );
	}

	@Override
	public String tileDesc( int tile ) {
		String key = tileKey( tile );
		return key != null ? Messages.get( this, key + "_desc" ) : super.tileDesc( tile );
	}

	//The text key (before _name / _desc) of a tile with its own words here: the grove's, or the Mother's puddles and
	//black water.
	private String tileKey( int tile ) {
		if (lair == 1) {
			if (tile == Terrain.TRAP) return "puddle";
			//tile names know no cell, so the black water text holds only while her curse does (never after she falls)
			if (tile == Terrain.WATER && pool != null && !pool.purified && pool.downCell < 0) return "black_water";
		}
		//the deer's sacred grass: the only grass in his lair
		if (lair == DeerRules.LAIR && tile == Terrain.GRASS) return "sacred_grass";
		return GroveTiles.isGrove( lair ) ? GroveTiles.tileKey( tile ) : null;
	}

	//Hero.move: the first step into the quarry's boss room says what the pillars are for.
	static void onHeroMoved( Hero hero ) {
		RamBeetle.onHeroMoved();
		DrownedShrine.onHeroMoved( hero );
		Sanctuary.onHeroStep( hero.pos );
		if (Dungeon.level instanceof LairLevel) {
			( (LairLevel) Dungeon.level ).noticePillars( hero.pos );
			( (LairLevel) Dungeon.level ).noticePool( hero.pos );
			( (LairLevel) Dungeon.level ).noticeDeerHall( hero.pos );
		}
	}

	//The first step in the Sacred Deer's hall says what waits beyond the door.
	private void noticeDeerHall( int cell ) {
		if (deerHint || lair != DeerRules.LAIR || cell / width() < SanctuaryLayout.doorApproachRow( lair )) return;
		deerHint = true;
		GLog.i( Messages.get( this, "hall_hint" ) );
	}

	//The first sacred Liquid Flame picked up says what it is for.
	void tellFlame() {
		if (flameHint || lair != DeerRules.LAIR) return;
		flameHint = true;
		GLog.i( Messages.get( this, "flame_hint" ) );
	}

	//Which stretches of the causeway have glowed since this arrival (not saved: a reload shows them again): the first on the
	//first step into the nave, each next one on the island before it.
	private final boolean[] stretchShown = new boolean[3];

	//The first step in the Mother's lair warns of the black water; the first step into her room says what the pool is.
	private void noticePool( int cell ) {
		if (pool == null) return;
		if (!naveHint) {
			naveHint = true;
			GLog.i( Messages.get( this, "nave_hint" ) );
		}
		boolean mother = pool.downCell < 0;
		if (mother && !stretchShown[0] && SanctuaryLayout.inNave( lair, cell )) {
			stretchShown[0] = true;
			GLog.i( Messages.get( this, "causeway_glow" ) );
			DrownedShrine.showStretch( 0 );
		}
		int beyond = SanctuaryLayout.stretchBeyond( lair, cell );
		if (mother && beyond >= 0 && !stretchShown[beyond]) {
			stretchShown[beyond] = true;
			GLog.i( Messages.get( this, "island_glow" ) );
			DrownedShrine.showStretch( beyond );
		}
		if (!poolHint && SanctuaryLayout.inBeastRoom( lair, cell )) {
			poolHint = true;
			GLog.i( Messages.get( this, "pool_hint" ) );
		}
	}

	//The first sacred Purity picked up says what drinking it and throwing it do.
	void tellPurity() {
		if (pool == null || purityHint) return;
		purityHint = true;
		GLog.i( Messages.get( this, "purity_hint" ) );
	}

	//The Mother's black water grips: a hazard to path through, as a trap is. Cells are refreshed one by one so the
	//ordinary flags come back when the water runs clean.
	@Override
	public void buildFlagMaps() {
		super.buildFlagMaps();
		if (pool == null) return;
		for (int cell = 0; cell < length(); cell++) gripWater( cell );
	}

	@Override
	public void updateCellFlags( int cell ) {
		super.updateCellFlags( cell );
		if (pool != null) gripWater( cell );
	}

	private void gripWater( int cell ) {
		if (!water[cell] || !DrownedShrine.grips( pool, this, cell )) return;
		passable[cell] = false;
		avoid[cell] = true;
	}

	//Called whenever water turns clean or cursed, or she falls: puts every pool cell's flags right again.
	void refreshGrip() {
		if (pool == null) return;
		for (int cell = 0; cell < length(); cell++) {
			if (water[cell] && SanctuaryLayout.inBeastRoom( lair, cell )) updateCellFlags( cell );
		}
	}

	private void noticePillars( int cell ) {
		//only the grove has pillars to tell about (every lair with a locked door has a beast room)
		if (pillarHint || lair != 0 || !SanctuaryLayout.inBeastRoom( lair, cell )) return;
		pillarHint = true;
		GLog.i( Messages.get( this, "pillars" ) );
	}

	@Override
	public Mob createMob() {
		return null;
	}

	//No fog in her room: a sighted, living hero standing in the arena sees every cell of it, walls included.
	@Override
	public void updateFieldOfView( Char c, boolean[] fov ) {
		super.updateFieldOfView( c, fov );
		boolean blinded = c.buff( Blindness.class ) != null || c.buff( Shadows.class ) != null;
		if (pool == null || c != Dungeon.hero || !MotherRules.revealsArena( SanctuaryLayout.inArena( lair, c.pos ), blinded, c.isAlive() )) {
			return;
		}
		for (int cell : SanctuaryLayout.arenaView( lair )) {
			fov[cell] = true;
			visited[cell] = true;
		}
	}

	//The Mother's pool shows its curse as wisps; the scene asks for the visuals each time it is made.
	@Override
	public Group addVisuals() {
		super.addVisuals();
		//the deer's shadows, behind his dark crystals
		if (lair == DeerRules.LAIR) {
			visuals.add( new ShadowVeil( SanctuaryRules.branchOf( lair ) ) );
		}
		if (pool != null) {
			DrownedShrine.addWisps( visuals, water );
			visuals.add( new DrownedShrine.Pointer() );
			visuals.add( new MotherWard() );
			visuals.add( new StumpVisual() );
			visuals.add( new RitualVisual() );
			visuals.add( new MotherCandleLights() );
			visuals.add( new NaveLight() );
			visuals.add( new NaveVents() );
		}
		return visuals;
	}

	//No mobs respawn in a lair; the Mother's pool has a clock of its own instead.
	@Override
	public Actor addRespawner() {
		if (pool == null) return null;
		if (ticker == null) {
			ticker = new DrownedShrine.Ticker();
			Actor.addDelayed( ticker, 1 );
		} else {
			Actor.add( ticker );
		}
		return ticker;
	}

	@Override
	protected void createItems() {
		int cell = SanctuaryLayout.sacredItemCell( lair );
		if (lair == 1) {
			//the Mother's lair: the Purity waits across the nave; the altar is bare until the ending ritual makes the Remove Curse
			//(now the priest hands it over, once per arrival: MiasmaRules.PURITY_ON_FAR_SHORE is false)
			if (MiasmaRules.PURITY_ON_FAR_SHORE) drop( StartItems.make( "PotionOfPurity" ), SanctuaryLayout.purityCell( lair ) );
			if (PoolRules.ALTAR_SCROLLS_AT_START > 0) drop( DrownedShrine.removeCurse( PoolRules.ALTAR_SCROLLS_AT_START ), cell );
			return;
		}
		//the deer's lair: one sacred Liquid Flame lies in the hall, for the sacred grass he grazes on
		if (lair == DeerRules.LAIR) {
			//no flame in phase one (the map has no altar); kept for a later phase
			if (SanctuaryLayout.flameCell( lair ) >= 0) drop( StartItems.make( "PotionOfLiquidFlame" ), SanctuaryLayout.flameCell( lair ) );
			return;
		}
		//the quarry's sacred scroll lies unread among the beetles
		if (cell >= 0) drop( StartItems.make( "ScrollOfRage" ), cell );
	}

	@Override
	public int randomRespawnCell( Char ch ) {
		return SanctuaryLayout.lairEntranceCell( lair ) - width();
	}

	@Override
	public void storeInBundle( Bundle bundle ) {
		super.storeInBundle( bundle );
		bundle.put( LAIR, lair );
		bundle.put( PILLAR_HINT, pillarHint );
		bundle.put( NAVE_HINT, naveHint );
		bundle.put( POOL_HINT, poolHint );
		bundle.put( PURITY_HINT, purityHint );
		bundle.put( DEER_HINT, deerHint );
		bundle.put( FLAME_HINT, flameHint );
		if (pool != null) pool.storeInBundle( bundle );
		if (causeway != null) causeway.writeTo( bundle );
	}

	@Override
	public void restoreFromBundle( Bundle bundle ) {
		super.restoreFromBundle( bundle );
		lair = bundle.getInt( LAIR );
		pillarHint = bundle.getBoolean( PILLAR_HINT );
		naveHint = bundle.getBoolean( NAVE_HINT );
		poolHint = bundle.getBoolean( POOL_HINT );
		purityHint = bundle.getBoolean( PURITY_HINT );
		deerHint = bundle.getBoolean( DEER_HINT );
		flameHint = bundle.getBoolean( FLAME_HINT );
		//the grove's wood rings are rebuilt from the saved map, so an old quarry gets them too
		//so are the stump overlays: an old quarry's NW and SE pillars (same cells) become giants
		GroveTiles.ensureLayers( customTiles, customWalls, lair, width(), height() );
		//a flash of curse tiles is only a picture: a reload ends it
		customTiles.removeIf( tile -> tile instanceof FadingCurse );
		setUpPool();
		setUpDeerHall();
		causeway = pool == null ? null : Causeway.readFrom( bundle );
		if (pool != null && causeway == null) causeway = Causeway.roll( new java.util.Random(), new boolean[0] );
		if (pool != null) {
			pool.restoreFromBundle( bundle );
			DrownedShrine.unsealIfPurified( this, pool );
			if (pool.oldMap) pool.restampPending = DrownedShrine.restampRoom( this, pool.wipesPuddles() );
			refreshGrip();
		}
		//an old quarry was saved before the dying barbarian existed: lay him down at his cell
		boolean present = false;
		for (Mob mob : mobs) present |= mob instanceof DyingBarbarian;
		if (SanctuaryRules.needsBarbarian( lair, present )) place( new DyingBarbarian(), SanctuaryLayout.barbarianCell( lair ) );
		if (pool != null) {
			restoreSeals();
			restoreBraziers();
			DrownedShrine.publishPuddles( this );
		}
	}

	//A lair saved in phase two before the braziers existed (round two): they kindle on the stands, lit as the pool says.
	private void restoreBraziers() {
		SacredBeast mother = null;
		boolean[] present = new boolean[PurifyRules.BRAZIER_COUNT];
		for (Mob mob : mobs) {
			if (mob instanceof HolyBrazier && ( (HolyBrazier) mob ).index() < present.length) present[( (HolyBrazier) mob ).index()] = true;
			if (mob instanceof SacredBeast && ( (SacredBeast) mob ).kind() == BeastKind.DROWNED_MOTHER) mother = (SacredBeast) mob;
		}
		MotherBehaviour behaviour = mother == null ? null : mother.motherBehaviour();
		int[] stands = SanctuaryLayout.lightSpots( lair );
		boolean[] blocked = new boolean[stands.length];
		for (int i = 0; i < stands.length; i++) {
			blocked[i] = Dungeon.hero != null && Dungeon.hero.pos == stands[i];
			for (Mob mob : mobs) blocked[i] |= mob.pos == stands[i];
		}
		//a stand someone stands on is skipped here; the Ticker puts its brazier down once the stand is free
		for (int index : PurifyRules.braziersToPlace( behaviour != null && behaviour.awake(), mother != null && mother.isAlive(), present, blocked )) {
			if (index < stands.length) place( new HolyBrazier( index ), stands[index] );
		}
	}

	//A lair saved mid-fight before the seals existed (or one that lost a seal): the standing seals are put back on their
	//stands while she is caged and above the half that wakes her. A broken seal is gone for good.
	private void restoreSeals() {
		SacredBeast mother = null;
		boolean[] present = new boolean[CageRules.SEAL_COUNT];
		for (Mob mob : mobs) {
			if (mob instanceof MotherSeal && ( (MotherSeal) mob ).index() < present.length) present[( (MotherSeal) mob ).index()] = true;
			if (mob instanceof SacredBeast && ( (SacredBeast) mob ).kind() == BeastKind.DROWNED_MOTHER) mother = (SacredBeast) mob;
		}
		MotherBehaviour behaviour = mother == null ? null : mother.motherBehaviour();
		boolean caged = behaviour != null && !behaviour.awake() && mother.isAlive() && mother.HP > MotherRules.phaseTwoHp( mother.HT );
		int[] stands = SanctuaryLayout.lightSpots( lair );
		for (int index : CageRules.missingSeals( Math.max( pool.lightIndex, mother == null ? 0 : CageRules.lashesTaken( mother.HP, mother.HT ) ), behaviour == null || behaviour.awake(), caged, present )) {
			if (index < stands.length) place( new MotherSeal( index ), stands[index] );
		}
	}
}
