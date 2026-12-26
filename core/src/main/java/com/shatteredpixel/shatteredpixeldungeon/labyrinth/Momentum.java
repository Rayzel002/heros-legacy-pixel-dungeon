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
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.ui.BuffIndicator;
import com.watabou.noosa.Image;

//The hero's MOMENTUM: 1 for every tile walked, up to 5, kept in quarter points (rules in MomentumRules). It reads
//the general direction of the last two steps: a step or an aim near that heading counts in full, sideways half,
//behind a quarter. Only the time of the last step is kept, so a pause is noticed the moment momentum is read,
//whatever order the actors run in; the turn tick only tidies the icon away. Not saved with a count: after a load
//it starts empty and removes itself. Saved by class name, so never rename this class (it is not Shattered's own
//Momentum buff).
public class Momentum extends Buff {

	private int quarters = 0;
	private int lastDx = 0;
	private int lastDy = 0;
	private int prevDx = 0;
	private int prevDy = 0;
	private float lastStep = -1000f;

	{
		type = buffType.NEUTRAL;
	}

	//The live whole points of this character: 0 when it has none or has paused.
	public static int of( Char ch ) {
		Momentum momentum = ch == null ? null : ch.buff( Momentum.class );
		return momentum == null ? 0 : momentum.count();
	}

	//The whole points that count toward an aim at a cell, given the way the hero has been heading.
	public static int toward( Char ch, int aimCell ) {
		Momentum momentum = ch == null ? null : ch.buff( Momentum.class );
		if (momentum == null || aimCell < 0) return 0;
		int quarters = momentum.quarters();
		if (quarters <= 0) return 0;
		int width = Dungeon.level.width();
		int[] heading = MomentumRules.recentHeading( momentum.prevDx, momentum.prevDy, momentum.lastDx, momentum.lastDy );
		int share = MomentumRules.share( heading[0], heading[1],
				aimCell % width - ch.pos % width, aimCell / width - ch.pos / width );
		return MomentumRules.spend( quarters, share );
	}

	//Empties this character's momentum (spent, or a fight began).
	public static void clear( Char ch ) {
		if (ch != null) Buff.detach( ch, Momentum.class );
	}

	//The hero just moved from a cell (-1 when it was not a walk): gain more tiles' worth, a new line, or nothing.
	static void moved( Char hero, int from, int to, int gain ) {
		int width = Dungeon.level.width();
		if (from < 0 || Winded.on( hero ) || MomentumRules.direction( from, to, width ) == MomentumRules.NO_DIR) {
			clear( hero );
			return;
		}
		Momentum momentum = Buff.affect( hero, Momentum.class );
		momentum.step( to % width - from % width, to / width - from / width, gain );
		if (momentum.quarters <= 0) clear( hero );
		else PrimerCards.trigger( GuildPrimer.Card.MOMENTUM );
	}

	//Live whole points.
	public int count() {
		return quarters() / MomentumRules.QUARTERS;
	}

	//Live quarter points: 0 when the hero paused.
	public int quarters() {
		return MomentumRules.valid( quarters, Actor.now() - lastStep, stepTime(), coil() );
	}

	private void step( int dx, int dy, int gain ) {
		boolean continuing = MomentumRules.continuing( Actor.now() - lastStep, stepTime(), coil() );
		int share = MomentumRules.stepShare( prevDx, prevDy, lastDx, lastDy, dx, dy );
		quarters = MomentumRules.stepQuarters( quarters, share, gain, continuing );
		prevDx = continuing ? lastDx : 0;
		prevDy = continuing ? lastDy : 0;
		lastDx = dx;
		lastDy = dy;
		lastStep = Actor.now();
		BuffIndicator.refreshHero();
	}

	//Coil keeps the hero's momentum through a few still turns.
	private boolean coil() {
		return target instanceof Hero && Labyrinth.essences.hasPassive( EssencePassive.COIL );
	}

	//Game time one step takes: Char.spend stretches it for Slow and Chill and shrinks it for Speed.
	private float stepTime() {
		return ActionTime.scaled( target, 1f / Math.max( 0.01f, target.speed() ) );
	}

	@Override
	public void fixTime( float decrement ) {
		super.fixTime( decrement );
		lastStep -= decrement;
	}

	@Override
	public boolean act() {
		if (quarters() <= 0 || !Labyrinth.buildsMomentum()) {
			detach();
			return true;
		}
		spend( TICK );
		return true;
	}

	@Override
	public int icon() {
		return quarters() > 0 ? BuffIndicator.MOMENTUM : BuffIndicator.NONE;
	}

	@Override
	public void tintIcon( Image icon ) {
		//gold while a power started now would be perfect
		if (WarriorRules.inPerfectWindow( Labyrinth.warriorPath(), count(), Labyrinth.warriorStage() )) icon.hardlight( 1f, 0.9f, 0.2f );
		else icon.hardlight( 1f, 0.7f, 0.3f );
	}

	@Override
	public String iconTextDisplay() {
		return Integer.toString( count() );
	}

	@Override
	public String desc() {
		return Messages.get( this, "desc", MomentumRules.exact( quarters() ), MomentumRules.MAX );
	}
}
