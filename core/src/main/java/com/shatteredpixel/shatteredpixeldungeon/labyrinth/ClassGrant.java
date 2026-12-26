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

import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClass;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.sprites.CharSprite;
import com.shatteredpixel.shatteredpixeldungeon.sprites.HeroSprite;
import com.shatteredpixel.shatteredpixeldungeon.ui.StatusPane;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;

//The hero inherits a class from the core beast: the class, its talents, the title and the look change at once.
class ClassGrant {

	static void become( Hero hero, HeroClass cls ) {
		hero.heroClass = cls;
		Labyrinth.start.classChosen = true;
		Labyrinth.start.classGrantLevel = hero.lvl;
		StartKit.clearTalents( hero );
		Talent.initClassTalents( hero );
		if (hero.sprite instanceof HeroSprite) ( (HeroSprite) hero.sprite ).disguise( cls );
		GameScene.updateAvatar();
		if (hero.talentPointsAvailable( 1 ) > 0) StatusPane.talentBlink = 10f;
		//on an arrival the sprite may still belong to the old scene: show the title only when it is on a live scene
		if (hero.sprite != null && hero.sprite.parent != null && hero.sprite.visible) hero.sprite.showStatus( CharSprite.POSITIVE, cls.title() );
		GLog.p( Messages.get( ClassGrant.class, "became", cls.title() ) );
	}
}
