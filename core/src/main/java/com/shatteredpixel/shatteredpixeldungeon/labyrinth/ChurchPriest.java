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
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.items.Heap;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.PotionOfPurity;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.ui.Window;
import com.watabou.utils.Bundle;
import com.watabou.utils.Callback;

import java.util.ArrayList;
import java.util.List;

//A priest of the drowned saint's church, who keeps watch in the nave of the Mother's lair. He tells the hero how the
//fight is won, as one chained talk of short pages (PriestTalk, WndTalkPages) that replays from page one on every talk, with the talk bubble
//over him until the stage has been heard in full.
//His words follow the fight: before the kill, after it, and once the saint is free. He also hands over the lair's one sacred Purity,
//once per arrival (PurityGift). He never fights.
//Saved by class name, so never rename this class.
public class ChurchPriest extends TownNpc {

	private static final String TALKED = "talked";
	private static final String HEARD_STAGE = "heard_stage";
	private static final String HEARD_PAGES = "heard_pages";
	private static final String GIFTED = "gifted";
	private static final String PARAGRAPH = "\n\n";

	{
		spriteClass = ChurchPriestSprite.class;
	}


	//the stage of the fight he last told in full, and its page count then (the stage counts as heard when all its pages were)
	private PriestTalk.Stage heardStage = PriestTalk.Stage.BEFORE;
	private int heardPages = 0;
	//the texts of the talk now opening (not saved: the window opens right after onTalk)
	private List<String> talkPages = null;
	private PriestTalk.Stage talkStage = PriestTalk.Stage.BEFORE;

	//the Purity was handed over on this arrival (rolled back by LairLevel.rollCauseway on the next one)
	private boolean gifted = false;
	//the talk now opening came with a bottle (not saved: the window opens right after onTalk)
	private boolean giving = false;

	boolean gifted() {
		return gifted;
	}

	void markGifted() {
		gifted = true;
	}

	void resetGift() {
		gifted = false;
	}

	@Override
	protected void onTalk() {
		giving = PurityGift.gives( motherAlive(), gifted, holdsPurity() );
		talkStage = stage();
		talkPages = new ArrayList<>();
		for (List<String> keys : PriestTalk.pages( talkStage, giving, Labyrinth.start.bladeOutcome )) {
			StringBuilder text = new StringBuilder();
			for (String key : keys) {
				if (text.length() > 0) text.append( PARAGRAPH );
				text.append( Messages.get( this, key ) );
			}
			talkPages.add( text.toString() );
		}
		if (!giving) return;
		gifted = true;
		Item potion = StartItems.make( "PotionOfPurity" );
		potion.identify();
		if (!potion.collect()) Dungeon.level.drop( potion, Dungeon.hero.pos ).sprite.drop();
		//collect() does not run the pickup hook, so the bottle's hint is told here
		if (Dungeon.level instanceof LairLevel) ( (LairLevel) Dungeon.level ).tellPurity();
	}

	//One long talk: the pages open one after another, and reaching the last one counts the stage as heard.
	@Override
	protected Window talkWindow() {
		final PriestTalk.Stage told = talkStage;
		return new WndTalkPages( this, talkPages, new Callback() {
			@Override
			public void call() {
				heardStage = told;
				heardPages = PriestTalk.pageCount( told );
				refreshAlert();
			}
		} );
	}

	@Override
	protected boolean wantsTalk() {
		return PriestTalk.alert( PurityGift.gives( motherAlive(), gifted, holdsPurity() ), heardStage, heardPages, stage() );
	}

	//Where the fight stands: she lives, she is down, or the saint is free.
	private static PriestTalk.Stage stage() {
		PoolState pool = DrownedShrine.pool();
		return PriestTalk.stage( pool != null && pool.downCell >= 0, Labyrinth.start.saintFreed );
	}

	//She lives and the water is still cursed (the pool's own record; nothing searches the mobs).
	private static boolean motherAlive() {
		PoolState pool = DrownedShrine.pool();
		return pool != null && MiasmaRules.armed( pool.downCell < 0, pool.purified );
	}

	private static boolean holdsPurity() {
		Hero hero = Dungeon.hero;
		int pack = hero == null ? 0 : hero.belongings.getAllItems( PotionOfPurity.class ).size();
		int floor = 0;
		if (Dungeon.level != null) {
			for (Heap heap : Dungeon.level.heaps.valueList()) {
				for (Item item : heap.items) if (item instanceof PotionOfPurity) floor++;
			}
		}
		return PurityGift.held( pack, floor );
	}

	@Override
	public void storeInBundle( Bundle bundle ) {
		super.storeInBundle( bundle );
		bundle.put( HEARD_STAGE, heardStage.ordinal() );
		bundle.put( HEARD_PAGES, heardPages );
		bundle.put( GIFTED, gifted );
	}

	@Override
	public void restoreFromBundle( Bundle bundle ) {
		super.restoreFromBundle( bundle );
		if (bundle.contains( HEARD_PAGES )) {
			heardStage = PriestTalk.Stage.values()[Math.min( bundle.getInt( HEARD_STAGE ), PriestTalk.Stage.values().length - 1 )];
			heardPages = bundle.getInt( HEARD_PAGES );
		} else if (bundle.contains( TALKED ) && bundle.getBoolean( TALKED )) {
			//a save from before the pages: the hero had heard the one long talk
			heardStage = PriestTalk.Stage.BEFORE;
			heardPages = PriestTalk.pageCount( PriestTalk.Stage.BEFORE );
		}
		gifted = bundle.getBoolean( GIFTED );
	}
}
