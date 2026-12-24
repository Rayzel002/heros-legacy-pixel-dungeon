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
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.scenes.PixelScene;
import com.shatteredpixel.shatteredpixeldungeon.ui.Button;
import com.watabou.noosa.BitmapText;
import com.watabou.noosa.Image;
import com.watabou.noosa.NinePatch;
import com.watabou.noosa.ui.Component;

//The soul power strip in the status pane: a violet bar under HP (and under EXP on the large pane) with "SP x/y".
//Hidden until the first sacred beast dies. Tapping it opens the essence details. Lives inside StatusPane.
public class SoulPowerBar extends Component {

	//Texture regions (x, y, w, h), see art/ui/soul_bar.px.
	public static final String TEXTURE = "custom/soul_bar.png";
	private static final int CAP = SoulPowerRules.CAP;
	private static final int[] SMALL_FILL = { 0, 0, 50, 4 };
	private static final int[] SMALL_TROUGH = { 0, 5, 54, 6 };
	private static final int[] LARGE_FILL = { 0, 12, 128, 7 };
	private static final int[] LARGE_TROUGH = { 0, 20, 132, 9 };
	//Top of the strip below the status pane's own top edge.
	private static final float SMALL_TOP = 8f;
	private static final float LARGE_TOP = 39f;

	private final boolean large;
	private NinePatch trough;
	private Image fill;
	private BitmapText text;
	private Button tap;

	private float fillWidth;
	private boolean wasShown;
	private String shownText = "";

	public SoulPowerBar( boolean large ) {
		super();
		this.large = large;
		//built here, not in createChildren, because the regions depend on the pane size
		int[] troughRect = large ? LARGE_TROUGH : SMALL_TROUGH;
		trough = new NinePatch( TEXTURE, troughRect[0], troughRect[1], troughRect[2], troughRect[3], CAP, 0, CAP, 0 );
		add( trough );
		fill = new Image( TEXTURE );
		fill.frame( large ? LARGE_FILL[0] : SMALL_FILL[0], large ? LARGE_FILL[1] : SMALL_FILL[1],
				large ? LARGE_FILL[2] : SMALL_FILL[2], large ? LARGE_FILL[3] : SMALL_FILL[3] );
		add( fill );
		text = new BitmapText( PixelScene.pixelFont );
		text.hardlight( 0xD8CCFF );
		text.alpha( 0.6f );
		add( text );
		tap = new Button() {
			@Override
			protected void onClick() {
				if (!GameScene.showingWindow() && Dungeon.hero != null && Labyrinth.essences != null) {
					GameScene.show( new WndEssences() );
				}
			}

			@Override
			protected String hoverText() {
				return Messages.get( SoulPowerBar.class, "hover" );
			}
		};
		add( tap );
		wasShown = unlocked();
		//stays active while hidden: Group.update skips inactive members, and update() is what notices the unlock
		visible = wasShown;
	}

	private static boolean unlocked() {
		return Labyrinth.start != null && Labyrinth.start.spUnlocked;
	}

	//How far the small pane's buffs drop; 0 until the bar is unlocked.
	public static float buffShift( boolean large ) {
		return SoulPowerRules.buffShift( large, unlocked() );
	}

	//How far the large pane lifts; 0 until the bar is unlocked.
	public static float paneLift( boolean large ) {
		return SoulPowerRules.paneLift( large, unlocked() );
	}

	//Puts the strip under the pane's top edge; fillWidth is the HP bar's width, and left its left edge.
	public void place( float left, float paneTop, float hpWidth ) {
		//small pane: the strip ends where the HP bar's slanted bottom edge ends; the left edge stays put
		float fillWidth = SoulPowerRules.spWidth( hpWidth, large );
		this.fillWidth = fillWidth;
		int[] fillRect = large ? LARGE_FILL : SMALL_FILL;
		int[] troughRect = large ? LARGE_TROUGH : SMALL_TROUGH;
		setRect( left - CAP, paneTop + ( large ? LARGE_TOP : SMALL_TOP ), fillWidth + CAP * 2, troughRect[3] );
		//a narrower bar crops from the left, like the HP bar
		fill.frame( fillRect[0], fillRect[1], Math.min( fillRect[2], (int) fillWidth ), fillRect[3] );
	}

	@Override
	protected void layout() {
		if (tap == null) return;
		trough.x = x;
		trough.y = y;
		trough.size( fillWidth + CAP * 2, ( large ? LARGE_TROUGH : SMALL_TROUGH )[3] );
		fill.x = x + CAP;
		fill.y = y;
		tap.setRect( x, y, fillWidth + CAP * 2, height );
		layoutText();
	}

	private void layoutText() {
		if (large) {
			text.scale.set( 1 );
			text.x = fill.x + ( fillWidth - text.width() ) / 2f;
			text.y = fill.y + ( fill.height - ( text.baseLine() + text.scale.y ) ) / 2f;
		} else {
			text.scale.set( PixelScene.align( 0.5f ) );
			text.x = fill.x + 1;
			text.y = fill.y + ( fill.height - ( text.baseLine() + text.scale.y ) ) / 2f;
		}
		text.y -= 0.001f;
		PixelScene.align( text );
	}

	public void alpha( float value ) {
		trough.alpha( value );
		fill.alpha( value );
		text.alpha( 0.6f * value );
	}

	@Override
	public void update() {
		boolean shown = unlocked();
		if (shown != wasShown) {
			wasShown = shown;
			visible = shown;
			relayoutPane( shown );
		}
		if (!shown) return;
		super.update();
		int points = Labyrinth.essences == null ? 0 : Labyrinth.essences.pool().points();
		int max = Dungeon.hero == null ? 0 : EssenceHooks.poolMax();
		fill.scale.x = SoulPowerRules.fraction( points, max );
		String now = Messages.get( this, "text", points, max );
		if (!now.equals( shownText )) {
			shownText = now;
			text.text( now );
			layoutText();
		}
		if (Dungeon.hero != null && Labyrinth.primer != null && SoulPowerRules.cardDue( true, Labyrinth.primer.hasSeen( GuildPrimer.Card.SOUL_POWER ),
				Dungeon.hero.ready, GameScene.showingWindow() )) {
			PrimerCards.showSoulPower();
		}
	}

	//The bar just appeared or vanished mid-scene: the small pane re-flows its buffs, the large pane moves up or down.
	private void relayoutPane( boolean shown ) {
		if (!( parent instanceof Component )) return;
		Component pane = (Component) parent;
		if (large) {
			float lift = SoulPowerRules.LARGE_LIFT * ( shown ? 1 : -1 );
			pane.setPos( pane.left(), pane.top() - lift );
		} else {
			pane.setPos( pane.left(), pane.top() );
		}
		GameScene.layoutTags();
	}
}
