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
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.scenes.PixelScene;
import com.shatteredpixel.shatteredpixeldungeon.ui.RenderedTextBlock;
import com.shatteredpixel.shatteredpixeldungeon.ui.TalentButton;
import com.watabou.noosa.ui.Component;

//The talents tab of a hero with no class is empty (the start kit clears every tier), so nothing says when talents
//begin. This puts that line where the locked tiers' text would be. Talents count levels since the class is
//inherited (ClassLevelRules), so there is no count to show.
public class ClasslessTalents {

	//TalentsPane hook: the text for the blocked area of the upgrade tab. Returns the pane's own text block unless
	//the hero is classless, then a block saying talents start with the class (the current block is reused when there is one).
	public static RenderedTextBlock block( TalentButton.Mode mode, Component content, RenderedTextBlock current ) {
		if (mode != TalentButton.Mode.UPGRADE || Dungeon.hero == null
				|| !StartRules.isClassless( Labyrinth.start.classChosen )) {
			return current;
		}
		String text = Messages.get( ClasslessTalents.class, "waiting" );
		if (current == null) {
			current = PixelScene.renderTextBlock( text, 6 );
			content.add( current );
		} else {
			current.text( text );
		}
		return current;
	}
}
