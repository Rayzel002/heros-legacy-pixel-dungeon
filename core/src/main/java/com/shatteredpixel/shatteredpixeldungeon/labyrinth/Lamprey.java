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
import com.shatteredpixel.shatteredpixeldungeon.actors.blobs.Electricity;
import com.shatteredpixel.shatteredpixeldungeon.actors.blobs.Freezing;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.BlobImmunity;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Burning;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob;
import com.shatteredpixel.shatteredpixeldungeon.items.Heap;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.levels.Level;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;
import com.watabou.utils.Bundle;
import java.util.ArrayList;
import com.watabou.utils.PathFinder;
import com.watabou.utils.Random;

//Sewer Lamprey: lurks in water and latches onto the hero (HOLD), draining health until the hero breaks free.
//Not a Piranha, so it adds no piranha kills and does not die the moment it leaves water; it just takes damage.
//Saved by class name, so never rename this class.
public class Lamprey extends Mob {

	private static final String LATCH_CD = "latch_cd";
	private static final String EAT_LEFT = "eat_left";
	private static final String LURE_LEFT = "lure_left";
	private static final String MEAL_POS = "meal_pos";
	private static final String LET_GO_LEFT = "let_go_left";

	{
		spriteClass = LampreySprite.class;

		HP = HT = 14;
		defenseSkill = 5;

		EXP = 4;
		maxLvl = 9;

		SLEEPING = new Sleeping();
		WANDERING = new Wandering();
		HUNTING = new Hunting();
		state = SLEEPING;

		for (Class c : new BlobImmunity().immunities()) {
			if (c != Electricity.class && c != Freezing.class) {
				immunities.add( c );
			}
		}
		immunities.add( Burning.class );
	}

	//Turns left before it may latch again; counts down only while it holds nothing.
	private int latchCooldown = 0;
	//Turns left of a meal and the cell of the heap it eats from; it ignores everything while it eats.
	private int eatLeft = 0;
	private int mealPos = -1;
	//The holder's countdown to letting go for food in reach (LampreyRules.letGoTick); 0 while none is in reach.
	private int letGoLeft = 0;
	//Turns left in which a thrown meal keeps it from lurking; luring is true only inside lure().
	private int lureLeft = 0;
	private boolean luring = false;

	//Out of water it takes damage each turn. It marks that damage source.
	private static class Stranded {
	}

	@Override
	protected boolean act() {
		if (!Dungeon.level.water[pos] && !flying) {
			damage( LampreyRules.landDamage( HT ), new Stranded() );
			if (!isAlive()) return true;
		}
		if (latchCooldown > 0 && HoldVerb.heldBy( this ) == null) latchCooldown--;
		if (eatLeft > 0) {
			Heap meal = Dungeon.level.heaps.get( mealPos );
			if (LampreyRules.mealGoesOn( eatLeft, isBait( meal ) )) {
				if (LampreyRules.finishesMeal( eatLeft )) takeOne( meal );
				eatLeft--;
				spend( TICK );
				return true;
			}
			eatLeft = 0; //someone else finished it
		}
		if (LampreyRules.seeksFood( rooted, paralysed > 0 ) && seekFood()) return true;
		if (lureLeft > 0) lureLeft--;
		else if (paralysed <= 0 && lurk()) return true;
		return super.act();
	}

	//A thrown meal landed within LURE_RADIUS of it (LampreyCounters): it heads for the food and does not lurk back for a few
	//turns. Mob.beckon is what Noisemaker and AlarmTrap use. A holder does not let go here: seekFood does that, a turn later.
	void lure( int cell ) {
		lureLeft = LampreyRules.LURE_TURNS;
		luring = true;
		beckon( cell );
		luring = false;
	}

	//Beckoned by food, not alarmed by an enemy: no '!' over its head.
	@Override
	public void notice() {
		if (!luring) super.notice();
	}

	//Whether it spent its turn lurking instead of hunting; the sewer lamprey never does (the brood override this).
	protected boolean lurk() {
		return false;
	}

	//Food lying in water within reach (LampreyRules) pulls it away from everything else: a holder keeps its hold
	//RELEASE_TURNS and then lets go; it swims to the heap and eats beside or on it. True when it spent its turn on the food;
	//false leaves the turn to its usual AI.
	private boolean seekFood() {
		Level level = Dungeon.level;
		int countdown = letGoLeft;
		letGoLeft = 0; //stays 0 unless food is still in reach below
		//cheap look first: nothing needs working out unless some food lies in water
		ArrayList<Heap> bait = new ArrayList<>();
		for (Heap heap : level.heaps.valueList()) {
			if (isBait( heap )) bait.add( heap );
		}
		if (bait.isEmpty()) return false;
		if (fieldOfView == null || fieldOfView.length != level.length()) fieldOfView = new boolean[level.length()];
		level.updateFieldOfView( this, fieldOfView );
		boolean[] mask = swimMask();
		PathFinder.buildDistanceMap( pos, mask, LampreyRules.FOOD_RANGE );
		for (int i = bait.size() - 1; i >= 0; i-- ) {
			if (!fieldOfView[bait.get( i ).pos]) bait.remove( i );
		}
		int[] distances = new int[bait.size()];
		for (int i = 0; i < distances.length; i++) distances[i] = PathFinder.distance[bait.get( i ).pos];
		int nearest = LampreyRules.nearestBait( distances );
		if (nearest < 0) return false;
		Heap food = bait.get( nearest );
		if (HoldVerb.heldBy( this ) != null) {
			//food in the swarm radius but out of its own reach: it keeps its grip
			if (!LampreyRules.holderLetsGoFor( distances[nearest] )) return false;
			//a moment first: it keeps its hold (and drains) until the countdown runs out
			letGoLeft = LampreyRules.letGoTick( countdown );
			if (!LampreyRules.letsGoNow( letGoLeft )) return false;
			letGoLeft = 0;
			//food in reach frees the hero even when the crowd leaves it no free step toward the heap
			letGoForFood();
		}
		if (LampreyRules.eatsFrom( level.distance( pos, food.pos ) )) {
			startMeal( food );
			return true;
		}
		int step = Dungeon.findStep( this, food.pos, mask, fieldOfView, true );
		if (step == -1) {
			//the eaters crowd every way in: it hovers near the meal and waits its turn instead of going back to hunting
			spend( TICK );
			return true;
		}
		move( step );
		spend( 1 / speed() );
		return true;
	}

	//A heap a lamprey would eat from: an ordinary heap lying in water with food on top.
	private static boolean isBait( Heap heap ) {
		if (heap == null || heap.type != Heap.Type.HEAP) return false;
		Item top = heap.peek();
		return top != null && Dungeon.level.water[heap.pos] && LampreyRules.isBait( top.getClass() );
	}

	private void letGoForFood() {
		Char held = HoldVerb.heldBy( this );
		if (!LampreyRules.releasesHold( held != null, true )) return;
		HoldVerb.release( held );
		if (held == Dungeon.hero) GLog.p( Messages.get( this, "lets_go" ) );
	}

	//It starts gnawing at the heap: the food stays there, visible, for MEAL_TURNS, and others beside it may share it.
	private void startMeal( Heap food ) {
		mealPos = food.pos;
		eatLeft = LampreyRules.MEAL_TURNS;
		if (Dungeon.level.heroFOV[pos]) GLog.i( Messages.get( this, "eats" ) );
		spend( TICK );
	}

	//The meal's last turn: one item comes off the heap (one off a stack).
	private void takeOne( Heap food ) {
		Item top = food.peek();
		if (top.quantity() > 1) {
			top.quantity( top.quantity() - 1 );
			if (food.sprite != null) food.sprite.view( food ).place( food.pos );
		} else {
			food.remove( top );
		}
	}

	@Override
	public float speed() {
		return super.speed() * LampreyRules.SPEED;
	}

	//The cells it may swim into; the brood keep off the nave's causeway.
	protected boolean[] swimMask() {
		boolean[] mask = new boolean[Dungeon.level.length()];
		for (int cell = 0; cell < mask.length; cell++) {
			mask[cell] = LampreyRules.swimsIn( Dungeon.level.water[cell], Dungeon.level.passable[cell], isProtected( cell ) );
		}
		return mask;
	}

	//True for a cell this kind of lamprey never enters: in the Mother's lair, her own room (the nave water is all the brood have).
	protected boolean isProtected( int cell ) {
		int lair = SanctuaryRules.lairOf( Dungeon.depth, Dungeon.branch );
		return lair == 1 && LampreyRules.forbiddenCell( false, SanctuaryLayout.inBeastRoom( lair, cell ) );
	}

	@Override
	public int damageRoll() {
		return LampreyRules.biteDamage();
	}

	@Override
	public int attackSkill( Char target ) {
		return 12;
	}

	//Its attack is the latch: a landed one shows no hit, only the hold.
	@Override
	public boolean attack( Char enemy, float dmgMulti, float dmgBonus, float accMulti ) {
		if (enemy == null) return false;
		return LampreyBite.attack( this, enemy, accMulti );
	}

	@Override
	public int drRoll() {
		return super.drRoll() + Random.NormalIntRange( 0, 1 );
	}

	//Stone islands and the causeway are safe ground: no lamprey starts a hold on a hero there.
	private static boolean onSafeGround( int cell ) {
		if (SanctuaryLayout.isIsland( SanctuaryRules.lairOf( Dungeon.depth, Dungeon.branch ), cell )) return true;
		Causeway causeway = DrownedShrine.causeway();
		return causeway != null && causeway.contains( cell );
	}

	@Override
	protected boolean canAttack( Char enemy ) {
		return HoldVerb.heldBy( this ) == null && lureLeft <= 0 && LampreyRules.latchAllowed( enemy == Dungeon.hero && onSafeGround( enemy.pos ) )
				&& super.canAttack( enemy );
	}

	@Override
	public int attackProc( Char enemy, int damage ) {
		damage = super.attackProc( enemy, damage );
		if (enemy == Dungeon.hero && LampreyRules.mayLatch( latchCooldown, lureLeft ) && HoldVerb.holdOn( enemy ) == null
				&& HoldVerb.latch( this, enemy, LampreyRules.DRAIN )) {
			latchCooldown = LampreyRules.LATCH_COOLDOWN;
			GLog.n( Messages.get( this, "latch" ) );
		}
		return damage;
	}

	@Override
	public void die( Object cause ) {
		HoldVerb.releaseAllBy( this );
		super.die( cause );
	}

	@Override
	public float spawningWeight() {
		return 0;
	}

	@Override
	public boolean reset() {
		return true;
	}

	@Override
	protected boolean getCloser( int target ) {
		if (rooted || HoldVerb.heldBy( this ) != null) return false;
		int step = Dungeon.findStep( this, target, swimMask(),
				fieldOfView, true );
		if (step != -1) {
			move( step );
			return true;
		}
		return false;
	}

	@Override
	protected boolean getFurther( int target ) {
		if (rooted || HoldVerb.heldBy( this ) != null) return false;
		int step = Dungeon.flee( this, target, swimMask(),
				fieldOfView, true );
		if (step != -1) {
			move( step );
			return true;
		}
		return false;
	}

	@Override
	public void storeInBundle( Bundle bundle ) {
		super.storeInBundle( bundle );
		bundle.put( LATCH_CD, latchCooldown );
		bundle.put( EAT_LEFT, eatLeft );
		bundle.put( LURE_LEFT, lureLeft );
		bundle.put( MEAL_POS, mealPos );
		bundle.put( LET_GO_LEFT, letGoLeft );
	}

	@Override
	public void restoreFromBundle( Bundle bundle ) {
		super.restoreFromBundle( bundle );
		latchCooldown = bundle.getInt( LATCH_CD );
		eatLeft = bundle.getInt( EAT_LEFT );
		lureLeft = bundle.getInt( LURE_LEFT );
		mealPos = bundle.contains( MEAL_POS ) ? bundle.getInt( MEAL_POS ) : -1;
		letGoLeft = bundle.getInt( LET_GO_LEFT );
	}

	//like a piranha, it only notices an enemy it can reach through water
	private class Sleeping extends Mob.Sleeping {
		@Override
		public boolean act( boolean enemyInFOV, boolean justAlerted ) {
			return super.act( reachable( enemyInFOV ), justAlerted );
		}
	}

	private class Wandering extends Mob.Wandering {
		@Override
		public boolean act( boolean enemyInFOV, boolean justAlerted ) {
			return super.act( reachable( enemyInFOV ), justAlerted );
		}
	}

	private class Hunting extends Mob.Hunting {
		@Override
		public boolean act( boolean enemyInFOV, boolean justAlerted ) {
			return super.act( reachable( enemyInFOV ), justAlerted );
		}
	}

	private boolean reachable( boolean enemyInFOV ) {
		if (!enemyInFOV) return false;
		PathFinder.buildDistanceMap( enemy.pos, swimMask(), viewDistance );
		return PathFinder.distance[pos] != Integer.MAX_VALUE;
	}
}
