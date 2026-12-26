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
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.sprites.CharSprite;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;
import com.watabou.utils.Bundle;

//One of the three holy braziers of phase two, standing on a stand of the holy light where a seal stood (the MotherSeal and Pylon
//idiom). It is never an enemy and nothing can hurt it; the hero lights it by standing beside it and praying (Purification).
//Saved by class name, so never rename this class.
public class HolyBrazier extends Mob {

	private static final String INDEX = "dm_brazier_index";

	{
		spriteClass = BrazierSprite.class;

		HP = HT = 1;
		EXP = 0;
		maxLvl = -2;
		defenseSkill = 0;

		properties.add( Property.BOSS_MINION );
		properties.add( Property.INORGANIC );
		properties.add( Property.IMMOVABLE );
		properties.add( Property.STATIC );
		properties.add( Property.OBJECT );

		state = PASSIVE;
		alignment = Alignment.NEUTRAL;
	}

	//Which stand it stands on: 0 north, 1 east, 2 west (SanctuaryLayout.lightSpots).
	private int index;
	private boolean toldHint;

	//Needed by the save system.
	public HolyBrazier() {
		super();
	}

	public HolyBrazier( int index ) {
		this();
		this.index = index;
	}

	int index() {
		return index;
	}

	//It burns while the pool says so, until the ending ritual draws its light to the altar.
	boolean lit() {
		PoolState pool = DrownedShrine.pool();
		return pool != null && pool.lit( index ) && !pool.altarLit;
	}

	private boolean ritualRan() {
		PoolState pool = DrownedShrine.pool();
		return pool != null && pool.altarLit;
	}

	//The picture shows whether it burns.
	void refresh() {
		if (!( sprite instanceof BrazierSprite )) return;
		if (lit()) ( (BrazierSprite) sprite ).showLit();
		else if (ritualRan()) ( (BrazierSprite) sprite ).showUnlit();
	}

	@Override
	protected boolean act() {
		if (lit() || ritualRan()) {
			refresh();
		}
		spend( TICK );
		return true;
	}

	@Override
	public CharSprite sprite() {
		CharSprite shown = super.sprite();
		if (shown instanceof BrazierSprite) {
			if (lit()) ( (BrazierSprite) shown ).showLit();
			else if (ritualRan()) ( (BrazierSprite) shown ).showUnlit();
		}
		return shown;
	}

	@Override
	public void beckon( int cell ) {
		//do nothing
	}

	//Tapping it says what to do; the prayer itself needs only the hero beside it.
	@Override
	public boolean interact( Char c ) {
		if (c == Dungeon.hero && !lit() && !ritualRan() && !toldHint) {
			toldHint = true;
			GLog.i( Messages.get( this, "hint" ) );
		}
		return true;
	}

	@Override
	public boolean add( Buff buff ) {
		return false;
	}

	@Override
	public boolean isInvulnerable( Class effect ) {
		return true;
	}

	@Override
	public String name() {
		return Messages.get( this, "name" );
	}

	@Override
	public String description() {
		return Messages.get( this, lit() ? "desc_lit" : "desc" );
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
