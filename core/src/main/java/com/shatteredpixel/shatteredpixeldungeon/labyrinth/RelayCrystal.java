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
import com.shatteredpixel.shatteredpixeldungeon.sprites.CharSprite;
import com.watabou.utils.Bundle;

//One of the four relay crystals in the Sacred Deer's cavern, standing on a floor cell of SanctuaryLayout.crystalCells (the
//DM-300's Pylon idiom: a prop mob that shows state through its sprite). It cannot be moved and does nothing on its turn. The
//deer's light lights it (DeerBehaviour, setLit); while lit it is an enemy the hero can strike dark (a blow never lowers its health,
//it only grounds the charge), and while dark it is neutral and cannot be touched.
//Saved by class name, so never rename this class.
public class RelayCrystal extends Mob {

	private static final String INDEX = "relay_index";

	{
		spriteClass = RelayCrystalSprite.class;

		HP = HT = 1;
		EXP = 0;
		maxLvl = -2;
		defenseSkill = 0;

		properties.add( Property.BOSS_MINION );
		properties.add( Property.INORGANIC );
		properties.add( Property.IMMOVABLE );
		properties.add( Property.STATIC );
		//reachable by tap even when the hero is blind
		properties.add( Property.OBJECT );

		state = PASSIVE;
		alignment = Alignment.NEUTRAL;
	}

	//Which crystal it is: 0 NW, 1 NE, 2 SW, 3 SE (SanctuaryLayout.crystalCells).
	private int index;

	//Needed by the save system.
	public RelayCrystal() {
		super();
	}

	public RelayCrystal( int index ) {
		this();
		this.index = index;
	}

	private static final String LIT = "relay_lit";
	private static final String SPENT = "relay_spent";

	//Whether it shows as charged. The deer's CrystalField owns the charge; this remembers what is shown (and so whether it can be
	//struck), so a rebuilt sprite shows it again. Saved for the display only: the deer's first turn after a load puts it right. Set
	//on the actor thread only.
	private boolean lit;
	//Whether it is spent: saved, like lit, for the display and the touch rules (the deer's field has the turns)
	private boolean spent;

	int index() {
		return index;
	}

	boolean lit() {
		return lit;
	}

	//Spent (after a discharge): neutral and untouchable, shown as the broken crystal, until it recovers.
	void setSpent( boolean on ) {
		spent = on;
		if (on) {
			lit = false;
			alignment = Alignment.NEUTRAL;
			state = PASSIVE;
		}
		if (sprite instanceof RelayCrystalSprite) ( (RelayCrystalSprite) sprite ).spent( on );
	}

	void setLit( boolean on ) {
		if (spent) on = false;
		lit = on;
		alignment = on ? Alignment.ENEMY : Alignment.NEUTRAL;
		state = on ? HUNTING : PASSIVE;
		if (sprite instanceof RelayCrystalSprite) ( (RelayCrystalSprite) sprite ).charged( on );
	}

	@Override
	public CharSprite sprite() {
		CharSprite shown = super.sprite();
		if (shown instanceof RelayCrystalSprite) {
			if (spent) ( (RelayCrystalSprite) shown ).spent( true );
			else if (lit) ( (RelayCrystalSprite) shown ).charged( true );
		}
		return shown;
	}

	@Override
	protected boolean act() {
		spend( TICK );
		return true;
	}

	@Override
	public void beckon( int cell ) {
		//do nothing
	}

	@Override
	public boolean interact( Char c ) {
		return true;
	}

	//Immune to every buff and debuff.
	@Override
	public boolean add( Buff buff ) {
		return false;
	}

	//A dark crystal cannot be touched; a lit one can be struck dark.
	@Override
	public boolean isInvulnerable( Class effect ) {
		return !lit || super.isInvulnerable( effect );
	}

	//Unwired since revision 6 (the crystals are no longer placed; this class stays so an older save loads): a blow does nothing.
	@Override
	public void damage( int dmg, Object src ) {
		if (lit && sprite != null) sprite.flash();
	}

	@Override
	public void die( Object cause ) {
		//a crystal never breaks (phase 1)
	}

	@Override
	public void storeInBundle( Bundle bundle ) {
		super.storeInBundle( bundle );
		bundle.put( INDEX, index );
		bundle.put( LIT, lit );
		bundle.put( SPENT, spent );
	}

	@Override
	public void restoreFromBundle( Bundle bundle ) {
		super.restoreFromBundle( bundle );
		index = bundle.getInt( INDEX );
		//unwired since revision 6: whatever an older save says, a crystal stands dark and neutral (never an enemy to tap or target)
		setSpent( false );
		setLit( false );
	}
}
