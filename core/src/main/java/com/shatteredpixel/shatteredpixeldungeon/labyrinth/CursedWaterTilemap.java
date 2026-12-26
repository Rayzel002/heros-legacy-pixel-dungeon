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
import com.shatteredpixel.shatteredpixeldungeon.levels.Terrain;
import com.shatteredpixel.shatteredpixeldungeon.tiles.CustomTilemap;
import com.watabou.noosa.Tilemap;

import java.lang.ref.WeakReference;
import java.util.Arrays;

//The Drowned Mother's cursed water: a dark swirl laid over every cursed water cell of the pool, drawn in
//customTiles above the water and under the walls (in her room, under the basin's collar, so it keeps to the round pond).
//Cleansed water shows plain. GameScene.updateMap(cell) re-picks a cell when the curse is lifted or lands again. Laid by
//MotherRoomTiles.ensureLayers and rebuilt on every load, so a save never holds a stale one.
public class CursedWaterTilemap extends CustomTilemap implements MotherRoomTiles.Layer {

	static final String TEXTURE = "environment/custom_tiles/labyrinth_cursed_water.png";
	private static final int FRAME = 0;
	private static final int NONE = -1;

	//The layers of the scene being shown, so the pulse can change their alpha every frame (rebuilt with the scene).
	private static WeakReference<Tilemap> waterLayer, puddleLayer;

	{
		texture = TEXTURE;
	}

	//Slow pulse of the curse: the cursed water breathes between a lighter and a darker overlay; the cursed stone stays solid and
	//glows violet.
	static void pulse( float t ) {
		Tilemap water = waterLayer == null ? null : waterLayer.get();
		if (water != null) water.alpha( PoolRules.pulseAlpha( t, PoolRules.WATER_BASE, PoolRules.WATER_AMP, PoolRules.PULSE_PERIOD ) );
		Tilemap puddles = puddleLayer == null ? null : puddleLayer.get();
		if (puddles != null) puddles.tint( PoolRules.CURSE_GLOW_COLOR, PoolRules.curseGlow( t ) );
	}

	protected void remember( Tilemap layer ) {
		waterLayer = new WeakReference<>( layer );
	}

	//The cursed stone the hero has found (MotherView, published by the actor thread): veins on the room's floor joints, their
	//cracks thinning out where they meet clean stone. Hidden tiles are never drawn.
	public static class PuddleLayer extends CursedWaterTilemap {

		{
			texture = CurseStone.TEXTURE;
		}

		@Override
		protected int[] frames() {
			boolean[] shown = new boolean[tileW * tileH];
			for (int cell = 0; cell < shown.length; cell++) shown[cell] = MotherView.shownPuddle( cell );
			return CurseStone.frames( shown, tileW );
		}

		@Override
		protected float alpha() {
			return PoolRules.PUDDLE_BASE;
		}

		@Override
		protected void remember( Tilemap layer ) {
			puddleLayer = new WeakReference<>( layer );
		}
	}

	protected float alpha() {
		return PoolRules.WATER_BASE;
	}

	//One frame per cell, from the level's corner (the layer spans the whole level).
	protected int[] frames() {
		int[] data = new int[tileW * tileH];
		PoolState pool = DrownedShrine.pool();
		for (int cell = 0; cell < data.length; cell++) {
			boolean cursed = pool != null && pool.cursed( cell, Dungeon.level.map[cell] == Terrain.WATER );
			data[cell] = cursed ? FRAME : NONE;
		}
		return data;
	}

	@Override
	public Tilemap create() {
		Tilemap v = super.create();
		v.map( frames(), tileW );
		v.alpha( alpha() );
		remember( v );
		return v;
	}

	//A changed cell can change its neighbours too (the stone's taper), so the whole layer is re-picked.
	@Override
	protected boolean updateCell( int cell, int[] data ) {
		int[] now = frames();
		if (Arrays.equals( now, data )) return false;
		System.arraycopy( now, 0, data, 0, data.length );
		return true;
	}
}
