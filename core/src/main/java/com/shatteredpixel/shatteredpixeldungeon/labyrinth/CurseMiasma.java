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
import com.shatteredpixel.shatteredpixeldungeon.actors.blobs.Blob;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.effects.BlobEmitter;
import com.shatteredpixel.shatteredpixeldungeon.effects.Speck;
import com.shatteredpixel.shatteredpixeldungeon.effects.particles.ShadowParticle;
import com.shatteredpixel.shatteredpixeldungeon.levels.Level;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;
import com.watabou.noosa.particles.Emitter;
import com.watabou.utils.Bundle;
import com.watabou.utils.Random;

//The curse gas of the Mother's nave (MiasmaRules): three vents on the causeway, a seven-tick rhythm. One blob holds the gas, the
//vent list and the clock, so there is no race between a vent and its gas; the clock is counted here, not in Actor time. The gas
//does not spread: each tick it hurts, then thins by one. A thrown Purity clears a vent for the rest of the arrival (clear), and a
//drunk one makes the drinker immune (BlobImmunity lists this class, the one upstream line marked "Labyrinth hook").
//Saved by class name, so never rename this class.
public class CurseMiasma extends Blob implements Hero.Doom {

	private static final String VENTS = "dm_vents";
	private static final String ON = "dm_vent_on";
	private static final String CLOCK = "dm_tick";
	private static final String GAS = "dm_gas";

	//the lair's size is fixed, so the gas is sized without asking a level
	private static final int SIZE = SanctuaryLayout.lairWidth( 1 ) * SanctuaryLayout.lairHeight( 1 );

	private int[] vents = new int[0];
	private boolean[] on = new boolean[0];
	private int tick = 0;

	public CurseMiasma() {
		cur = new int[SIZE];
		off = new int[SIZE];
	}

	//Called on every real arrival (after the causeway is rolled, before the actors are gathered, so the scene shows it) and
	//whenever the lair is armed again: the level gets this blob, with these vents and the clock at its start.
	static CurseMiasma arm( Level level, int[] ventCells ) {
		CurseMiasma blob = (CurseMiasma) level.blobs.get( CurseMiasma.class );
		if (blob == null) {
			blob = new CurseMiasma();
			level.blobs.put( CurseMiasma.class, blob );
		}
		blob.reset( ventCells );
		return blob;
	}

	//The Mother is down or the saint is free: no vents, no gas, nothing published.
	static void disarm( Level level ) {
		Blob blob = level == null ? null : level.blobs.get( CurseMiasma.class );
		if (blob instanceof CurseMiasma) ( (CurseMiasma) blob ).reset( new int[0] );
	}

	//New vents (all on), the clock at its start, no gas.
	void reset( int[] ventCells ) {
		vents = ventCells.clone();
		on = new boolean[vents.length];
		java.util.Arrays.fill( on, true );
		tick = 0;
		java.util.Arrays.fill( cur, 0 );
		java.util.Arrays.fill( off, 0 );
		refresh();
		publish();
	}

	int tick() {
		return tick;
	}

	int[] ventCells() {
		return vents.clone();
	}

	boolean ventOn( int index ) {
		return index >= 0 && index < on.length && on[index];
	}

	//The cells of the vents still on, for what is drawn.
	private int[] armedVentCells() {
		int[] found = new int[vents.length];
		int n = 0;
		for (int i = 0; i < vents.length; i++) if (on[i]) found[n++] = vents[i];
		return java.util.Arrays.copyOf( found, n );
	}

	private boolean anyOn() {
		for (boolean b : on) if (b) return true;
		return false;
	}

	//One tick of the clock: every vent whose phase is the puff fills its cloud.
	void tickClock() {
		tick++;
		for (int i = 0; i < vents.length; i++) {
			if (!on[i] || !MiasmaRules.puffs( MiasmaRules.phase( tick, i ) )) continue;
			for (int cell : MiasmaRules.cloud( vents[i] )) cur[cell] = MiasmaRules.gasDuring( cur[cell], true );
		}
	}

	//After the damage: the gas thins by one.
	void decay() {
		for (int i = 0; i < cur.length; i++) {
			if (cur[i] > 0) cur[i] = MiasmaRules.gasAfter( cur[i] );
		}
	}

	//The cloud cells of the vents that puff on the next tick: what the bubbles show.
	int[] warnCells() {
		int[] found = new int[9 * vents.length];
		int n = 0;
		for (int i = 0; i < vents.length; i++) {
			if (!on[i] || !MiasmaRules.warns( MiasmaRules.phase( tick, i ) )) continue;
			for (int cell : MiasmaRules.cloud( vents[i] )) found[n++] = cell;
		}
		return java.util.Arrays.copyOf( found, n );
	}

	//The volume is the gas plus one while any vent is on: the Potion of Purity only looks at blobs with volume, and a vent between
	//puffs has no gas. The drawn area is the cells that hold gas.
	private void refresh() {
		int sum = 0;
		area.setEmpty();
		int w = SanctuaryLayout.lairWidth( 1 );
		for (int cell = 0; cell < cur.length; cell++) {
			if (cur[cell] > 0) {
				sum += cur[cell];
				area.union( cell % w, cell / w );
			}
		}
		volume = sum + ( anyOn() ? 1 : 0 );
	}

	private void publish() {
		MotherView.publishVents( armedVentCells(), warnCells() );
	}

	@Override
	public boolean act() {
		spend( TICK );
		if (vents.length == 0) return true;
		tickClock();
		hurt();
		decay();
		refresh();
		publish();
		return true;
	}

	//Whoever stands in the gas takes the damage, unless immune (a drunk Purity, the brood).
	private void hurt() {
		if (Dungeon.level == null) return;
		for (int i = 0; i < vents.length; i++) {
			if (!on[i]) continue;
			for (int cell : MiasmaRules.cloud( vents[i] )) {
				Char ch = cur[cell] > 0 ? Actor.findChar( cell ) : null;
				if (ch != null && !ch.isImmune( getClass() )) ch.damage( MiasmaRules.DAMAGE, this );
			}
		}
	}

	//A thrown Purity clears the cell. Reaching a vent's own cell shuts that vent for the rest of the arrival and clears its cloud.
	@Override
	public void clear( int cell ) {
		for (int i = 0; i < vents.length; i++) {
			if (vents[i] != cell || !on[i]) continue;
			on[i] = false;
			for (int c : MiasmaRules.cloud( vents[i] )) cur[c] = 0;
		}
		if (cell >= 0 && cell < cur.length) cur[cell] = 0;
		refresh();
		publish();
	}

	@Override
	public void use( BlobEmitter emitter ) {
		super.use( emitter );
		emitter.pour( WISPS, 0.2f );
	}

	//The same wisps as the cursed water: mostly the big curse wisps, some shadow, a bubble now and then.
	private static final Emitter.Factory WISPS = new Emitter.Factory() {
		@Override
		public void emit( Emitter emitter, int index, float x, float y ) {
			int roll = Random.Int( 10 );
			if (roll < 6) {
				CurseWispParticle.FACTORY.emit( emitter, index, x, y );
			} else if (roll < 9) {
				ShadowParticle.CURSE.emit( emitter, index, x, y );
			} else {
				Speck.factory( Speck.BUBBLE ).emit( emitter, index, x, y );
			}
		}
	};

	@Override
	public String tileDesc() {
		return Messages.get( this, "desc" );
	}

	@Override
	public void onDeath() {
		Dungeon.fail( this );
		GLog.n( Messages.get( this, "ondeath" ) );
	}

	//The gas is saved whole by this class (the base class saves it only as a trimmed run, and needs a level to do it).
	@Override
	public void storeInBundle( Bundle bundle ) {
		int kept = volume;
		volume = 0;
		try {
			super.storeInBundle( bundle );
		} finally {
			volume = kept;
		}
		bundle.put( VENTS, vents );
		bundle.put( ON, on );
		bundle.put( CLOCK, tick );
		bundle.put( GAS, cur );
	}

	@Override
	public void restoreFromBundle( Bundle bundle ) {
		super.restoreFromBundle( bundle );
		vents = bundle.contains( VENTS ) ? bundle.getIntArray( VENTS ) : new int[0];
		on = bundle.contains( ON ) ? bundle.getBooleanArray( ON ) : new boolean[0];
		if (on.length != vents.length) {
			on = new boolean[vents.length];
			java.util.Arrays.fill( on, true );
		}
		tick = bundle.getInt( CLOCK );
		cur = new int[SIZE];
		off = new int[SIZE];
		if (bundle.contains( GAS )) {
			int[] gas = bundle.getIntArray( GAS );
			System.arraycopy( gas, 0, cur, 0, Math.min( gas.length, SIZE ) );
		}
		refresh();
		publish();
	}
}
