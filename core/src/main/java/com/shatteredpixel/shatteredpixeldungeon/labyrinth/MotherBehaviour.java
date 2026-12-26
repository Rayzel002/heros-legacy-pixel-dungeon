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
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.spells.GuidingLight;
import com.shatteredpixel.shatteredpixeldungeon.levels.Level;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.ui.BossHealthBar;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;
import com.watabou.utils.Bundle;

//The Drowned Mother's fight. Phase one, the caged mother: she sits caged in the middle of the pond and nothing can strike
//her. Three seals hold the cage, one on each stand of the holy light, lit one after the other. Each seal that breaks lashes
//her for a fixed chunk, moves the light on and lays a new set of hidden curse tiles; the third wakes her. Her corrupted beam
//(CageBeams) burns a hero held fast on a curse tile.
//Phase two, the purification: the cage is gone and the seal stands are holy braziers. She never leaves the pond: she hides in
//the black water and follows the hero along its edge. Beside a hero on the stone at the edge she surfaces, grips and drags
//them one cell into the water; a blow or two breaks her hold. Lighting a brazier (Purification) hauls her out stunned. She
//cannot die before the last is lit. The numbers are in MotherRules and PurifyRules; where she may swim is her walk mask.
//Checked in play.
public class MotherBehaviour implements BeastBehaviour {

	private static final int LAIR = 1;

	private final MotherState state = new MotherState();
	//Told once per load, so the log is not a wall of the same line.
	private boolean toldHidden;
	private boolean toldSurfaced;
	private boolean toldCaged;
	private boolean toldDrag;
	//She has dragged the one she holds now (one cell per hold); not saved.
	private boolean dragged;
	//A seal's lash landed and the light moves on once the blow that broke it has finished; not saved.
	private boolean lashed;
	//True only while a seal's lash is being dealt: it is the one thing that can hurt her in phase one; not saved.
	private boolean lashing;
	//Her corrupted beam (phase one).
	private final CageBeams beams = new CageBeams();

	//A new behaviour tells the screen she sleeps; a loaded one tells it what the save says.
	MotherBehaviour() {
		publish();
	}

	//What the render thread may know of her (MotherView): whether she is awake.
	private void publish() {
		MotherView.publishAwake( state.phaseTwo );
	}

	@Override
	public boolean act( SacredBeast beast ) {
		publish();
		PoolState pool = DrownedShrine.pool();
		if (pool == null) return false;
		if (!state.phaseTwo) return caged( beast, pool );
		int turns = state.elapsed( Actor.now() );
		boolean holding = HoldVerb.heldBy( beast ) != null;
		if (!holding) dragged = false;
		state.coolLatch( state.freeTurns( holding, turns ) );
		backToThePond( beast );
		if (beast.buff( MotherStunned.class ) != null) {
			//stunned: she lies surfaced and does nothing until it passes
			beast.spendTurn( Actor.TICK );
			return true;
		}
		if (holding && !dragged && drag( beast )) return true;
		hide( beast, MotherRules.hiddenInPhaseTwo( holding, false, !holding && readyAtEdge( beast ), allLit() ) );
		return false;
	}

	//Something threw her out of the pond (a blast wave, an elastic blow): she is put back on the nearest free pond cell in her own
	//turn, so she is never left on the stone.
	private void backToThePond( SacredBeast beast ) {
		Level level = Dungeon.level;
		boolean[] pond = Purification.pondMask( level );
		if (beast.pos >= 0 && beast.pos < pond.length && pond[beast.pos]) return;
		boolean[] occupied = new boolean[level.length()];
		for (Char ch : Actor.chars()) {
			if (ch != beast && ch.pos >= 0 && ch.pos < occupied.length) occupied[ch.pos] = true;
		}
		int cell = MotherRules.nearestFreePondCell( pond, level.width(), beast.pos, occupied );
		if (cell >= 0) beast.placeAt( cell );
	}

	//She holds the hero on the stone beside her: she steps one cell away into the pond and the hold pulls the hero into her old
	//cell, where the drain doubles. Once per hold. True when she moved (her turn is spent).
	private boolean drag( SacredBeast beast ) {
		dragged = true;
		Hero hero = Dungeon.hero;
		Level level = Dungeon.level;
		if (hero == null || HoldVerb.heldBy( beast ) != hero) return false;
		boolean[] occupied = new boolean[level.length()];
		for (Char ch : Actor.chars()) {
			if (ch != beast && ch.pos >= 0 && ch.pos < occupied.length) occupied[ch.pos] = true;
		}
		int to = MotherRules.dragStep( Purification.pondMask( level ), level.width(), beast.pos, hero.pos, occupied );
		if (to < 0) return false;
		int from = beast.pos;
		beast.stepTo( to );
		beast.spendTurn( Actor.TICK );
		HoldVerb.onHolderMoved( beast, from );
		Held held = HoldVerb.holdOn( hero );
		if (held != null) held.link().setDrain( MotherRules.drainFor( true ) );
		Dungeon.observe();
		if (!toldDrag) {
			toldDrag = true;
			GLog.n( Messages.get( this, "drag" ) );
		}
		return true;
	}

	//She is beside a hero on the stone at the pond's edge and may grip them now.
	private boolean readyAtEdge( SacredBeast beast ) {
		Hero hero = Dungeon.hero;
		return hero != null && hero.isAlive() && Dungeon.level.adjacent( beast.pos, hero.pos ) && canGripNow( beast );
	}

	private boolean canGripNow( SacredBeast beast ) {
		Hero hero = Dungeon.hero;
		if (hero == null || !hero.isAlive()) return false;
		return MotherRules.canGrip( MotherRules.edgeStone( Purification.pondMask( Dungeon.level ), Dungeon.level.width(), hero.pos ),
				state.latchReady(), hero.paralysed > 0, HoldVerb.holdOn( hero ) != null, beast.buff( MotherStunned.class ) != null,
				state.clock.pending() );
	}

	//Phase one: she sits caged in the middle of the pond. Nothing happens to her but the seals' lashes; her beam waits for a hero
	//held on a curse tile.
	private boolean caged( SacredBeast beast, PoolState pool ) {
		beast.spendTurn( Actor.TICK );
		//already at half health (a save between a lash and the light moving on, or an older save): the cage is open
		if (beast.HP <= MotherRules.phaseTwoHp( beast.HT )) {
			wake( beast );
			return true;
		}
		goHome( beast );
		Buff.detach( beast, Submerged.class );
		Buff.detach( beast, GuidingLight.Illuminated.class );
		if (!toldCaged && seen( beast )) {
			toldCaged = true;
			GLog.i( Messages.get( CageBeams.class, "caged" ) );
		}
		beams.turn( beast, state.clock );
		return true;
	}

	//She is in the middle of the pond (a save of an older build may have left her swimming elsewhere).
	private void goHome( SacredBeast beast ) {
		int home = SanctuaryLayout.beastCell( LAIR );
		if (beast.pos != home && home >= 0 && Actor.findChar( home ) == null) beast.placeAt( home );
	}

	//Phase one: a seal's lash costs her one chunk. Phase two: blows land as they are, but she cannot die before the last brazier
	//is lit (a killing blow leaves her at 1 HP).
	@Override
	public int adjustDamage( SacredBeast beast, int damage, Object source ) {
		if (state.phaseTwo) {
			PoolState pool = DrownedShrine.pool();
			return MotherRules.floorDamage( damage, beast.HP, pool != null && PurifyRules.allLit( pool.braziersLit ) );
		}
		return MotherRules.phaseOneDamage( damage, beast.HP, beast.HT );
	}

	//A seal's lash that drew blood in phase one moves the light on once the blow that broke the seal has finished.
	@Override
	public void afterDamage( SacredBeast beast, int hpBefore, Object source ) {
		if (state.phaseTwo) return;
		if (lashed || beast.HP >= hpBefore) return;
		lashed = true;
		Actor.add( new Actor() {

			{
				actPriority = VFX_PRIO;
			}

			@Override
			protected boolean act() {
				Actor.remove( this );
				afterTheBlow( beast );
				return true;
			}
		} );
	}

	private void afterTheBlow( SacredBeast beast ) {
		lashed = false;
		PoolState pool = DrownedShrine.pool();
		if (pool == null || !beast.isAlive() || state.phaseTwo) return;
		if (beast.HP <= MotherRules.phaseTwoHp( beast.HT )) {
			wake( beast );
			return;
		}
		pool.advanceLight();
		CageBeams.refreshSeals();
		DrownedShrine.layCurse();
		DrownedShrine.lightUp( pool.litCell( LAIR ) );
	}

	//The lit seal broke: its light lashes her for one chunk of health. This is the only way phase one can hurt her.
	void lash( SacredBeast beast ) {
		lashing = true;
		try {
			beast.damage( 1, new CageBeams.HolyLash() );
		} finally {
			lashing = false;
		}
	}

	//A seal broke: whatever beam was told is cancelled, and the hero has a quiet spell.
	void cancelBeam( SacredBeast beast ) {
		state.clock.afterBreak();
		CageBeams.stopCharging( beast );
	}

	//The game clock was pulled back (Actor.fixTime).
	void fixTime( float decrement ) {
		state.clock.shiftTime( decrement );
	}

	//Her beam's clock (for the glue that lays the first curse set).
	BeamClock beamClock() {
		return state.clock;
	}

	//Half her health is gone: she wakes, the puddles dry up and the curse is hers to use.
	void wake( SacredBeast beast ) {
		if (state.phaseTwo) return;
		state.enterPhaseTwo();
		publish();
		state.clock.afterBreak();
		CageBeams.stopCharging( beast );
		CageBeams.clearSeals();
		BossHealthBar.bleed( true );
		DrownedShrine.clearPuddles();
		if (beast.sprite != null) beast.sprite.hideSleep();
		Purification.placeBraziers();
		GLog.p( Messages.get( CageBeams.class, "cage_gone" ) );
		GLog.w( Messages.get( this, "phase2" ) );
	}

	private static boolean allLit() {
		PoolState pool = DrownedShrine.pool();
		return pool != null && PurifyRules.allLit( pool.braziersLit );
	}

	//True once she has woken (phase two).
	boolean awake() {
		return state.phaseTwo;
	}

	private void hide( SacredBeast beast, boolean hidden ) {
		boolean was = beast.buff( Submerged.class ) != null;
		if (hidden) {
			Buff.affect( beast, Submerged.class );
			if (!was && !toldHidden && seen( beast )) {
				toldHidden = true;
				GLog.w( Messages.get( this, "hidden" ) );
			}
		} else {
			Buff.detach( beast, Submerged.class );
		}
	}

	private static boolean seen( SacredBeast beast ) {
		return beast.sprite != null && Dungeon.level.heroFOV[beast.pos];
	}

	//Holding someone she waits (and drags); free, she swims to the pond cell nearest the hero and grips from there. She never steps
	//onto the stone: her walk mask is the pond.
	@Override
	public boolean hunt( SacredBeast beast, Char enemy, boolean enemyInFOV ) {
		if (!state.phaseTwo) return false;
		if (HoldVerb.heldBy( beast ) != null) {
			beast.spendTurn( Actor.TICK );
			return true;
		}
		Hero hero = Dungeon.hero;
		if (hero == null || !hero.isAlive() || canGripNow( beast ) && Dungeon.level.adjacent( beast.pos, hero.pos )) return false;
		int goal = MotherRules.nearestPondCell( Purification.pondMask( Dungeon.level ), Dungeon.level.width(), hero.pos );
		if (goal >= 0 && goal != beast.pos && beast.stepToward( goal )) return true;
		beast.spendTurn( Actor.TICK );
		return true;
	}

	//Her walk mask is the water of her room only: she never leaves the pond.
	@Override
	public boolean[] walkMask( SacredBeast beast ) {
		return Purification.pondMask( Dungeon.level );
	}

	//She strikes (grips) only a hero standing on edge stone, and not while she is busy.
	@Override
	public boolean canAttack( SacredBeast beast ) {
		return state.phaseTwo && HoldVerb.heldBy( beast ) == null && canGripNow( beast );
	}

	//She rises out of the water for the bite.
	@Override
	public void beforeAttack( SacredBeast beast ) {
		if (beast.buff( Submerged.class ) == null) return;
		Buff.detach( beast, Submerged.class );
		if (!toldSurfaced && seen( beast )) {
			toldSurfaced = true;
			GLog.w( Messages.get( this, "surfaced" ) );
		}
	}

	@Override
	public boolean latchesOnly( SacredBeast beast ) {
		return LampreyRules.latchesInsteadOfStriking();
	}

	//Caged she cannot be struck (only a seal's lash reaches her); in phase two only the water hides her.
	@Override
	public boolean cannotDie( SacredBeast beast ) {
		PoolState pool = DrownedShrine.pool();
		return MotherRules.deathBlocked( state.phaseTwo, pool != null && PurifyRules.allLit( pool.braziersLit ) );
	}

	@Override
	public boolean untouchable( SacredBeast beast ) {
		return MotherRules.untouchable( state.phaseTwo, lashing, beast.buff( Submerged.class ) != null, allLit() );
	}

	@Override
	public int attackProc( SacredBeast beast, Char enemy, int damage ) {
		if (enemy == Dungeon.hero && state.latchReady() && HoldVerb.holdOn( enemy ) == null
				&& HoldVerb.latch( beast, enemy, MotherRules.drainFor( false ) )) {
			dragged = false;
			state.startLatchCooldown();
			GLog.n( Messages.get( this, "latch" ) );
		}
		return damage;
	}

	@Override
	public int defenseProc( SacredBeast beast, Char enemy, int damage ) {
		return damage;
	}

	@Override
	public boolean enraged( SacredBeast beast ) {
		return state.phaseTwo;
	}

	@Override
	public void storeInBundle( Bundle bundle ) {
		state.storeInBundle( bundle );
	}

	@Override
	public void restoreFromBundle( Bundle bundle ) {
		state.restoreFromBundle( bundle );
		publish();
	}
}
