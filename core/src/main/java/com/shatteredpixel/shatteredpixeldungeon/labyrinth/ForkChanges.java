/*
 * Pixel Dungeon
 * Copyright (C) 2012-2015 Oleg Dolya
 *
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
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

import com.shatteredpixel.shatteredpixeldungeon.Chrome;
import com.shatteredpixel.shatteredpixeldungeon.ShatteredPixelDungeon;
import com.shatteredpixel.shatteredpixeldungeon.scenes.ChangesScene;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSprite;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSpriteSheet;
import com.shatteredpixel.shatteredpixeldungeon.ui.Icons;
import com.shatteredpixel.shatteredpixeldungeon.ui.StyledButton;
import com.shatteredpixel.shatteredpixeldungeon.ui.Window;
import com.shatteredpixel.shatteredpixeldungeon.ui.changelist.ChangeButton;
import com.shatteredpixel.shatteredpixeldungeon.ui.changelist.ChangeInfo;
import com.watabou.noosa.Image;
import com.watabou.noosa.NinePatch;
import com.watabou.utils.ColorMath;

import java.util.ArrayList;

//This fork's own page on the Changes screen. The screen opens here; Shattered's history is one tab away, untouched.
//Entries follow v4_X_Changes: a major title, then one ChangeButton per topic, text written in place
//(Shattered does not translate its changes). Tabs follow ChangesScene.setupChangesSelectionButton.
//Keep it true: it must say what the fork changes today, in few words.
public class ForkChanges {

	//ChangesScene.changesSelected value for this page. Shattered's own pages count up from 0,
	//so a negative value can never clash with a page Shattered adds later
	public static final int PAGE = -1;

	private static final float TAB_HEIGHT = 15;
	//the tab that is not open keeps its colour, darkened to this share
	private static final float UNSELECTED_SHADE = 0.55f;
	//the crane badge is drawn for the dark About screen and is dim beside Shattered's change icons
	private static final float BADGE_BRIGHTNESS = 1.5f;

	public static void addAllChanges( ArrayList<ChangeInfo> changeInfos ){

		add_Fork_Info(changeInfos);
		add_v0_1_Changes(changeInfos);
	}

	public static void add_Fork_Info( ArrayList<ChangeInfo> changeInfos ) {

		ChangeInfo changes = new ChangeInfo("Hero's Legacy", true, "");
		changes.hardlight(Window.TITLE_COLOR);
		changeInfos.add(changes);

		Image badge = Icons.CRANE_DEV.get();
		badge.brightness(BADGE_BRIGHTNESS);
		changes.addButton( new ChangeButton( badge, "About This Fork",
				"Hero's Legacy is a fork of Shattered Pixel Dungeon that tries a different game on the same dungeon: **expeditions from a town, with one hero who persists until the town falls.**\n" +
				"\n" +
				"It is an experiment and is unfinished. Things change often, saves may break, and nothing here is balanced yet.\n" +
				"\n" +
				"Based on Shattered Pixel Dungeon v4.0.4. Its full history is under the **Shattered** tab."));

		changes.addButton( new ChangeButton( Icons.WARNING.get(), "Bugs and Feedback",
				"Please report bugs for this fork on its GitHub page, which is linked on the About screen.\n" +
				"\n" +
				"**Do not report them to Shattered's developer.** This fork is not made or endorsed by him."));
	}

	public static void add_v0_1_Changes( ArrayList<ChangeInfo> changeInfos ) {

		ChangeInfo changes = new ChangeInfo("v0.1", true, "");
		changes.hardlight(Window.TITLE_COLOR);
		changeInfos.add(changes);

		changes.addButton( new ChangeButton( new ItemSprite(ItemSpriteSheet.CROWN), "What's Different",
				"**-** A **town** on the surface, with dives into Shattered's dungeon and a return home\n" +
				"**-** One hero's life is the run. **Death costs ground** instead of ending the save at once\n" +
				"**-** **Essences** taken from monsters\n" +
				"**-** Hand-made boss fights against **sacred beasts**"));
	}

	//Two tabs above the list, on every page: this fork's page, and Shattered's history (its own version tabs stay
	//below the list, untouched). The list panel moves down and shrinks by the tabs' height to make room.
	public static void addTopTabs( ChangesScene scene, NinePatch panel ){
		float top = panel.y;
		panel.y += TAB_HEIGHT - 1;
		panel.size( panel.width(), panel.height() - (TAB_HEIGHT - 1) );

		boolean onFork = ChangesScene.changesSelected == PAGE;
		float half = panel.width() / 2f;
		addTab(scene, PAGE, "Hero's Legacy", panel.x, top, half, Window.TITLE_COLOR, onFork);
		addTab(scene, 0, "Shattered", panel.x + half, top, half, Window.SHPX_COLOR, !onFork);
	}

	private static void addTab( ChangesScene scene, final int page, String text, float left, float top, float width, int color, final boolean selected ){
		StyledButton button = new StyledButton(Chrome.Type.GREY_BUTTON_TR, text, 8){
			@Override
			protected void onClick() {
				super.onClick();
				if (!selected) {
					ChangesScene.changesSelected = page;
					ShatteredPixelDungeon.seamlessResetScene();
				}
			}
		};
		button.textColor( selected ? color : ColorMath.interpolate( 0x000000, color, UNSELECTED_SHADE ) );
		button.setRect(left, top, width, TAB_HEIGHT);
		scene.add(button);
	}

}
