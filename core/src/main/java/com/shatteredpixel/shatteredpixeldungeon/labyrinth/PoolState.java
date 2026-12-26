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

import com.watabou.utils.Bundle;

import java.util.Arrays;

//What the Drowned Mother's pool remembers: which water cells are cleansed (for good, until her curse lands on them
//again), whether the whole pool is clean for good and where the holy light shines. Water is cursed unless it is cleansed. Pure data, saved with
//the lair.
public class PoolState {

	private static final String CLEAN = "dm_pool_clean";
	private static final String PURIFIED = "dm_pool_purified";
	private static final String DOWN = "dm_pool_down";
	private static final String LIGHT = "dm_light";
	private static final String BRAZIERS = "dm_braziers";
	private static final String BLESSED = "dm_blessed";
	private static final String CURSE_LAID = "dm_curse_laid";
	private static final String MAP_V = "dm_map_v";
	private static final String RESTAMP = "dm_restamp";
	private static final String ALTAR_LIT = "dm_altar_lit";

	//7: the saint statues by the door and the nave's EMPTY_SP islands (SanctuaryLayout.restampCells stamps them in).
	static final int MAP_VERSION = 7;

	private final boolean[] cleaned;
	//Stone cleansed for good by a lit brazier (never cursed again).
	private final boolean[] blessed;
	//The saint is freed: every water cell stays clean.
	boolean purified = false;
	//Where the Mother fell, or -1 while she stands: her remains are laid there (again after a reload).
	int downCell = -1;
	//The ending ritual has run: the rune on the altar stays lit for good (and the stands' lights are out).
	boolean altarLit = false;
	//Which of the holy light's spots shines now (SanctuaryLayout.lightSpots) in phase one.
	int lightIndex = 0;
	//Phase two: which braziers are lit (bit i = the brazier on stand i).
	int braziersLit = 0;
	//The brazier the hero is praying beside (-1 none) and the turns they have prayed; not saved.
	int prayerAt = -1;
	int prayerTurns = 0;
	//How many sets of hidden curse tiles have been laid (the first on her first arena step, one more after each blow).
	int cursesLaid = 0;
	//Restored from a save made on an older room map: the lair redraws its floor and basin to the current map.
	boolean oldMap = false;
	//A restamp had to skip a statue cell (something stood on it): the next load restamps again.
	boolean restampPending = false;
	//The save's map version differs (not only a pending retry): its open puddles of an earlier build are cleared.
	private boolean versionOld = false;

	public PoolState( int cells ) {
		cleaned = new boolean[cells];
		blessed = new boolean[cells];
	}

	public boolean cursed( int cell, boolean isWater ) {
		return isWater && inRange( cell ) && !purified && !cleaned[cell];
	}

	public boolean cleansed( int cell, boolean isWater ) {
		return isWater && inRange( cell ) && ( purified || cleaned[cell] );
	}

	public void cleanse( int[] cells ) {
		for (int cell : cells) {
			if (inRange( cell )) cleaned[cell] = true;
		}
	}

	//A brazier is lit (for good); a number that is no brazier changes nothing.
	public void light( int index ) {
		if (index >= 0 && index < PurifyRules.BRAZIER_COUNT) braziersLit |= 1 << index;
	}

	public boolean lit( int index ) {
		return index >= 0 && index < PurifyRules.BRAZIER_COUNT && ( braziersLit >> index & 1 ) == 1;
	}

	//Stone a lit brazier cleansed for good.
	public void bless( int[] cells ) {
		for (int cell : cells) {
			if (inRange( cell )) blessed[cell] = true;
		}
	}

	public boolean blessed( int cell ) {
		return inRange( cell ) && blessed[cell];
	}

	//The stone cell where the holy light shines now, or -1 when this lair has none.
	public int litCell( int lair ) {
		int[] spots = SanctuaryLayout.lightSpots( lair );
		return spots.length == 0 ? -1 : spots[Math.floorMod( lightIndex, spots.length )];
	}

	public void advanceLight() {
		lightIndex++;
	}

	public void purifyAll() {
		purified = true;
	}

	public void storeInBundle( Bundle bundle ) {
		bundle.put( CLEAN, cleaned );
		bundle.put( PURIFIED, purified );
		bundle.put( DOWN, downCell );
		bundle.put( LIGHT, lightIndex );
		bundle.put( BRAZIERS, braziersLit );
		bundle.put( BLESSED, blessed );
		bundle.put( CURSE_LAID, cursesLaid );
		bundle.put( MAP_V, MAP_VERSION );
		bundle.put( RESTAMP, restampPending );
		bundle.put( ALTAR_LIT, altarLit );
	}

	//Missing keys leave a fresh pool; a saved array of another length keeps what fits.
	public void restoreFromBundle( Bundle bundle ) {
		Arrays.fill( cleaned, false );
		if (bundle.contains( CLEAN )) {
			boolean[] saved = bundle.getBooleanArray( CLEAN );
			System.arraycopy( saved, 0, cleaned, 0, Math.min( saved.length, cleaned.length ) );
		}
		purified = bundle.contains( PURIFIED ) && bundle.getBoolean( PURIFIED );
		downCell = bundle.contains( DOWN ) ? bundle.getInt( DOWN ) : -1;
		lightIndex = bundle.contains( LIGHT ) ? bundle.getInt( LIGHT ) : 0;
		braziersLit = bundle.contains( BRAZIERS ) ? bundle.getInt( BRAZIERS ) : 0;
		Arrays.fill( blessed, false );
		if (bundle.contains( BLESSED )) {
			boolean[] saved = bundle.getBooleanArray( BLESSED );
			System.arraycopy( saved, 0, blessed, 0, Math.min( saved.length, blessed.length ) );
		}
		prayerAt = -1;
		prayerTurns = 0;
		cursesLaid = bundle.contains( CURSE_LAID ) ? bundle.getInt( CURSE_LAID ) : 0;
		altarLit = bundle.contains( ALTAR_LIT ) && bundle.getBoolean( ALTAR_LIT );
		restampPending = bundle.contains( RESTAMP ) && bundle.getBoolean( RESTAMP );
		versionOld = !bundle.contains( MAP_V ) || bundle.getInt( MAP_V ) != MAP_VERSION;
		oldMap = versionOld || restampPending;
	}

	//Whether the restamp clears the curse tiles: only on a truly old map, never on a retry (the laid set must survive).
	boolean wipesPuddles() {
		return versionOld;
	}

	private boolean inRange( int cell ) {
		return cell >= 0 && cell < cleaned.length;
	}
}
