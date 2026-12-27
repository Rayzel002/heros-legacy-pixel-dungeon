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
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Amok;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.sprites.BatSprite;
import com.shatteredpixel.shatteredpixeldungeon.sprites.CharSprite;
import com.shatteredpixel.shatteredpixeldungeon.sprites.SnakeSprite;
import com.shatteredpixel.shatteredpixeldungeon.ui.BossHealthBar;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;
import com.watabou.utils.Bundle;
import com.watabou.utils.Random;

//A sacred beast: the boss of one lair. For now every beast is a plain 50 HP, 2-6 damage fighter wearing the
//sprite of a creature we already have; its BeastBehaviour is where slice 3 puts the real fight.
//It drops nothing itself: Sanctuary.onMobDeath lays its two aspect essences. Saved by class name, so never rename this class.
public class SacredBeast extends Mob {

	private static final String KIND = "kind";

	{
		properties.add( Property.BOSS );
		defenseSkill = 6;
		EXP = 10;
		maxLvl = 12;

		HUNTING = new Hunting();
	}

	private BeastKind kind = BeastKind.HORNFATHER;
	private BeastBehaviour behaviour = new PlainMelee();
	//True only while a charge's blow is being struck: it always hits, so the wind-up is the dodge.
	private boolean chargeBlow = false;
	//set while a charge animation runs; its callback calls next(), so this turn must not also walk or gore
	boolean awaitingAnimation = false;

	//Needed by the save system.
	public SacredBeast() {
		setKind( BeastKind.HORNFATHER );
	}

	public SacredBeast( BeastKind kind ) {
		setKind( kind );
	}

	public BeastKind kind() {
		return kind;
	}

	private void setKind( BeastKind kind ) {
		this.kind = kind;
		HP = HT = kind.hp();
		spriteClass = spriteFor( kind );
		if (kind.immuneToBurning()) immunities.add( com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Burning.class );
		//slice 3: choose the behaviour of each beast here
		behaviour = kind == BeastKind.HORNFATHER ? new HornfatherBehaviour()
				: kind == BeastKind.DROWNED_MOTHER ? new MotherBehaviour()
				: kind == BeastKind.SACRED_DEER ? new DeerBehaviour() : new PlainMelee();
	}

	//Stand-in sprites until the beasts are drawn: tick, snake, bat (the deer's own is SacredDeerSprite).
	private static Class<? extends CharSprite> spriteFor( BeastKind kind ) {
		switch (kind) {
			case HORNFATHER: return HornfatherSprite.class;
			case DROWNED_MOTHER: return MotherSprite.class;
			case HORNET_QUEEN: return BrandTickSprite.class;
			case VEILED_SERPENT: return SnakeSprite.class;
			case SACRED_DEER: return SacredDeerSprite.class;
			default: return BatSprite.class;
		}
	}

	@Override
	protected boolean act() {
		if (state == SLEEPING && Dungeon.hero != null) {
			if (dormant()) {
				//Rage's Amok is a negative buff, which would wake a sleeper
				Buff.detach( this, Amok.class );
				spend( TICK );
				return true;
			}
			if (SanctuaryLayout.lockedDoorCell( kind.lair() ) >= 0) wakeForHero();
		}
		if (behaviour.act( this )) return true;
		return super.act();
	}

	//True while the hero has not yet entered the beast's room (only the quarry has one) and the beast sleeps.
	private boolean dormant() {
		return SanctuaryRules.beastStaysDormant( kind.lair(), Dungeon.hero.pos, state == SLEEPING );
	}

	//The hero stepped into the room: the beast wakes at once, as a sleeper that noticed the hero would.
	private void wakeForHero() {
		enemy = Dungeon.hero;
		enemySeen = true;
		notice();
		state = HUNTING;
		target = Dungeon.hero.pos;
		spend( TIME_TO_WAKE_UP );
	}

	//Amok would set the state to HUNTING the moment it attaches, so a dormant beast refuses it.
	@Override
	public boolean add( Buff buff ) {
		if (buff instanceof Amok && Dungeon.hero != null && dormant()) return false;
		return super.add( buff );
	}

	//Rage's roar (and any other beckon) cannot pull a dormant beast out of its sleep.
	@Override
	public void beckon( int cell ) {
		if (Dungeon.hero != null && dormant()) return;
		super.beckon( cell );
	}

	//Shows the boss health bar for this beast, bleeding when it is already enraged (the bar is not saved).
	private void showBossBar() {
		BossHealthBar.assignBoss( this );
		BossHealthBar.bleed( behaviour.enraged( this ) );
	}

	@Override
	public void notice() {
		super.notice();
		if (!BossHealthBar.isAssigned()) {
			showBossBar();
			String line = Messages.get( SacredBeast.class, "notice", Messages.titleCase( name() ) );
			if (sprite != null) sprite.showStatus( CharSprite.WARNING, line );
			GLog.w( line );
		}
	}

	@Override
	public void damage( int dmg, Object src ) {
		if (!BossHealthBar.isAssigned()) showBossBar();
		int before = HP;
		super.damage( behaviour.adjustDamage( this, dmg, src ), src );
		behaviour.afterDamage( this, before, src );
	}

	@Override
	public int damageRoll() {
		return Random.NormalIntRange( kind.minDamage(), kind.maxDamage() );
	}

	@Override
	public int attackSkill( Char target ) {
		return chargeBlow ? INFINITE_ACCURACY : 10;
	}

	//Winded after a charge: no defence for a turn.
	@Override
	public int defenseSkill( Char enemy ) {
		return HornfatherRules.defence( super.defenseSkill( enemy ), Winded.on( this ) );
	}

	@Override
	public int drRoll() {
		return super.drRoll() + Random.NormalIntRange( kind.minArmor(), kind.maxArmor() );
	}

	@Override
	public int attackProc( Char enemy, int damage ) {
		return behaviour.attackProc( this, enemy, super.attackProc( enemy, damage ) );
	}

	@Override
	public int defenseProc( Char enemy, int damage ) {
		return behaviour.defenseProc( this, enemy, super.defenseProc( enemy, damage ) );
	}

	//The Drowned Mother's behaviour, or null for any other beast.
	MotherBehaviour motherBehaviour() {
		return behaviour instanceof MotherBehaviour ? (MotherBehaviour) behaviour : null;
	}

	//The Sacred Deer's behaviour, or null for any other beast.
	DeerBehaviour deerBehaviour() {
		return behaviour instanceof DeerBehaviour ? (DeerBehaviour) behaviour : null;
	}

	@Override
	public void fixTime( float decrement ) {
		super.fixTime( decrement );
		MotherBehaviour mother = motherBehaviour();
		if (mother != null) mother.fixTime( decrement );
		if (behaviour instanceof DeerBehaviour) ( (DeerBehaviour) behaviour ).fixTime( decrement );
	}

	//For the Sacred Deer's behaviour: whether he still sleeps, whether he is stunned, and the order to keep to his stand (an awake
	//deer is always hunting, so no wandering or fleeing state ever walks him).
	boolean asleep() {
		return state == SLEEPING;
	}

	boolean stunned() {
		return paralysed > 0;
	}

	void holdStand() {
		if (state != SLEEPING && state != HUNTING) state = HUNTING;
	}

	//The beast's own time and movement, for its behaviour (Mob's versions are protected).
	void spendTurn( float time ) {
		spend( time );
	}

	//One step toward a cell, costing a turn and moving the sprite, as in Shattered's own Mob.Hunting.
	boolean stepToward( int cell ) {
		int oldPos = pos;
		if (!getCloser( cell )) return false;
		spend( 1 / speed() );
		return moveSprite( oldPos, pos );
	}

	//One step of a swim: moves her and her sprite together, and costs nothing (the caller spends her turn).
	void stepTo( int cell ) {
		int oldPos = pos;
		move( cell );
		if (sprite != null) moveSprite( oldPos, pos );
	}

	//Sets her back on a cell at once, without a walk (her cage, where a save of an older build left her elsewhere).
	void placeAt( int cell ) {
		move( cell, false );
		if (sprite != null) sprite.place( pos );
	}

	//A walkMask beast moves only where its behaviour lets it (the Mother in water), as the Lamprey does.
	@Override
	protected boolean getCloser( int target ) {
		boolean[] mask = behaviour.walkMask( this );
		if (mask == null) return super.getCloser( target );
		if (rooted || HoldVerb.heldBy( this ) != null) return false;
		int step = Dungeon.findStep( this, target, mask, fieldOfView, true );
		if (step == -1) return false;
		move( step );
		return true;
	}

	@Override
	protected boolean getFurther( int target ) {
		boolean[] mask = behaviour.walkMask( this );
		if (mask == null) return super.getFurther( target );
		if (rooted || HoldVerb.heldBy( this ) != null) return false;
		int step = Dungeon.flee( this, target, mask, fieldOfView, true );
		if (step == -1) return false;
		move( step );
		return true;
	}

	@Override
	public float speed() {
		return behaviour.speed( this, super.speed() );
	}

	@Override
	protected boolean canAttack( Char enemy ) {
		return behaviour.canAttack( this ) && super.canAttack( enemy );
	}

	//A latch-only beast takes hold on a landed attack instead of striking.
	@Override
	public boolean attack( Char enemy, float dmgMulti, float dmgBonus, float accMulti ) {
		if (enemy != null && behaviour.latchesOnly( this )) {
			return LampreyBite.attack( this, enemy, accMulti );
		}
		return super.attack( enemy, dmgMulti, dmgBonus, accMulti );
	}

	@Override
	protected boolean doAttack( Char enemy ) {
		behaviour.beforeAttack( this );
		return super.doAttack( enemy );
	}

	//A dead beast lets go of whoever it held. One that cannot die yet (the Mother before the last brazier) stays at 1 HP.
	@Override
	public void die( Object cause ) {
		if (behaviour.cannotDie( this )) {
			HP = 1;
			return;
		}
		HoldVerb.releaseAllBy( this );
		super.die( cause );
	}

	@Override
	public boolean isInvulnerable( Class effect ) {
		return behaviour.untouchable( this ) || super.isInvulnerable( effect );
	}

	//Looks at a cell: the beast will head for it and counts as having seen its enemy.
	void aimAt( int cell ) {
		enemySeen = true;
		target = cell;
	}

	//The charge's blow: it always hits, for the beast's damage plus a bonus.
	void chargeStrike( Char victim, int bonus ) {
		chargeBlow = true;
		try {
			attack( victim, 1f, bonus, 1f );
		} finally {
			chargeBlow = false;
		}
	}

	@Override
	public void updateSpriteState() {
		super.updateSpriteState();
		behaviour.updateSprite( this );
	}

	private class Hunting extends Mob.Hunting {
		@Override
		public boolean act( boolean enemyInFOV, boolean justAlerted ) {
			if (behaviour.hunt( SacredBeast.this, enemy, enemyInFOV )) return true;
			if (awaitingAnimation) {
				awaitingAnimation = false;
				return false;
			}
			return super.act( enemyInFOV, justAlerted );
		}
	}

	//Only the aspects drop, not ordinary loot.
	@Override
	public Item createLoot() {
		return null;
	}

	@Override
	public String name() {
		return Messages.get( this, kind.id() + "_name" );
	}

	@Override
	public String description() {
		return Messages.get( this, kind.id() + "_desc" );
	}

	@Override
	public void storeInBundle( Bundle bundle ) {
		super.storeInBundle( bundle );
		bundle.put( KIND, kind.name() );
		behaviour.storeInBundle( bundle );
	}

	@Override
	public void restoreFromBundle( Bundle bundle ) {
		super.restoreFromBundle( bundle );
		BeastKind saved = BeastKind.HORNFATHER;
		if (bundle.contains( KIND )) {
			try {
				saved = BeastKind.valueOf( bundle.getString( KIND ) );
			} catch (IllegalArgumentException unknown) {
				//a kind from another version: keep the first
			}
		}
		int hp = HP;
		setKind( saved );
		HP = hp;
		behaviour.restoreFromBundle( bundle );
		if (state != SLEEPING) showBossBar();
	}

	//A stunned beetle cannot see a blow coming, so the hero's hit is a surprise hit even on the swing right after
	//the crash, before the beetle has had a turn to notice anyone.
	@Override
	public boolean surprisedBy( Char enemy, boolean attacking ) {
		if (MomentumRules.stunnedSurprise( paralysed > 0, enemy == Dungeon.hero, attacking, enemy.canSurpriseAttack() )) {
			return true;
		}
		return super.surprisedBy( enemy, attacking );
	}
}
