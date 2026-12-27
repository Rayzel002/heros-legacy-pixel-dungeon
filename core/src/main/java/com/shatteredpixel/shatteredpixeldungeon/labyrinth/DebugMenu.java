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
import com.shatteredpixel.shatteredpixeldungeon.SPDSettings;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Roots;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.MailArmor;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.PotionOfStrength;
import com.shatteredpixel.shatteredpixeldungeon.items.scrolls.ScrollOfUpgrade;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.Sword;
import com.shatteredpixel.shatteredpixeldungeon.items.scrolls.ScrollOfTeleportation;
import com.shatteredpixel.shatteredpixeldungeon.levels.Level;
import com.shatteredpixel.shatteredpixeldungeon.levels.features.LevelTransition;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.scenes.CellSelector;
import com.shatteredpixel.shatteredpixeldungeon.scenes.InterlevelScene;
import com.shatteredpixel.shatteredpixeldungeon.scenes.PixelScene;
import com.shatteredpixel.shatteredpixeldungeon.ui.RedButton;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndOptions;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;
import com.watabou.input.KeyEvent;
import com.watabou.noosa.Game;
import com.watabou.utils.DeviceCompat;
import com.watabou.utils.PathFinder;
import com.watabou.utils.PlatformSupport;
import com.watabou.utils.RectF;
import com.watabou.utils.Signal;

import java.util.ArrayList;

//Debug-only window for play-testing: jump between floors, level up, clear a floor, map it, get items.
//Opened with F9 from the game scene. Does nothing unless DeviceCompat.isDebug().
public class DebugMenu {

	private static final int TEST_KIT_UPGRADES = 3;
	//False hides the on-screen DEBUG button (for recording gameplay); F9 / backtick still open the menu.
	private static final boolean SHOW_BUTTON = true;

	private static Signal.Listener<KeyEvent> keyListener;
	private static final TeleportBack back = new TeleportBack();
	private static Level backLevel;

	//Registers the F9 and backtick listener and adds the on-screen DEBUG button to the game scene.
	//Called from GameScene.create after the UI camera exists. Calling it again replaces the old
	//listener, so entering the game scene many times never stacks listeners.
	public static void install() {
		if (!DeviceCompat.isDebug()) return;
		if (keyListener != null) KeyEvent.removeKeyListener( keyListener );
		keyListener = new Signal.Listener<KeyEvent>() {
			@Override
			public boolean onSignal( KeyEvent event ) {
				if (!event.pressed && UiInspector.isToggleKey( event.code )) {
					UiInspector.toggle();
					return true;
				}
				if (event.pressed || !DebugJump.isOpenKey( event.code )) return false;
				return open();
			}
		};
		KeyEvent.addKeyListener( keyListener );
		if (SHOW_BUTTON) addButton();
		UiInspector.reinstall();
	}

	//Top of the screen, in the spot EssenceBarLayout picks for landscape or portrait (numbers and why are there).
	private static void addButton() {
		if (!(Game.scene() instanceof GameScene) || PixelScene.uiCamera == null) return;
		int interfaceSize = SPDSettings.interfaceSize();
		float width = PixelScene.uiCamera.width;
		float height = PixelScene.uiCamera.height;
		RedButton button = new RedButton( Messages.get( DebugMenu.class, "button" ), 6 ) {
			@Override
			protected void onClick() {
				open();
			}
		};
		button.camera = PixelScene.uiCamera;
		UiConcepts.tag( button, "debug.button" );
		RectF insets = ( (PixelScene) Game.scene() ).getCommonInsets();
		//the same value GameScene.create uses for the menu pane's top
		float largeInsetTop = Game.platform.getSafeInsets( PlatformSupport.INSET_LRG ).scale( 1f / PixelScene.defaultZoom ).top;
		button.setRect( EssenceBarLayout.debugX( width, height, interfaceSize, insets.right ),
				EssenceBarLayout.debugTop( width, height, largeInsetTop, interfaceSize ),
				EssenceBarLayout.DEBUG_WIDTH, EssenceBarLayout.DEBUG_HEIGHT );
		Game.scene().add( button );
	}

	private static boolean open() {
		if (!DeviceCompat.isDebug() || !(Game.scene() instanceof GameScene)) return false;
		if (GameScene.showingWindow() || Dungeon.hero == null || Dungeon.level == null) return false;
		openMain();
		return true;
	}

	//The main page: one row per themed page, then "Repeat: ..." LAST once something has run (so adding it never shifts
	//the page rows, and a tap meant for a page can not rerun a destructive action). Also where Back lands.
	static void openMain() {
		boolean folded = DebugPages.spawnFolded( DebugPager.maxRows() );
		DebugPages.Page[] links = DebugPages.mainLinks( folded );
		boolean repeat = DebugRepeat.has();
		String[] labels = new String[links.length + ( repeat ? 1 : 0 )];
		Runnable[] actions = new Runnable[labels.length];
		for (int i = 0; i < links.length; i++) {
			final DebugPages.Page target = links[i];
			labels[i] = msg( DebugPages.titleKey( target, folded ) );
			actions[i] = () -> openPage( target );
		}
		if (repeat) {
			labels[links.length] = msg( "repeat", DebugRepeat.label() );
			actions[links.length] = DebugRepeat::repeat;
		}
		DebugPager.show( msg( "title" ), msg( "body" ), labels, actions, null, null );
	}

	private static void openPage( DebugPages.Page page ) {
		if (page == DebugPages.Page.SPAWN) {
			DebugVerbMenu.open();
			return;
		}
		boolean folded = DebugPages.spawnFolded( DebugPager.maxRows() );
		String[] ids = DebugPages.ids( page, folded );
		String[] labels = new String[ids.length];
		Runnable[] actions = new Runnable[ids.length];
		boolean[] enabled = new boolean[ids.length];
		for (int i = 0; i < ids.length; i++) {
			final String plain = plainLabel( ids[i] );
			labels[i] = isHere( ids[i] ) ? msg( "here", plain ) : plain;
			final Runnable action = action( ids[i] );
			//Repeat remembers the plain label, never the "(here)" mark of the floor it was picked on
			actions[i] = () -> DebugRepeat.run( plain, action );
			enabled[i] = enabled( ids[i] );
		}
		DebugPager.show( msg( DebugPages.titleKey( page, folded ) ), "", labels, actions, enabled );
	}

	private static String msg( String key, Object... args ) {
		return Messages.get( DebugMenu.class, key, args );
	}

	private static String plainLabel( String id ) {
		if (id.equals( "ui_inspector" )) return msg( UiInspector.isOn() ? "ui_inspector_on" : "ui_inspector_off" );
		return msg( DebugPages.runtimeLabelKey( id, bossPresent() ), DebugPages.isFloorId( id ) ? DebugPages.depthOf( id ) : 0 );
	}

	private static boolean isHere( String id ) {
		return DebugPages.isFloorId( id ) && Dungeon.branch == 0 && Dungeon.depth == DebugPages.depthOf( id );
	}

	//Only the teleports can be unavailable (nothing to go back to, no exit, no enemy, no portal).
	private static boolean enabled( String id ) {
		switch (id) {
			case "tp_back":      return backAvailable();
			case "tp_exit":      return hasExit();
			case "tp_strongest": return strongest() != null;
			case "tp_portal":    return portalCell() != -1;
			default:             return true;
		}
	}

	//One line per entry. An id missing here fails loudly the moment its page opens.
	private static Runnable action( String id ) {
		if (DebugPages.isFloorId( id )) {
			final int depth = DebugPages.depthOf( id );
			return () -> jumpTo( depth );
		}
		switch (id) {
			case "spawn_monster":    return DebugVerbMenu::open;
			case "jump_hub":         return DebugMenu::jumpToHub;
			case "jump_lair1":       return DebugMenu::jumpToMotherLair;
			case "jump_lair4":       return () -> jumpToLair( DeerRules.LAIR );
			case "sanctuary_reset":  return DebugMenu::resetSanctuary;
			case "ui_inspector":     return UiInspector::toggle;

			case "tp_tap":           return DebugMenu::pickCell;
			case "tp_back":          return DebugMenu::teleportBack;
			case "tp_start":         return () -> teleportNear( Dungeon.level.entrance() );
			case "tp_exit":          return () -> teleportNear( Dungeon.level.exit() );
			case "tp_strongest":     return () -> teleportNear( bossCell() );
			case "tp_portal":        return () -> teleportTo( portalCell() );

			case "level1":           return () -> levelUp( Dungeon.hero, 1 );
			case "level5":           return () -> levelUp( Dungeon.hero, 5 );
			case "set_level":        return DebugWarrior::openLevelPage;
			case "heal":             return () -> heal( Dungeon.hero );
			case "upgrade":          return () -> give( new ScrollOfUpgrade() );
			case "strength":         return () -> give( new PotionOfStrength() );
			case "kit":              return DebugMenu::giveKit;
			case "tengu_mask":       return DebugWarrior::giveMask;
			case "magic_bolt":       return DebugWarrior::magicBolt;

			case "essence":          return DebugEssenceMenu::give;
			case "random_essence":   return DebugEssenceMenu::random;
			case "remove_essence":   return DebugEssenceMenu::remove;
			case "pool":             return DebugEssenceMenu::fillPool;
			case "pool_empty":       return DebugEssenceMenu::emptyPool;
			case "clear_essences":   return DebugEssenceMenu::clearAll;

			case "kill":             return DebugMenu::killAll;
			case "reveal":           return DebugMenu::reveal;
			case "cycle_tier":       return DebugMenu::nextCycleTier;
			case "open_prison":      return DebugMenu::togglePrison;
			case "corruption_up":    return () -> stepCorruption( 1 );
			case "corruption_down":  return () -> stepCorruption( -1 );

			case "mother_wake":      return DrownedShrine::wakeMother;
			case "mother_seal":      return DrownedShrine::breakSeal;
			case "pool_cleanse":     return DrownedShrine::cleanseAll;
			case "deer_retry":       return DebugMenu::deerRetry;
			case "deer_gaze_freeze": return DebugDeer::toggleFreeze;
			case "deer_skip_octant": return DebugDeer::skipOctant;
			case "deer_charge_all":  return DebugDeer::chargeAll;
			case "give_flame":       return DebugDeer::giveFlame;
			case "deer_spawn_fawn":  return DebugDeer::spawnFawn;
			case "deer_mirror_here": return DebugDeer::mirrorHere;
			case "deer_call_now":    return DebugDeer::callNow;
			case "deer_phase_two":   return DebugDeer::phaseTwo;
			case "deer_burn_grove":  return DebugDeer::burnGrove;
			case "deer_refill_altar":return DebugDeer::refillAltar;
			default: throw new IllegalStateException( "No debug action for entry " + id );
		}
	}

	//Same path as DiveDeath's trip home: RETURN mode, arriving on the entrance (pos -1) of dungeon floors.
	private static void jumpTo( int depth ) {
		if (!DebugJump.isTarget( depth )) return;
		Hero hero = Dungeon.hero;
		hero.interrupt();
		Level.beforeTransition();
		InterlevelScene.returnDepth = depth;
		InterlevelScene.returnBranch = 0;
		InterlevelScene.returnPos = depth == 0 ? TownLayout.spawnCell() : -1;
		InterlevelScene.mode = InterlevelScene.Mode.RETURN;
		Game.switchScene( InterlevelScene.class );
	}

	//Same trip, into the Sanctuary hub (depth 0, branch 2).
	private static void jumpToHub() {
		Hero hero = Dungeon.hero;
		hero.interrupt();
		Level.beforeTransition();
		InterlevelScene.returnDepth = 0;
		InterlevelScene.returnBranch = SanctuaryRules.HUB_BRANCH;
		InterlevelScene.returnPos = SanctuaryLayout.arrivalCell();
		InterlevelScene.mode = InterlevelScene.Mode.RETURN;
		Game.switchScene( InterlevelScene.class );
	}

	//Same trip, into the Drowned Mother's lair (lair 1), standing on its arrival cell.
	private static void jumpToMotherLair() {
		Hero hero = Dungeon.hero;
		hero.interrupt();
		Level.beforeTransition();
		InterlevelScene.returnDepth = 0;
		InterlevelScene.returnBranch = SanctuaryRules.branchOf( 1 );
		InterlevelScene.returnPos = SanctuaryLayout.lairEntranceCell( 1 ) - SanctuaryLayout.lairWidth( 1 );
		InterlevelScene.mode = InterlevelScene.Mode.RETURN;
		Game.switchScene( InterlevelScene.class );
	}

	//Same trip, into any lair, standing on its arrival cell (the Sacred Deer's hall: the small south room).
	private static void jumpToLair( int lair ) {
		Hero hero = Dungeon.hero;
		hero.interrupt();
		Level.beforeTransition();
		InterlevelScene.returnDepth = 0;
		//forgetting a stale lair makes the jump build it fresh from the current layout (so the arrival cell is in range)
		if (SanctuaryRules.lairJumpRebuilds( lair )) Dungeon.generatedLevels.remove( Integer.valueOf( 1000 * SanctuaryRules.branchOf( lair ) ) );
		InterlevelScene.returnBranch = SanctuaryRules.branchOf( lair );
		InterlevelScene.returnPos = SanctuaryRules.lairJumpArrival( lair );
		InterlevelScene.mode = InterlevelScene.Mode.RETURN;
		Game.switchScene( InterlevelScene.class );
	}

	//Starts the deer fight again: the Sanctuary is forgotten (the deer rebuilt at full health, the door locked) and the hero
	//stands in the deer's hall. The reset runs first, so the jump loads a freshly built lair.
	private static void deerRetry() {
		Sanctuary.resetAll();
		jumpToLair( DeerRules.LAIR );
	}

	//Forgets the Sanctuary (every lair open, beasts rebuilt) and walks to the town so nothing stale stays loaded.
	private static void resetSanctuary() {
		Sanctuary.resetAll();
		jumpTo( 0 );
	}

	// ---- teleport ----

	private static boolean hasExit() {
		return Dungeon.level.getTransition( LevelTransition.Type.REGULAR_EXIT ) != null;
	}

	//The strongest living enemy (a real boss always outranks the rest), or null.
	private static Mob strongest() {
		ArrayList<Mob> mobs = new ArrayList<>();
		for (Mob mob : Dungeon.level.mobs) {
			if (mob.alignment == Char.Alignment.ENEMY && mob.isAlive()) mobs.add( mob );
		}
		int[] scores = new int[mobs.size()];
		for (int i = 0; i < scores.length; i++) {
			Mob mob = mobs.get( i );
			scores[i] = DebugJump.score( mob.HT, Char.hasProp( mob, Char.Property.BOSS ) );
		}
		int best = DebugJump.strongest( scores );
		return best == -1 ? null : mobs.get( best );
	}

	private static boolean bossPresent() {
		Mob mob = strongest();
		return mob != null && Char.hasProp( mob, Char.Property.BOSS );
	}

	private static int bossCell() {
		Mob mob = strongest();
		return mob == null ? -1 : mob.pos;
	}

	//A new level object (new floor, regenerated floor, new run or a load) forgets the old cell.
	private static boolean backAvailable() {
		if (backLevel != Dungeon.level) {
			back.clear();
			backLevel = Dungeon.level;
		}
		return back.has( Dungeon.depth );
	}

	//Returns to the cell before the last debug teleport on this floor; pressing it again goes forward again.
	private static void teleportBack() {
		backAvailable();
		int cell = back.peek( Dungeon.depth );
		if (cell == -1 || !canStandOn( cell )) {
			GLog.w( msg( cell == -1 ? "tp_none" : "tp_blocked" ) );
			return;
		}
		back.take( Dungeon.depth, Dungeon.hero.pos );
		moveHero( cell );
	}

	//A free cell beside the labyrinth portal (Portal's own stand-cell rule), or -1 when no portal is open.
	private static int portalCell() {
		Level level = Dungeon.level;
		for (int cell = 0; cell < level.length(); cell++) {
			if (Portal.isPortal( cell )) {
				int stand = Portal.standCell( cell );
				if (stand != -1) return stand;
			}
		}
		return -1;
	}

	private static void pickCell() {
		GameScene.selectCell( new CellSelector.Listener() {
			@Override
			public void onSelect( Integer cell ) {
				if (cell == null || cell < 0) return;
				teleportTo( cell );
			}

			@Override
			public String prompt() {
				return msg( "tp_prompt" );
			}
		} );
	}

	//Moves the hero to a free cell next to the target (the target itself may be stairs or a mob).
	private static void teleportNear( int target ) {
		Level level = Dungeon.level;
		if (target < 0 || target >= level.length()) {
			GLog.w( msg( "tp_none" ) );
			return;
		}
		for (int offset : PathFinder.NEIGHBOURS8) {
			int cell = target + offset;
			if (cell >= 0 && cell < level.length() && level.adjacent( target, cell ) && isFree( cell )) {
				teleportTo( cell );
				return;
			}
		}
		GLog.w( msg( "tp_none" ) );
	}

	static boolean isFree( int cell ) {
		Level level = Dungeon.level;
		return level.passable[cell] && !level.avoid[cell] && Actor.findChar( cell ) == null
				&& level.getTransition( cell ) == null;
	}

	//Mirrors ScrollOfTeleportation.teleportToLocation without its reachability check: any passable cell.
	private static void teleportTo( int cell ) {
		if (!canStandOn( cell )) {
			GLog.w( msg( "tp_blocked" ) );
			return;
		}
		backAvailable();
		back.remember( Dungeon.depth, Dungeon.hero.pos );
		moveHero( cell );
	}

	//Inside the map, passable, and free of any character but the hero.
	private static boolean canStandOn( int cell ) {
		Level level = Dungeon.level;
		return cell >= 0 && cell < level.length() && level.passable[cell]
				&& (Actor.findChar( cell ) == null || Actor.findChar( cell ) == Dungeon.hero);
	}

	private static void moveHero( int cell ) {
		Level level = Dungeon.level;
		Hero hero = Dungeon.hero;
		hero.interrupt();
		ScrollOfTeleportation.appear( hero, cell );
		level.occupyCell( hero );
		Buff.detach( hero, Roots.class );
		Dungeon.observe();
		GameScene.updateFog();
	}

	private static void levelUp( Hero hero, int levels ) {
		for (int i = 0; i < levels; i++) {
			hero.earnExp( hero.maxExp(), DebugMenu.class );
		}
		heal( hero );
	}

	private static void heal( Hero hero ) {
		hero.HP = hero.HT;
		hero.updateHT( false );
		hero.HP = hero.HT;
	}

	//Enemies the hero can see only, so town NPCs, allies and anything behind a closed door (a lair's beast) survive.
	//die() runs each mob's own death hooks, Goo's included.
	private static void killAll() {
		Hero hero = Dungeon.hero;
		for (Mob mob : new ArrayList<>( Dungeon.level.mobs )) {
			if (mob.alignment == Char.Alignment.ENEMY && mob.isAlive() && Dungeon.level.heroFOV[mob.pos]) {
				mob.die( hero );
			}
		}
	}

	//Steps the monster cycle tier used for scaling new monsters (none, 0..4); affects floors built afterwards.
	//Opens or shuts the Prison for play-testing. Never saved: a restart shuts it again.
	private static void togglePrison() {
		GLog.i( msg( Labyrinth.togglePrisonOpen() ? "open_prison_on" : "open_prison_off" ) );
	}

	//Moves the corruption one step either way for play-testing; it saves with the game like a real change.
	private static void stepCorruption( int by ) {
		Labyrinth.corruption.set( Labyrinth.corruption.step() + by );
		GLog.i( msg( "corruption_set", Labyrinth.corruption.step(), CorruptionRules.STEPS ) );
	}

	private static void nextCycleTier() {
		int tier = Labyrinth.nextCycleOverride();
		GLog.i( msg( tier < 0 ? "cycle_tier_none" : "cycle_tier_set", tier ) );
	}

	private static void reveal() {
		Level level = Dungeon.level;
		for (int i = 0; i < level.length(); i++) {
			if (level.discoverable[i]) {
				level.mapped[i] = true;
			}
		}
		GameScene.updateMap();
		GameScene.updateFog();
	}

	private static void give( Item item ) {
		Item known = item.identify();
		if (!known.collect()) {
			Dungeon.level.drop( known, Dungeon.hero.pos );
		}
		GLog.p( Messages.get( DebugMenu.class, "given", known.name() ) );
	}

	private static void giveKit() {
		give( new Sword().identify().upgrade( TEST_KIT_UPGRADES ) );
		give( new MailArmor().identify().upgrade( TEST_KIT_UPGRADES ) );
	}
}
