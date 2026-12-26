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

import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Paths;

import org.junit.jupiter.api.Test;

//GameScene.targetedCell used to take the TargetedCell registry's lock and then the scene group's (Group.recycle), while the render
//thread takes them the other way round (Group.update, then TargetedCell.update): a lock-order inversion that froze the game when
//a boss called it from the actor thread every turn (a latent Shattered bug). The fix takes the group's lock first, as the render
//thread does. GameScene cannot be built headless, so two threads cannot be raced here: this guards the order in the source.
class TargetedCellLockOrderTest {

	private static final String SCENE = "src/main/java/com/shatteredpixel/shatteredpixeldungeon/scenes/GameScene.java";

	private static String targetedCellMethod() throws IOException {
		String source = new String( Files.readAllBytes( Paths.get( SCENE ) ), StandardCharsets.UTF_8 );
		int start = source.indexOf( "public static TargetedCell targetedCell(" );
		assertTrue( start >= 0, "GameScene.targetedCell not found" );
		int end = source.indexOf( "public static Ripple ripple", start );
		return source.substring( start, end > start ? end : source.length() );
	}

	@Test
	void theGroupLockIsTakenBeforeTheRegistryLock() throws IOException {
		String method = targetedCellMethod();
		int group = method.indexOf( "synchronized (group)" );
		int registry = method.indexOf( "synchronized (TargetedCell.cells)" );

		assertTrue( group >= 0, "the group's lock must be taken in targetedCell" );
		assertTrue( registry > group, "the registry's lock must be taken inside the group's, as the render thread takes them" );
	}

	@Test
	void recycleHappensInsideBothLocks() throws IOException {
		String method = targetedCellMethod();

		assertTrue( method.indexOf( "recycle(" ) > method.indexOf( "synchronized (TargetedCell.cells)" ) );
	}
}
