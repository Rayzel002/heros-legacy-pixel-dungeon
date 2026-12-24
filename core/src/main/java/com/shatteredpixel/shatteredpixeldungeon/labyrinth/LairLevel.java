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
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Crab;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Gnoll;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Rat;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Snake;
import com.shatteredpixel.shatteredpixeldungeon.levels.Level;
import com.shatteredpixel.shatteredpixeldungeon.levels.SewerLevel;
import com.shatteredpixel.shatteredpixeldungeon.levels.features.LevelTransition;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;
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

	{
		color1 = 0x48763c;
		color2 = 0x59994a;
	}

	private int lair = SanctuaryRules.lairOf( Dungeon.depth, Dungeon.branch );
	//The pillar hint is told once, the first time the hero steps into the boss room.
	private boolean pillarHint;

	public int lair() {
		return lair;
	}

	//Tilesets by lair: the stump grove, prison, caves, city, halls, sewers.
	@Override
	public String tilesTex() {
		if (GroveTiles.isGrove( lair )) return GroveTiles.TILES;
		switch (lair) {
			case 1: return Assets.Environment.TILES_PRISON;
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
		return true;
	}

	//The creatures that descend from each beast. PLACEHOLDERS that live on dry land: the lampreys of the flooded
	//shrine would die out of water, so the Drowned Mother has snakes until that lair gets its water.
	static Class<? extends Mob>[] descendantsOf( int lair ) {
		switch (lair) {
			case 0: return classes( RamBeetle.class, RamBeetle.class, RamBeetle.class, RamBeetle.class );
			case 1: return classes( Snake.class, Snake.class );
			case 2: return classes( BrandTick.class, BrandTick.class, BrandTick.class );
			case 3: return classes( Rat.class, Rat.class );
			case 4: return classes( Crab.class, Crab.class );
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
	}

	private void place( Mob mob, int cell ) {
		mob.pos = cell;
		mobs.add( mob );
	}

	//The grove's stumps, litter, ferns and trunk walls have their own names (the stumps are gouged by horns).
	@Override
	public String tileName( int tile ) {
		String key = GroveTiles.isGrove( lair ) ? GroveTiles.tileKey( tile ) : null;
		return key != null ? Messages.get( this, key + "_name" ) : super.tileName( tile );
	}

	@Override
	public String tileDesc( int tile ) {
		String key = GroveTiles.isGrove( lair ) ? GroveTiles.tileKey( tile ) : null;
		return key != null ? Messages.get( this, key + "_desc" ) : super.tileDesc( tile );
	}

	//Hero.move: the first step into the quarry's boss room says what the pillars are for.
	static void onHeroMoved( Hero hero ) {
		RamBeetle.onHeroMoved();
		if (Dungeon.level instanceof LairLevel) ( (LairLevel) Dungeon.level ).noticePillars( hero.pos );
	}

	private void noticePillars( int cell ) {
		if (pillarHint || !SanctuaryLayout.inBeastRoom( lair, cell )) return;
		pillarHint = true;
		GLog.i( Messages.get( this, "pillars" ) );
	}

	@Override
	public Mob createMob() {
		return null;
	}

	@Override
	public Actor addRespawner() {
		return null;
	}

	@Override
	protected void createItems() {
		//the quarry's sacred scroll lies unread among the beetles
		int cell = SanctuaryLayout.sacredItemCell( lair );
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
	}

	@Override
	public void restoreFromBundle( Bundle bundle ) {
		super.restoreFromBundle( bundle );
		lair = bundle.getInt( LAIR );
		pillarHint = bundle.getBoolean( PILLAR_HINT );
		//the grove's wood rings are rebuilt from the saved map, so an old quarry gets them too
		//so are the stump overlays: an old quarry's NW and SE pillars (same cells) become giants
		GroveTiles.ensureLayers( customTiles, customWalls, lair, width(), height() );
		//an old quarry was saved before the dying barbarian existed: lay him down at his cell
		boolean present = false;
		for (Mob mob : mobs) present |= mob instanceof DyingBarbarian;
		if (SanctuaryRules.needsBarbarian( lair, present )) place( new DyingBarbarian(), SanctuaryLayout.barbarianCell( lair ) );
	}
}
