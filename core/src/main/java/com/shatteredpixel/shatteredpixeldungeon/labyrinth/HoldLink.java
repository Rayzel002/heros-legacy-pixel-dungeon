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

//The data of one hold, kept inside the Held buff: who holds, how hard it drains, how long it has lasted. Pure.
public class HoldLink {

	private static final String HOLDER = "hold_holder";
	private static final String DRAIN = "hold_drain";
	private static final String THROW = "hold_throw";
	private static final String TURNS = "hold_turns";
	private static final String BONUS = "hold_bonus";
	private static final String CRUSH = "hold_crush";
	private static final String HEALED = "hold_healed";
	private static final String ORIGIN = "hold_origin";
	private static final String MAX = "hold_max";
	private static final String HIT = "hold_hit";

	private int holderId = -1;
	private int drain;
	private boolean throwable;
	private int turns;
	private float bonus;
	private boolean crush;
	private int healed;
	//the most turns this hold lasts, or 0 for the usual HoldRules.MAX_TURNS (what an older save has too)
	private int maxTurns;
	//what a hit on the holder adds to the next struggle, or 0 for the usual HoldRules.HIT_BONUS
	private float hitBonus;
	//the hero active that started this hold, or null (a monster's hold, or an older save)
	private EssenceActive origin;

	//For restoring from a bundle.
	public HoldLink() {
	}

	public HoldLink( int holderId, int drain, boolean throwable ) {
		this.holderId = holderId;
		this.drain = drain;
		this.throwable = throwable;
	}

	//A hold that always ends after maxTurns struggle turns (a lamprey's).
	public static HoldLink capped( int holderId, int drain, int maxTurns ) {
		HoldLink link = new HoldLink( holderId, drain, false );
		link.maxTurns = maxTurns;
		link.hitBonus = LampreyRules.HIT_BONUS;
		return link;
	}

	//What a hit on the holder adds to the held one's next struggle.
	public float hitBonus() {
		return hitBonus > 0f ? hitBonus : HoldRules.HIT_BONUS;
	}

	//The chance the next struggle breaks free: none on the grab turn, certain once the hold has run its course.
	public float nextBreakChance( int victimHT, int holderHT, boolean suction ) {
		if (turns == 0) return 0f;
		if (turns >= maxTurns()) return 1f;
		return HoldRules.breakChance( victimHT, holderHT, turns, bonus, suction );
	}

	public int maxTurns() {
		return maxTurns > 0 ? maxTurns : HoldRules.MAX_TURNS;
	}

	//A constricting hold: it crushes instead of draining, and cannot be thrown.
	public static HoldLink crush( int holderId ) {
		HoldLink link = new HoldLink( holderId, 1, false );
		link.crush = true;
		return link;
	}

	public EssenceActive origin() {
		return origin;
	}

	public void setOrigin( EssenceActive origin ) {
		this.origin = origin;
	}

	public boolean crushing() {
		return crush;
	}

	//What the hold does to the held one this turn.
	public int damage() {
		return crush ? HoldRules.crushDamage( turns + 1 ) : drain;
	}

	public int holderId() {
		return holderId;
	}

	public int drain() {
		return drain;
	}

	//A hold that grows harsher mid-way (a dragged hero is deeper in the Mother's ground).
	public void setDrain( int amount ) {
		drain = Math.max( 0, amount );
	}

	public boolean throwable() {
		return throwable;
	}

	public int turns() {
		return turns;
	}

	public float bonus() {
		return bonus;
	}

	public void addBonus( float amount ) {
		bonus += amount;
	}

	//HP the holder has healed from this hold so far (capped by DrainRules.heal).
	public int healed() {
		return healed;
	}

	public void addHealed( int amount ) {
		healed += Math.max( 0, amount );
	}

	//One struggle turn. The first turn never breaks (and keeps any bonus); later turns break when the roll is
	//under the break chance, and a hold that reached MAX_TURNS always breaks. True means the hold is over.
	public boolean tick( float roll, int victimHT, int holderHT, boolean suction ) {
		if (turns == 0) {
			turns++;
			return false;
		}
		if (turns >= maxTurns()) return true;
		float chance = HoldRules.breakChance( victimHT, holderHT, turns, bonus, suction );
		bonus = 0f;
		turns++;
		return roll < chance;
	}

	public void writeTo( Bundle bundle ) {
		bundle.put( HOLDER, holderId );
		bundle.put( DRAIN, drain );
		bundle.put( THROW, throwable );
		bundle.put( TURNS, turns );
		bundle.put( BONUS, bonus );
		bundle.put( CRUSH, crush );
		bundle.put( HEALED, healed );
		if (maxTurns > 0) bundle.put( MAX, maxTurns );
		if (hitBonus > 0f) bundle.put( HIT, hitBonus );
		if (origin != null) bundle.put( ORIGIN, origin.name() );
	}

	public void readFrom( Bundle bundle ) {
		holderId = bundle.contains( HOLDER ) ? bundle.getInt( HOLDER ) : -1;
		drain = bundle.getInt( DRAIN );
		throwable = bundle.getBoolean( THROW );
		turns = bundle.getInt( TURNS );
		bonus = bundle.getFloat( BONUS );
		crush = bundle.getBoolean( CRUSH );
		healed = bundle.contains( HEALED ) ? bundle.getInt( HEALED ) : 0;
		maxTurns = bundle.contains( MAX ) ? bundle.getInt( MAX ) : 0;
		hitBonus = bundle.contains( HIT ) ? bundle.getFloat( HIT ) : 0f;
		origin = null;
		if (bundle.contains( ORIGIN )) {
			try {
				origin = EssenceActive.valueOf( bundle.getString( ORIGIN ) );
			} catch (IllegalArgumentException e) {
				origin = null;
			}
		}
	}
}
