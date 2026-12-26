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
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.sprites.CharSprite;
import com.watabou.utils.Bundle;

//One of the three seals of the Drowned Mother's cage, standing on a stand of the holy light (the DM-300's Pylon idiom). Only
//the lit seal can be struck: it is an enemy while lit and neutral (so invulnerable) while not. Three damaging blows of any
//kind break it, and a broken seal lashes her (CageBeams.onSealBroken). Saved by class name, so never rename this class.
//Its picture is SealSprite (the stele and its orb of light).
public class MotherSeal extends Mob {

	private static final String INDEX = "dm_seal_index";

	{
		spriteClass = SealSprite.class;

		HP = HT = CageRules.SEAL_BLOWS;
		EXP = 0;
		maxLvl = -2;
		defenseSkill = 0;

		properties.add( Property.BOSS_MINION );
		properties.add( Property.INORGANIC );
		properties.add( Property.IMMOVABLE );
		properties.add( Property.STATIC );
		//reachable by tap even when the hero is blind (as the vault's tokens and mirrors are)
		properties.add( Property.OBJECT );

		state = PASSIVE;
		alignment = Alignment.NEUTRAL;
	}

	//Which stand it stands on: 0 north, 1 east, 2 west (SanctuaryLayout.lightSpots).
	private int index;

	//Needed by the save system.
	public MotherSeal() {
		super();
	}

	public MotherSeal( int index ) {
		this();
		this.index = index;
	}

	int index() {
		return index;
	}

	//Whether this is the lit seal, the only one that can be struck.
	boolean lit() {
		PoolState pool = DrownedShrine.pool();
		if (pool == null) return false;
		SacredBeast mother = DrownedShrine.mother();
		MotherBehaviour behaviour = mother == null ? null : mother.motherBehaviour();
		boolean phaseTwo = behaviour == null || behaviour.awake();
		return CageRules.sealActive( index, pool.lightIndex, phaseTwo );
	}

	//Sets its side to match the light: an enemy while lit (so the hero attacks it and allies know to), neutral otherwise.
	void refresh() {
		boolean wasLit = alignment != Alignment.NEUTRAL;
		boolean nowLit = lit();
		alignment = nowLit ? Alignment.ENEMY : Alignment.NEUTRAL;
		if (nowLit) state = HUNTING;
		if (nowLit != wasLit && sprite instanceof SealSprite) ( (SealSprite) sprite ).light( nowLit );
	}

	@Override
	protected boolean act() {
		refresh();
		spend( TICK );
		return true;
	}

	@Override
	public CharSprite sprite() {
		refresh();
		CharSprite shown = super.sprite();
		if (alignment != Alignment.NEUTRAL && shown instanceof SealSprite) ( (SealSprite) shown ).light( true );
		return shown;
	}

	@Override
	public void beckon( int cell ) {
		//do nothing
	}

	@Override
	public boolean interact( Char c ) {
		return true;
	}

	//Immune to every buff and debuff, so nothing wears it down but blows.
	@Override
	public boolean add( Buff buff ) {
		return false;
	}

	@Override
	public boolean isInvulnerable( Class effect ) {
		return !lit() || super.isInvulnerable( effect );
	}

	//However hard the blow, it counts as one of the three.
	@Override
	public void damage( int dmg, Object src ) {
		super.damage( CageRules.sealDamage( dmg ), src );
	}

	@Override
	public void die( Object cause ) {
		super.die( cause );
		CageBeams.onSealBroken( this );
	}

	@Override
	public String description() {
		return Messages.get( this, alignment == Alignment.NEUTRAL ? "desc_inactive" : "desc" );
	}

	@Override
	public void storeInBundle( Bundle bundle ) {
		super.storeInBundle( bundle );
		bundle.put( INDEX, index );
	}

	@Override
	public void restoreFromBundle( Bundle bundle ) {
		super.restoreFromBundle( bundle );
		index = bundle.getInt( INDEX );
	}
}
