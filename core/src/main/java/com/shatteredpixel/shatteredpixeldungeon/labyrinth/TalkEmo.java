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

import com.shatteredpixel.shatteredpixeldungeon.effects.EmoIcon;
import com.shatteredpixel.shatteredpixeldungeon.sprites.CharSprite;
import com.watabou.noosa.Image;
import com.watabou.utils.PointF;
import com.watabou.utils.Random;

//The speech bubble over a townsperson the hero is expected to talk to. Made like Shattered's emotes and placed
//like the alert icon, but it is not a warning, so the sprite's own alert logic leaves it alone.
public class TalkEmo extends EmoIcon {

	private static final String TEXTURE = "interfaces/talk_bubble.png";

	public TalkEmo( CharSprite owner ) {
		super( owner );

		copy( new Image( TEXTURE ) );

		maxSize = 1.2f;
		timeScale = 0.6f;

		scale.set( Random.Float( 1, maxSize ) );

		x = owner.x + owner.width - width / 2;
		y = owner.y - height;
	}

	@Override
	protected PointF centerPoint() {
		//up and left, and centers at the bottom-left
		return new PointF( 2.5f + 0.25f * width(), 2.5f + 0.75f * height() );
	}

	//Shows the bubble on the sprite, unless it already shows one (it is reused, so its motion does not restart).
	public static void show( CharSprite sprite ) {
		synchronized (EmoIcon.class) {
			if (sprite.emo instanceof TalkEmo) return;
			if (sprite.emo != null) sprite.emo.killAndErase();
			sprite.emo = new TalkEmo( sprite );
			sprite.emo.visible = sprite.visible;
		}
	}

	public static void hide( CharSprite sprite ) {
		synchronized (EmoIcon.class) {
			if (sprite.emo instanceof TalkEmo) {
				sprite.emo.killAndErase();
				sprite.emo = null;
			}
		}
	}
}
