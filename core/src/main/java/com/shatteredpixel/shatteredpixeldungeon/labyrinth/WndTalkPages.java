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

import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.npcs.NPC;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.scenes.PixelScene;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndTitledMessage;
import com.watabou.input.PointerEvent;
import com.watabou.noosa.Game;
import com.watabou.noosa.PointerArea;
import com.watabou.utils.Callback;

import java.util.List;

//One long talk made of short pages: a WndQuest-style window (same portrait and name) that opens the next page when it is
//closed, until the last page, which closes for good. Shattered has no multi-page window, so this chains ordinary windows.
//Each page shows "(n/total)". A tap anywhere or a back press moves on.
public class WndTalkPages extends WndTitledMessage {

	private final NPC npc;
	private final List<String> pages;
	private final int index;
	private final Callback onLastPage;
	private boolean advanced; //one tap can reach both the outside blocker and the tap-anywhere area: move on once

	//Opens page one. onLastPage runs when the last page appears (null for none), so a talk counts as heard in full.
	public WndTalkPages( NPC npc, List<String> pages, Callback onLastPage ) {
		this( npc, pages, 0, onLastPage );
	}

	private WndTalkPages( NPC npc, List<String> pages, int index, Callback onLastPage ) {
		super( npc.sprite(), Messages.titleCase( npc.name() ), pages.size() > 1
				? pages.get( index ) + "\n\n(" + ( index + 1 ) + "/" + pages.size() + ")" : pages.get( index ) );
		this.npc = npc;
		this.pages = pages;
		this.index = index;
		this.onLastPage = onLastPage;
		//a tap anywhere advances, as in WndStory
		PointerArea anywhere = new PointerArea( 0, 0, PixelScene.uiCamera.width, PixelScene.uiCamera.height ) {
			@Override
			protected void onClick( PointerEvent event ) {
				onBackPressed();
			}
		};
		anywhere.camera = PixelScene.uiCamera;
		add( anywhere );
		if (isLast() && onLastPage != null) onLastPage.call();
	}

	private boolean isLast() {
		return index >= pages.size() - 1;
	}

	@Override
	public void onBackPressed() {
		if (advanced) return;
		advanced = true;
		hide();
		if (isLast()) return;
		//the next page opens on the next frame, so the same key press or tap cannot also close it
		Game.runOnRenderThread( new Callback() {
			@Override
			public void call() {
				GameScene.show( new WndTalkPages( npc, pages, index + 1, onLastPage ) );
			}
		} );
	}
}
