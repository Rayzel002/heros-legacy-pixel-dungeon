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
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.effects.CellEmitter;
import com.shatteredpixel.shatteredpixeldungeon.effects.Speck;
import com.watabou.utils.PathFinder;
import com.watabou.utils.Random;

//A Lamprey of the Drowned Mother's nave: in cursed water it hides, cannot be struck and mends; in cleansed water
//it is seen, slowed and burned. A latched one surfaces. The sewer Lamprey is untouched.
//Saved by class name, so never rename this class.
public class BroodLamprey extends Lamprey {

	//Turns spent in cursed water since it last healed or left it.
	private int healClock = 0;

	//Burning in holy water marks its damage source.
	private static class Burned {
	}

	private boolean cursedHere() {
		PoolState pool = DrownedShrine.pool();
		return pool != null && pool.cursed( pos, Dungeon.level.water[pos] );
	}

	private boolean cleansedHere() {
		PoolState pool = DrownedShrine.pool();
		return pool != null && pool.cleansed( pos, Dungeon.level.water[pos] );
	}

	@Override
	protected boolean act() {
		boolean water = Dungeon.level.water[pos];
		if (CurseWater.hides( water, cursedHere(), HoldVerb.heldBy( this ) != null )) {
			Buff.affect( this, Submerged.class );
		} else {
			Buff.detach( this, Submerged.class );
		}
		if (cursedHere()) {
			healClock++;
			if (CurseWater.heals( healClock ) && HP < HT) {
				HP = Math.min( HT, HP + CurseWater.BROOD_HEAL );
				if (sprite != null && sprite.visible) sprite.emitter().burst( Speck.factory( Speck.HEALING ), 1 );
			}
		} else {
			healClock = 0;
		}
		int burn = CurseWater.burnPerAction( water, cleansedHere() );
		if (burn > 0) {
			if (sprite != null && sprite.visible) CellEmitter.get( pos ).burst( Speck.factory( Speck.STEAM ), 2 );
			damage( burn, new Burned() );
			if (!isAlive()) return true;
		}
		return super.act();
	}

	//The causeway across the nave is the hero's: the brood never swim onto it.
	@Override
	protected boolean isProtected( int cell ) {
		Causeway causeway = DrownedShrine.causeway();
		return LampreyRules.forbiddenCell( causeway != null && causeway.contains( cell ), super.isProtected( cell ) );
	}

	//While no hero wades the cursed nave water the brood lurk beside the causeway, so a wrong step lands next to one: a lamprey
	//outside the band swims to it, one inside drifts about it. Once the hero is in cursed water, or one holds something, the
	//usual hunt takes over.
	@Override
	protected boolean lurk() {
		Causeway causeway = DrownedShrine.causeway();
		if (causeway == null || Dungeon.hero == null || HoldVerb.heldBy( this ) != null || rooted) return false;
		int lair = SanctuaryRules.lairOf( Dungeon.depth, Dungeon.branch );
		if (Dungeon.level.water[Dungeon.hero.pos] && causeway.isNaveCurse( lair, Dungeon.hero.pos )) return false;
		boolean[] mask = swimMask();
		if (fieldOfView == null || fieldOfView.length != Dungeon.level.length()) fieldOfView = new boolean[Dungeon.level.length()];
		if (causeway.inLurkBand( pos )) {
			java.util.ArrayList<Integer> options = new java.util.ArrayList<>();
			for (int offset : PathFinder.NEIGHBOURS8) {
				int cell = pos + offset;
				if (cell >= 0 && cell < mask.length && Dungeon.level.adjacent( pos, cell ) && mask[cell] && causeway.inLurkBand( cell )
						&& Actor.findChar( cell ) == null) {
					options.add( cell );
				}
			}
			if (!options.isEmpty() && Random.Int( 2 ) == 0) {
				move( options.get( Random.Int( options.size() ) ) );
				spend( 1 / speed() );
			} else {
				spend( TICK );
			}
			return true;
		}
		PathFinder.buildDistanceMap( pos, mask );
		int target = -1;
		for (int cell = 0; cell < mask.length; cell++) {
			if (mask[cell] && causeway.inLurkBand( cell ) && PathFinder.distance[cell] != Integer.MAX_VALUE
					&& ( target < 0 || PathFinder.distance[cell] < PathFinder.distance[target] )) {
				target = cell;
			}
		}
		if (target < 0) return false;
		int step = Dungeon.findStep( this, target, mask, fieldOfView, true );
		if (step == -1) return false;
		move( step );
		spend( 1 / speed() );
		return true;
	}

	@Override
	public float speed() {
		return super.speed() * CurseWater.speedFactor( Dungeon.level.water[pos], cleansedHere() );
	}

	//It rises out of the water to bite, so it can be struck; it hides again on its next turn.
	@Override
	protected boolean doAttack( com.shatteredpixel.shatteredpixeldungeon.actors.Char enemy ) {
		Buff.detach( this, Submerged.class );
		return super.doAttack( enemy );
	}

	//Nothing touches it while it is hidden.
	@Override
	public boolean isInvulnerable( Class effect ) {
		return buff( Submerged.class ) != null || super.isInvulnerable( effect );
	}
}
