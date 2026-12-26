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

import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.sprites.CharSprite;
import com.watabou.noosa.audio.Sample;
import com.watabou.utils.Random;

//The attack of a lamprey: it rolls to hit as any attack does, but a hit only latches (the attacker's attackProc
//seizes). No damage number, no hit sound, no blood; a miss shows the usual dodge text and sound.
final class LampreyBite {

	private LampreyBite() {}

	static boolean attack( Char attacker, Char enemy, float accMulti ) {
		boolean visible = Dungeon.level.heroFOV[attacker.pos] || Dungeon.level.heroFOV[enemy.pos];
		if (enemy.isInvulnerable( attacker.getClass() )) {
			if (visible && enemy.sprite != null) {
				enemy.sprite.showStatus( CharSprite.POSITIVE, com.shatteredpixel.shatteredpixeldungeon.messages.Messages.get( attacker, "invulnerable" ) );
				Sample.INSTANCE.play( Assets.Sounds.HIT_PARRY, 1f, Random.Float( 0.96f, 1.05f ) );
			}
			return false;
		}
		if (Char.hit( attacker, enemy, accMulti, false )) {
			//the defender's on-hit effects (armour glyphs, essence hooks) still run, with no damage behind them
			int defended = enemy.defenseProc( attacker, LampreyRules.latchDamage() );
			if (LampreyRules.latchProceeds( defended ) && enemy.isAlive() && attacker.isAlive()) {
				attacker.attackProc( enemy, 0 );
			}
			return true;
		}
		if (enemy.sprite != null) enemy.sprite.showStatus( CharSprite.NEUTRAL, enemy.defenseVerb() );
		if (visible) Sample.INSTANCE.play( Assets.Sounds.MISS );
		return false;
	}
}
