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

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.shatteredpixel.shatteredpixeldungeon.levels.Terrain;
import com.shatteredpixel.shatteredpixeldungeon.tiles.CustomTilemap;

import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

class MotherRoomTilesTest {

	private static final int W = SanctuaryLayout.lairWidth( 1 );
	private static final int H = SanctuaryLayout.lairHeight( 1 );
	private static final int[] MAP = SanctuaryLayout.lairTiles( 1 );

	private static int cell( int x, int y ) {
		return y * W + x;
	}

	// ---- floor ----

	@Test
	void floorSubTileIsXMod4PlusFourTimesYMod4() {
		assertEquals( 0, MotherRoomTiles.floorFrame( 0, 0 ) );
		assertEquals( 3, MotherRoomTiles.floorFrame( 7, 0 ) );
		assertEquals( 1 + 4 * 2, MotherRoomTiles.floorFrame( 5, 6 ) );
		assertEquals( 15, MotherRoomTiles.floorFrame( 11, 7 ) );
		assertEquals( MotherRoomTiles.floorFrame( 2, 3 ), MotherRoomTiles.floorFrame( 6, 7 ), "the 64 px patch repeats every 4 cells" );
	}

	@Test
	void floorCoversStoneTrapsAndStatuesButNotWaterWallsOrTheAltar() {
		for (int t : new int[]{ Terrain.EMPTY, Terrain.EMPTY_DECO, Terrain.SECRET_TRAP, Terrain.TRAP, Terrain.INACTIVE_TRAP, Terrain.STATUE }) {
			assertTrue( MotherRoomTiles.floorTerrain( t ), "terrain " + t );
		}
		for (int t : new int[]{ Terrain.WATER, Terrain.WALL, Terrain.PEDESTAL, Terrain.LOCKED_DOOR, Terrain.EMPTY_SP }) {
			assertFalse( MotherRoomTiles.floorTerrain( t ), "terrain " + t );
		}
	}

	@Test
	void floorIsDrawnInHerRoomOnlyNeverInTheNave() {
		assertEquals( MotherRoomTiles.floorFrame( 2, 4 ), MotherRoomTiles.floorFrameAt( MAP, W, cell( 2, 4 ) ) );
		assertEquals( MotherRoomTiles.floorFrame( 7, 1 ), MotherRoomTiles.floorFrameAt( MAP, W, cell( 7, 1 ) ), "the niche is her room" );
		assertEquals( -1, MotherRoomTiles.floorFrameAt( MAP, W, cell( 7, 8 ) ), "her pond" );
		assertEquals( -1, MotherRoomTiles.floorFrameAt( MAP, W, cell( 7, 3 ) ), "the altar keeps its own tile" );
		assertEquals( -1, MotherRoomTiles.floorFrameAt( MAP, W, cell( 3, 15 ) ), "the nave keeps the prison floor" );
		assertEquals( -1, MotherRoomTiles.floorFrameAt( MAP, W, cell( 5, 34 ) ) );
		assertEquals( SanctuaryLayout.lockedDoorCell( 1 ) / W, MotherRoomTiles.roomRows( W ), "her room is every row above the door" );
	}

	@Test
	void aWallOpenedInTheNicheGetsTheFloor() {
		int[] opened = MAP.clone();
		int sealed = SanctuaryLayout.sealedCell( 1 );
		assertEquals( -1, MotherRoomTiles.floorFrameAt( opened, W, sealed ) );
		opened[sealed] = Terrain.EMPTY;
		assertEquals( MotherRoomTiles.floorFrame( sealed % W, sealed / W ), MotherRoomTiles.floorFrameAt( opened, W, sealed ) );
	}

	// ---- water ----

	@Test
	void roomWaterIsWorldAlignedOnTheThirtyTwoPixelTexture() {
		assertEquals( 0, MotherRoomTiles.waterFrame( 4, 6 ) );
		assertEquals( 1, MotherRoomTiles.waterFrame( 5, 6 ) );
		assertEquals( 2, MotherRoomTiles.waterFrame( 4, 5 ) );
		assertEquals( 3, MotherRoomTiles.waterFrame( 7, 7 ) );
	}

	@Test
	void waterScrollWrapsOnTheTextureLikeShatteredsWater() {
		assertEquals( 0f, MotherRoomTiles.waterScroll( 0f ), 0.0001f );
		assertEquals( -5f, MotherRoomTiles.waterScroll( 1f ), 0.0001f, "5 px a second, as GameScene scrolls the water" );
		float wrapped = MotherRoomTiles.waterScroll( 100f );
		assertTrue( wrapped > -32f && wrapped <= 0f, "kept within one texture height: " + wrapped );
	}

	// ---- ring and basin ----

	@Test
	void ringAndBasinAreCentredOnTheMothersCell() {
		int mother = SanctuaryLayout.beastCell( 1 );
		assertEquals( 2, MotherRoomTiles.RING_X );
		assertEquals( 3, MotherRoomTiles.RING_Y );
		assertEquals( 4, MotherRoomTiles.BASIN_X );
		assertEquals( 5, MotherRoomTiles.BASIN_Y );
		assertEquals( mother % W, MotherRoomTiles.RING_X + MotherRoomTiles.RING_SIZE / 2 );
		assertEquals( mother / W, MotherRoomTiles.RING_Y + MotherRoomTiles.RING_SIZE / 2 );
		assertEquals( mother % W, MotherRoomTiles.BASIN_X + MotherRoomTiles.BASIN_SIZE / 2 );
		assertEquals( mother / W, MotherRoomTiles.BASIN_Y + MotherRoomTiles.BASIN_SIZE / 2 );
	}

	@Test
	void theRoundPondIsTwentyOneWaterCellsOnHerCell() {
		int water = 0;
		for (int c = 0; c < MAP.length; c++) if (MAP[c] == Terrain.WATER && SanctuaryLayout.inBeastRoom( 1, c )) water++;
		assertEquals( 21, water, "5 x 5 less its corners" );
		for (int[] corner : new int[][]{ { 5, 6 }, { 9, 6 }, { 5, 10 }, { 9, 10 } }) {
			assertNotEquals( Terrain.WATER, MAP[cell( corner[0], corner[1] )] );
		}
	}

	@Test
	void theDrawnWaterShowsThroughTheGroundMostlyOverWaterCellsOnly() throws java.io.IOException {
		//the round pond (radius 41.5 px) leaves a fifth of each corner stone and a sliver of the rim cells wet; water cells are
		//at least 86% water
		java.awt.image.BufferedImage atlas = javax.imageio.ImageIO.read(
				new java.io.File( "src/main/assets/" + MotherRoomTiles.ATLAS ) );
		for (int y = MotherRoomTiles.BASIN_Y; y < MotherRoomTiles.BASIN_Y + MotherRoomTiles.BASIN_SIZE; y++) {
			for (int x = MotherRoomTiles.BASIN_X; x < MotherRoomTiles.BASIN_X + MotherRoomTiles.BASIN_SIZE; x++) {
				int frame = MotherRoomTiles.groundFrame( MAP, W, cell( x, y ) );
				int clear = 0;
				for (int py = 0; py < 16; py++) for (int px = 0; px < 16; px++) {
					if (( atlas.getRGB( ( frame % 16 ) * 16 + px, ( frame / 16 ) * 16 + py ) >>> 24 ) == 0) clear++;
				}
				if (MAP[cell( x, y )] == Terrain.WATER) {
					assertTrue( clear >= 205, "water cell " + x + "," + y + " shows its water: " + clear + "/256" );
				} else {
					assertTrue( clear <= 54, "stone cell " + x + "," + y + " shows little water: " + clear + "/256" );
				}
			}
		}
	}

	@Test
	void everyPondCellLiesInsideTheBasin() {
		for (int c = 0; c < MAP.length; c++) {
			if (MAP[c] != Terrain.WATER || !SanctuaryLayout.inBeastRoom( 1, c )) continue;
			int x = c % W, y = c / W;
			assertTrue( x >= MotherRoomTiles.BASIN_X && x < MotherRoomTiles.BASIN_X + MotherRoomTiles.BASIN_SIZE, "x " + x );
			assertTrue( y >= MotherRoomTiles.BASIN_Y && y < MotherRoomTiles.BASIN_Y + MotherRoomTiles.BASIN_SIZE, "y " + y );
		}
	}

	// ---- walls ----

	@Test
	void wallFacesUseShatteredSlotsWithTheOpenSideMask() {
		assertEquals( 80, MotherRoomTiles.faceFrame( MAP, W, cell( 2, 3 ), false ), "walls both sides" );
		assertEquals( 96, MotherRoomTiles.faceFrame( MAP, W, cell( 2, 3 ), true ), "the 50% alt" );
		assertEquals( 80 + 1, MotherRoomTiles.faceFrame( MAP, W, cell( 1, 4 ), false ), "open to the right" );
		assertEquals( 80 + 2, MotherRoomTiles.faceFrame( MAP, W, cell( 13, 4 ), false ), "open to the left" );
		assertEquals( 80, MotherRoomTiles.faceFrame( MAP, W, cell( 4, 2 ), false ) );
		assertEquals( -1, MotherRoomTiles.faceFrame( MAP, W, cell( 0, 0 ), false ), "a wall with wall below shows its top, not a face" );
		assertEquals( -1, MotherRoomTiles.faceFrame( MAP, W, cell( 3, 4 ), false ), "floor" );
		assertEquals( -1, MotherRoomTiles.faceFrame( MAP, W, cell( 6, 14 ), false ), "the door wall's face looks into the nave" );
	}

	@Test
	void statuesUseTheRaisedStatueSlot() {
		for (int statue : MotherRoomTiles.statueCells()) {
			assertEquals( MotherRoomTiles.STATUE_SLOT, MotherRoomTiles.faceFrame( MAP, W, statue, false ) );
			assertEquals( MotherRoomTiles.STATUE_SLOT, MotherRoomTiles.faceFrame( MAP, W, statue, true ) );
		}
	}

	@Test
	void wallTopsAndOverhangsUseShatteredStitching() {
		assertEquals( 144, MotherRoomTiles.topFrame( MAP, W, cell( 0, 0 ) ), "the map's edge counts as wall, as in Shattered (NULL_TILE)" );
		assertEquals( -1, MotherRoomTiles.topFrame( MAP, W, cell( 1, 4 ) ), "a wall face has no top of its own" );
		assertEquals( 144 + 1, MotherRoomTiles.topFrame( MAP, W, cell( 2, 13 ) ), "south-west corner: open to the right" );
		assertEquals( 144, MotherRoomTiles.topFrame( MAP, W, cell( 2, 0 ) ), "walls all round" );
		assertEquals( 192, MotherRoomTiles.topFrame( MAP, W, cell( 7, 1 ) ), "the niche floor under the sealed wall" );
		assertEquals( 144 + 4, MotherRoomTiles.topFrame( MAP, W, cell( 11, 2 ) ), "a step of the north wall: open down-left" );
		assertEquals( -1, MotherRoomTiles.topFrame( MAP, W, cell( 4, 4 ) ), "open floor below" );
		assertEquals( -1, MotherRoomTiles.topFrame( MAP, W, cell( 7, 13 ) ), "the door's own overhang stays Shattered's" );
		assertEquals( -1, MotherRoomTiles.topFrame( MAP, W, cell( 1, 15 ) ), "the nave keeps prison walls" );
		assertEquals( 192 + 1, MotherRoomTiles.topFrame( MAP, W, cell( 6, 13 ) ), "south wall coping beside the door, open down-right" );
	}

	@Test
	void noOverhangIsDrawnAboveAStatueAndShatteredsIsSkipped() {
		Set<Integer> skip = new HashSet<>();
		for (int c : MotherRoomTiles.statueOverhangCells( MAP, W )) skip.add( c );
		assertEquals( 2, skip.size() );
		for (int statue : MotherRoomTiles.statueCells()) {
			assertTrue( skip.contains( statue - W ) );
			assertEquals( -1, MotherRoomTiles.topFrame( MAP, W, statue - W ) );
		}
	}

	@Test
	void northWallDecoRunsIconPilasterWindowSealWindowPilasterIcon() {
		int[] kinds = new int[W];
		for (int x = 0; x < W; x++) kinds[x] = MotherRoomTiles.decoKind( cell( x, 2 ), W );
		assertEquals( MotherRoomTiles.ICON, kinds[4] );
		assertEquals( MotherRoomTiles.PILASTER, kinds[5] );
		assertEquals( MotherRoomTiles.WINDOW, kinds[6] );
		assertEquals( -1, kinds[7], "the sealed niche wall stays plain" );
		assertEquals( MotherRoomTiles.WINDOW, kinds[8] );
		assertEquals( MotherRoomTiles.PILASTER, kinds[9] );
		assertEquals( MotherRoomTiles.ICON, kinds[10] );
		assertEquals( -1, MotherRoomTiles.decoKind( cell( 4, 3 ), W ) );
		for (int x = 4; x <= 10; x++) {
			assertTrue( MotherRoomTiles.faceFrame( MAP, W, cell( x, 2 ), false ) >= 80, "every deco hangs on a wall face, x" + x );
		}
	}

	@Test
	void decoFrameIsKindTimesEightPlusAltPlusMask() {
		assertEquals( 0, MotherRoomTiles.decoFrame( MotherRoomTiles.ICON, false, 0 ) );
		assertEquals( 8 + 4 + 1, MotherRoomTiles.decoFrame( MotherRoomTiles.PILASTER, true, 1 ) );
		assertEquals( 16 + 3, MotherRoomTiles.decoFrame( MotherRoomTiles.WINDOW, false, 3 ) );
		assertEquals( -1, MotherRoomTiles.decoFrame( -1, false, 0 ) );
		assertEquals( 0, MotherRoomTiles.wallMask( MAP, W, cell( 6, 2 ) ), "row 2 is wall all along" );
		assertEquals( 1, MotherRoomTiles.wallMask( MAP, W, cell( 1, 4 ) ) );
	}

	// ---- candles ----

	@Test
	void eightCandlesStandOnStoneOfHerRoom() {
		int[] candles = SanctuaryLayout.candleCells( 1 );
		assertEquals( 8, candles.length );
		int[][] expected = { { 4, 3 }, { 10, 3 }, { 5, 4 }, { 9, 4 }, { 2, 4 }, { 12, 4 }, { 3, 11 }, { 11, 11 } };
		for (int i = 0; i < expected.length; i++) {
			assertEquals( cell( expected[i][0], expected[i][1] ), candles[i] );
			assertEquals( Terrain.EMPTY, MAP[candles[i]], "candles are walk-over floor tiles" );
		}
		assertEquals( 0, SanctuaryLayout.candleCells( 0 ).length );
	}

	@Test
	void candleFramesFollowTheMockAndOnlyOnCandleCells() {
		int[] frames = { 0, 1, 2, 3, 1, 0, 2, 3 };
		int[] candles = SanctuaryLayout.candleCells( 1 );
		for (int i = 0; i < candles.length; i++) assertEquals( frames[i], MotherRoomTiles.candleFrame( candles[i] ) );
		assertEquals( -1, MotherRoomTiles.candleFrame( cell( 7, 7 ) ) );
	}

	@Test
	void curseTilesNeverFallOnACandle() {
		Set<Integer> curse = new HashSet<>();
		for (int c : SanctuaryLayout.puddleCells( 1 )) curse.add( c );
		for (int c : SanctuaryLayout.candleCells( 1 )) assertFalse( curse.contains( c ), "candle cell " + c );
		assertTrue( curse.size() >= 30, "still plenty of stone to curse: " + curse.size() );
	}

	// ---- statues ----

	@Test
	void twoSaintStatuesStandInTheRoomsNorthCornersAndBlockTheirCells() {
		int[] statues = MotherRoomTiles.statueCells();
		assertEquals( 2, statues.length );
		assertEquals( cell( 1, 5 ), statues[0] );
		assertEquals( cell( 13, 5 ), statues[1] );
		Set<Integer> candles = new HashSet<>(), stands = new HashSet<>();
		for (int c : SanctuaryLayout.candleCells( 1 )) candles.add( c );
		for (int c : SanctuaryLayout.lightSpots( 1 )) stands.add( c );
		for (int s : statues) {
			assertEquals( Terrain.STATUE, MAP[s] );
			assertTrue( ( Terrain.flags[MAP[s]] & Terrain.SOLID ) != 0, "a statue blocks" );
			assertTrue( SanctuaryLayout.inArena( 1, s ) );
			assertFalse( candles.contains( s ) );
			assertFalse( stands.contains( s ) );
			int x = s % W, y = s / W;
			assertFalse( x >= MotherRoomTiles.RING_X && x < MotherRoomTiles.RING_X + MotherRoomTiles.RING_SIZE, "off the ring's square" );
			assertTrue( MAP[s - W] == Terrain.WALL && MAP[s - 1 + ( x == 1 ? 0 : 2 )] == Terrain.WALL, "tucked in a corner" );
			assertNotEquals( Terrain.WALL, MAP[s + W], "no coping in front of it" );
		}
		assertEquals( W - 1 - statues[0] % W, statues[1] % W, "symmetric" );
		for (int old : new int[]{ cell( 6, 13 ), cell( 7, 13 ), cell( 8, 13 ) }) {
			assertTrue( ( Terrain.flags[MAP[old]] & Terrain.PASSABLE ) != 0, "the door approach is open stone" );
		}
	}

	@Test
	void statuesDoNotCutTheWayBetweenTheStandsOrToTheDoor() {
		//every stone cell of her arena stays reachable from the door approach with the statues standing
		int door = SanctuaryLayout.lockedDoorCell( 1 );
		boolean[] seen = new boolean[MAP.length];
		java.util.ArrayDeque<Integer> queue = new java.util.ArrayDeque<>();
		queue.add( door - W );
		seen[door - W] = true;
		while (!queue.isEmpty()) {
			int c = queue.poll();
			for (int d : new int[]{ -1, 1, -W, W }) {
				int n = c + d;
				if (n < 0 || n >= MAP.length || seen[n] || !SanctuaryLayout.inArena( 1, n )) continue;
				if (( Terrain.flags[MAP[n]] & Terrain.PASSABLE ) == 0 || MAP[n] == Terrain.WATER) continue;
				seen[n] = true;
				queue.add( n );
			}
		}
		for (int c = 0; c < MAP.length; c++) {
			if (SanctuaryLayout.inArena( 1, c ) && MAP[c] == Terrain.EMPTY) assertTrue( seen[c], "stone cut off at " + c % W + "," + c / W );
		}
		for (int stand : SanctuaryLayout.lightSpots( 1 )) assertTrue( seen[stand] );
	}

	// ---- room props: one predicate for every picker ----

	@Test
	void roomPropsAreTheStatuesAndTheCandles() {
		Set<Integer> props = new HashSet<>();
		for (int c : MotherRoomTiles.statueCells()) props.add( c );
		for (int c : SanctuaryLayout.candleCells( 1 )) props.add( c );
		for (int c = 0; c < MAP.length; c++) assertEquals( props.contains( c ), SanctuaryLayout.isRoomProp( 1, c ), "cell " + c );
		assertFalse( SanctuaryLayout.isRoomProp( 1, -1 ) );
		assertFalse( SanctuaryLayout.isRoomProp( 1, MAP.length ) );
		for (int lair : new int[]{ 0, 2, 3 }) assertFalse( SanctuaryLayout.isRoomProp( lair, cell( 1, 5 ) ) );
	}

	@Test
	void noPickerTakesARoomProp() {
		Set<Integer> curse = new HashSet<>();
		for (int c : SanctuaryLayout.puddleCells( 1 )) curse.add( c );
		for (int c = 0; c < MAP.length; c++) {
			if (!SanctuaryLayout.isRoomProp( 1, c )) continue;
			assertFalse( curse.contains( c ), "curse candidates" );
			assertFalse( SanctuaryLayout.pickableStone( 1, c, false, false ), "beam patch, safe tile, cleanse patch" );
			assertFalse( SanctuaryLayout.pickableFloor( 1, c, false, false ), "curse route and beam fronts" );
		}
		assertTrue( SanctuaryLayout.pickableStone( 1, cell( 2, 6 ), false, false ) );
		assertTrue( SanctuaryLayout.pickableFloor( 1, cell( 7, 1 ), false, false ), "the niche is floor of her room" );
		assertFalse( SanctuaryLayout.pickableStone( 1, cell( 7, 1 ), false, false ), "but not her arena" );
		assertFalse( SanctuaryLayout.pickableStone( 1, cell( 2, 6 ), true, false ), "solid" );
		assertFalse( SanctuaryLayout.pickableStone( 1, cell( 7, 8 ), false, true ), "water" );
		assertFalse( SanctuaryLayout.pickableFloor( 1, cell( 3, 17 ), false, false ), "the nave" );
	}

	// ---- saves ----

	@Test
	void anOldSaveGetsItsStatuesAndIslandsRestamped() {
		int[] old = MAP.clone();
		for (int s : MotherRoomTiles.statueCells()) old[s] = Terrain.EMPTY;
		old[cell( 13, 5 )] = Terrain.SECRET_TRAP;
		old[cell( 6, 13 )] = Terrain.STATUE;           //the saints' first spots, by the door
		old[cell( 8, 13 )] = Terrain.STATUE;
		for (int c : SanctuaryLayout.islandCells( 1 )) old[c] = Terrain.EMPTY;
		Set<Integer> found = new HashSet<>();
		for (int c : SanctuaryLayout.restampCells( 1, old )) found.add( c );
		assertTrue( found.contains( cell( 1, 5 ) ), "a statue comes back" );
		assertTrue( found.contains( cell( 13, 5 ) ), "a statue comes back over a hidden curse tile" );
		assertTrue( found.contains( cell( 6, 13 ) ), "an old statue spot goes back to stone" );
		assertTrue( found.contains( cell( 8, 13 ) ) );
		for (int c : SanctuaryLayout.islandCells( 1 )) {
			assertEquals( Terrain.EMPTY_SP, MAP[c] );
			assertTrue( found.contains( c ), "islands are stamped EMPTY_SP" );
		}
		int[] fixed = old.clone();
		for (int c : found) fixed[c] = MAP[c];
		assertEquals( 0, SanctuaryLayout.restampCells( 1, fixed ).length, "idempotent" );
		assertEquals( 0, SanctuaryLayout.restampCells( 1, MAP ).length );
	}

	@Test
	void restampNeverStampsAStatueUnderACharOrAHeap() {
		int[] old = MAP.clone();
		for (int st : MotherRoomTiles.statueCells()) old[st] = Terrain.EMPTY;
		old[cell( 6, 13 )] = Terrain.STATUE;
		boolean[] occupied = new boolean[MAP.length];
		occupied[cell( 1, 5 )] = true;             //the hero, a mob or an item lies there
		occupied[cell( 6, 13 )] = true;            //freeing an old statue spot is always safe
		Set<Integer> found = new HashSet<>();
		for (int c : SanctuaryLayout.restampCells( 1, old, occupied )) found.add( c );
		assertFalse( found.contains( cell( 1, 5 ) ), "waits for the next load" );
		assertTrue( found.contains( cell( 13, 5 ) ) );
		assertTrue( found.contains( cell( 6, 13 ) ) );
		assertTrue( SanctuaryLayout.restampSkipped( 1, old, occupied ) );
		assertFalse( SanctuaryLayout.restampSkipped( 1, old, new boolean[MAP.length] ) );
		assertEquals( SanctuaryLayout.restampCells( 1, old ).length, SanctuaryLayout.restampCells( 1, old, new boolean[MAP.length] ).length );
	}

	@Test
	void aSkippedRestampIsSavedAndRunsAgainOnTheNextLoad() {
		PoolState pool = new PoolState( MAP.length );
		pool.restampPending = true;
		com.watabou.utils.Bundle bundle = new com.watabou.utils.Bundle();
		pool.storeInBundle( bundle );
		PoolState loaded = new PoolState( MAP.length );
		loaded.restoreFromBundle( bundle );
		assertTrue( loaded.oldMap, "a pending restamp reads as an old map" );
		assertFalse( loaded.wipesPuddles(), "a retry on a current map keeps the laid curse tiles" );
		loaded.restoreFromBundle( new com.watabou.utils.Bundle() );
		assertTrue( loaded.wipesPuddles(), "a truly old map still clears its open puddles" );
		pool.restampPending = false;
		bundle = new com.watabou.utils.Bundle();
		pool.storeInBundle( bundle );
		loaded.restoreFromBundle( bundle );
		assertFalse( loaded.oldMap );
	}

	@Test
	void theMapVersionIsBumpedForTheStatues() {
		assertEquals( 7, PoolState.MAP_VERSION );
	}

	// ---- the room atlas (labyrinth_mother_room.png) ----

	@Test
	void groundIsTheFloorOutsideTheRingAndBakedFloorRingOrCollarInsideIt() {
		assertEquals( MotherRoomTiles.floorFrame( 1, 5 ), MotherRoomTiles.groundFrame( MAP, W, cell( 1, 5 ) ), "outside the ring: plain floor" );
		assertEquals( MotherRoomTiles.floorFrame( 7, 1 ), MotherRoomTiles.groundFrame( MAP, W, cell( 7, 1 ) ), "the niche" );
		int ring = MotherRoomTiles.RING_BASE;
		assertEquals( ring + ( 4 - 3 ) * 11 + ( 2 - 2 ), MotherRoomTiles.groundFrame( MAP, W, cell( 2, 4 ) ), "floor + ring, by place in the ring" );
		assertEquals( ring + ( 8 - 3 ) * 11 + ( 7 - 2 ), MotherRoomTiles.groundFrame( MAP, W, cell( 7, 8 ) ), "the pond's own cell: collar + ring" );
		assertEquals( -1, MotherRoomTiles.groundFrame( MAP, W, cell( 2, 3 ) ), "a wall in the ring's square" );
		assertEquals( -1, MotherRoomTiles.groundFrame( MAP, W, cell( 7, 3 ) ), "the altar keeps its own tile" );
		assertEquals( -1, MotherRoomTiles.groundFrame( MAP, W, cell( 3, 15 ) ), "the nave" );
		for (int s : MotherRoomTiles.statueCells()) assertTrue( MotherRoomTiles.groundFrame( MAP, W, s ) >= 0, "floor under a statue" );
	}

	@Test
	void terrainHoldsBasinWallsDecoStatuesAndCandlesOnePerCell() {
		assertEquals( MotherRoomTiles.BASIN_BASE, MotherRoomTiles.terrainFrame( MAP, W, cell( 4, 5 ), false ) );
		assertEquals( MotherRoomTiles.BASIN_BASE + 48, MotherRoomTiles.terrainFrame( MAP, W, cell( 10, 11 ), false ) );
		assertEquals( MotherRoomTiles.WALL_BASE, MotherRoomTiles.terrainFrame( MAP, W, cell( 2, 3 ), false ), "plain face" );
		assertEquals( MotherRoomTiles.WALL_BASE + 4 + 1, MotherRoomTiles.terrainFrame( MAP, W, cell( 1, 4 ), true ), "alt, open right" );
		assertEquals( MotherRoomTiles.WALL_BASE + ( MotherRoomTiles.ICON + 1 ) * 8, MotherRoomTiles.terrainFrame( MAP, W, cell( 4, 2 ), false ) );
		assertEquals( MotherRoomTiles.WALL_BASE + ( MotherRoomTiles.WINDOW + 1 ) * 8 + 4, MotherRoomTiles.terrainFrame( MAP, W, cell( 8, 2 ), true ) );
		assertEquals( MotherRoomTiles.WALL_BASE, MotherRoomTiles.terrainFrame( MAP, W, cell( 7, 2 ), false ), "the sealed wall is plain" );
		for (int s : MotherRoomTiles.statueCells()) assertEquals( MotherRoomTiles.STATUE, MotherRoomTiles.terrainFrame( MAP, W, s, false ) );
		int[] candles = SanctuaryLayout.candleCells( 1 );
		for (int c : candles) {
			assertEquals( MotherRoomTiles.CANDLE_BASE + MotherRoomTiles.candleFrame( c ), MotherRoomTiles.terrainFrame( MAP, W, c, false ) );
		}
		assertEquals( -1, MotherRoomTiles.terrainFrame( MAP, W, cell( 1, 6 ), false ), "plain floor" );
		assertEquals( -1, MotherRoomTiles.terrainFrame( MAP, W, cell( 0, 0 ), false ), "a wall top is no terrain" );
	}

	@Test
	void depthIsDrawnFaintOverTheBasinSquare() {
		assertEquals( MotherRoomTiles.DEPTH_BASE, MotherRoomTiles.depthFrame( 4, 5 ) );
		assertEquals( MotherRoomTiles.DEPTH_BASE + 48, MotherRoomTiles.depthFrame( 10, 11 ) );
		assertEquals( 0.2f, MotherRoomTiles.DEPTH_ALPHA, 0.0001f );
	}

	@Test
	void wallsAreTopsAndOverhangsOnly() {
		assertEquals( MotherRoomTiles.TOP_BASE, MotherRoomTiles.wallFrame( MAP, W, cell( 0, 0 ) ) );
		assertEquals( MotherRoomTiles.TOP_BASE + 4, MotherRoomTiles.wallFrame( MAP, W, cell( 11, 2 ) ) );
		assertEquals( MotherRoomTiles.TOP_BASE + 16, MotherRoomTiles.wallFrame( MAP, W, cell( 7, 1 ) ), "overhang" );
		assertEquals( MotherRoomTiles.TOP_BASE + 16 + 1, MotherRoomTiles.wallFrame( MAP, W, cell( 6, 13 ) ), "coping by the door, open down-right" );
		assertEquals( MotherRoomTiles.TOP_BASE + 16 + 2, MotherRoomTiles.wallFrame( MAP, W, cell( 8, 13 ) ), "coping by the door, open down-left" );
		for (int s : MotherRoomTiles.statueCells()) {
			assertEquals( -1, MotherRoomTiles.wallFrame( MAP, W, s ), "nothing above characters on a saint: it stands clear of every coping" );
			assertEquals( -1, MotherRoomTiles.wallFrame( MAP, W, s - W ), "no statue overhang" );
		}
		assertEquals( -1, MotherRoomTiles.wallFrame( MAP, W, cell( 4, 4 ) ) );
	}

	@Test
	void theAtlasRegionsDoNotOverlapAndFitSixteenRows() {
		assertEquals( 16, MotherRoomTiles.RING_BASE );
		assertEquals( MotherRoomTiles.RING_BASE + 121, MotherRoomTiles.BASIN_BASE );
		assertEquals( MotherRoomTiles.BASIN_BASE + 49, MotherRoomTiles.WALL_BASE );
		assertEquals( MotherRoomTiles.WALL_BASE + 32, MotherRoomTiles.STATUE );
		assertEquals( MotherRoomTiles.STATUE + 1, MotherRoomTiles.CANDLE_BASE );
		assertEquals( MotherRoomTiles.CANDLE_BASE + 4, MotherRoomTiles.TOP_BASE );
		assertEquals( MotherRoomTiles.TOP_BASE + 20, MotherRoomTiles.DEPTH_BASE );
		assertEquals( 19 * 16, ( ( MotherRoomTiles.DEPTH_BASE + 49 + 15 ) / 16 ) * 16, "19 rows of 16" );
	}

	// ---- her room's church door ----

	@Test
	void theRoomDoorShowsItsStateInTheAtlas() {
		int door = SanctuaryLayout.lockedDoorCell( 1 );
		int[] map = MAP.clone();
		assertEquals( 296, MotherRoomTiles.DOOR_CLOSED );
		assertEquals( 297, MotherRoomTiles.DOOR_OPEN );
		assertEquals( 298, MotherRoomTiles.DOOR_LOCKED );
		assertEquals( 299, MotherRoomTiles.DOOR_TOP );
		assertEquals( 300, MotherRoomTiles.DOOR_TOP_OPEN );
		assertEquals( MotherRoomTiles.DOOR_LOCKED, MotherRoomTiles.terrainFrame( map, W, door, false ), "locked at first" );
		assertEquals( MotherRoomTiles.DOOR_TOP, MotherRoomTiles.wallFrame( map, W, door - W ) );
		map[door] = Terrain.DOOR;
		assertEquals( MotherRoomTiles.DOOR_CLOSED, MotherRoomTiles.terrainFrame( map, W, door, true ) );
		assertEquals( MotherRoomTiles.DOOR_TOP, MotherRoomTiles.wallFrame( map, W, door - W ) );
		map[door] = Terrain.OPEN_DOOR;
		assertEquals( MotherRoomTiles.DOOR_OPEN, MotherRoomTiles.terrainFrame( map, W, door, false ) );
		assertEquals( MotherRoomTiles.DOOR_TOP_OPEN, MotherRoomTiles.wallFrame( map, W, door - W ) );
		map[door] = Terrain.HERO_LKD_DR;
		assertEquals( MotherRoomTiles.DOOR_LOCKED, MotherRoomTiles.terrainFrame( map, W, door, false ) );
		map[door] = Terrain.EMPTY;
		assertEquals( -1, MotherRoomTiles.terrainFrame( map, W, door, false ), "no door, nothing drawn" );
		assertEquals( -1, MotherRoomTiles.terrainFrame( MAP, W, door - 1, false ), "the door row's walls face the nave" );
		assertEquals( -1, MotherRoomTiles.terrainFrame( MAP, W, SanctuaryLayout.lairEntranceCell( 1 ), false ), "only her room's door" );
	}

	@Test
	void lairOneUsesTheNaveFeaturesSoTheStockDoorLeafNeverCoversOurs() {
		assertEquals( "environment/custom_tiles/labyrinth_nave_features.png", GroveTiles.featuresTex( 1 ) );
		assertEquals( com.shatteredpixel.shatteredpixeldungeon.Assets.Environment.TERRAIN_FEATURES, GroveTiles.featuresTex( 2 ) );
		assertEquals( com.shatteredpixel.shatteredpixeldungeon.Assets.Environment.TERRAIN_FEATURES, GroveTiles.featuresTex( 5 ) );
		assertNotEquals( GroveTiles.featuresTex( 1 ), GroveTiles.featuresTex( 0 ), "the grove keeps its own" );
	}

	// ---- a layer's own tilemap takes level cells (GameScene.updateMap) ----

	@Test
	void aLevelCellBecomesTheLayersLocalCellOrNothing() {
		//the pond: 7 x 7 from (4, 5) on a 15-wide level
		assertEquals( 0, LayerTilemap.localCell( cell( 4, 5 ), W, 4, 5, 7, 7 ) );
		assertEquals( 48, LayerTilemap.localCell( cell( 10, 11 ), W, 4, 5, 7, 7 ) );
		assertEquals( 7 + 2, LayerTilemap.localCell( cell( 6, 6 ), W, 4, 5, 7, 7 ) );
		assertEquals( -1, LayerTilemap.localCell( cell( 11, 5 ), W, 4, 5, 7, 7 ), "right of it" );
		assertEquals( -1, LayerTilemap.localCell( cell( 3, 8 ), W, 4, 5, 7, 7 ), "left of it, never wrapped into the row" );
		assertEquals( -1, LayerTilemap.localCell( cell( 7, 12 ), W, 4, 5, 7, 7 ), "below" );
		assertEquals( -1, LayerTilemap.localCell( cell( 7, 2 ), W, 4, 5, 7, 7 ), "above" );
		assertEquals( -1, LayerTilemap.localCell( -1, W, 4, 5, 7, 7 ) );
		assertEquals( cell( 9, 30 ), LayerTilemap.localCell( cell( 9, 30 ), W, 0, 0, W, H ), "a whole-level layer keeps the cell" );
		for (int c = 0; c < W * H; c++) {
			int local = LayerTilemap.localCell( c, W, 4, 5, 7, 7 );
			assertTrue( local >= -1 && local < 49, "never past the layer: " + local );
		}
	}

	// ---- layers (CityBossLevel's ground / terrain / wall visuals) ----

	private static List<List<CustomTilemap>> laid( boolean current ) {
		List<CustomTilemap> tiles = new ArrayList<>(), terrain = new ArrayList<>(), walls = new ArrayList<>();
		MotherRoomTiles.ensureLayers( tiles, terrain, walls, current, W, H );
		List<List<CustomTilemap>> all = new ArrayList<>();
		all.add( tiles );
		all.add( terrain );
		all.add( walls );
		return all;
	}

	private static List<Class<?>> classes( List<CustomTilemap> list ) {
		List<Class<?>> out = new ArrayList<>();
		for (CustomTilemap t : list) out.add( t.getClass() );
		return out;
	}

	@Test
	void layersAreLaidInOneFixedOrder() {
		List<List<CustomTilemap>> all = laid( true );
		assertEquals( MotherRoomTiles.tileOrder(), classes( all.get( 0 ) ) );
		assertEquals( java.util.Arrays.asList( MotherRoomVisuals.CustomTerrainVisuals.class ), classes( all.get( 1 ) ) );
		assertEquals( java.util.Arrays.asList( MotherRoomVisuals.CustomWallVisuals.class ), classes( all.get( 2 ) ) );
		List<Class<?>> order = classes( all.get( 0 ) );
		assertTrue( order.indexOf( MotherRoomVisuals.PondWater.class ) < order.indexOf( CursedWaterTilemap.class ) );
		assertTrue( order.indexOf( CursedWaterTilemap.class ) < order.indexOf( MotherRoomVisuals.CustomGroundVisuals.class ),
				"the ground's collar clips the water and its curse to the round pond" );
		assertTrue( order.indexOf( MotherRoomVisuals.CustomGroundVisuals.class ) < order.indexOf( CursedWaterTilemap.PuddleLayer.class ) );
		assertTrue( order.indexOf( CursedWaterTilemap.PuddleLayer.class ) < order.indexOf( FadingCurse.class ) );
		assertTrue( order.indexOf( FadingCurse.class ) < order.indexOf( MotherRoomVisuals.BasinDepth.class ), "the depth over the curse, as before" );
		assertEquals( IslandTilemap.class, order.get( order.size() - 1 ), "the nave's islands last" );
		for (List<CustomTilemap> list : all) for (CustomTilemap t : list) assertTrue( t instanceof MotherRoomTiles.Layer );
	}

	@Test
	void reloadingNeverDoublesALayerAndKeepsOtherLayers() {
		List<CustomTilemap> tiles = new ArrayList<>(), terrain = new ArrayList<>(), walls = new ArrayList<>();
		CustomTilemap foreign = new GroveRingTilemap();
		tiles.add( foreign );
		for (int i = 0; i < 3; i++) MotherRoomTiles.ensureLayers( tiles, terrain, walls, true, W, H );
		int count = tiles.size();
		assertEquals( MotherRoomTiles.tileOrder().size() + 1, count );
		assertEquals( 1, terrain.size() );
		assertEquals( 1, walls.size() );
		assertTrue( tiles.contains( foreign ) );
		tiles.add( new CursedWaterTilemap() );
		tiles.add( new FadingCurse() );
		tiles.add( new IslandTilemap() );
		MotherRoomTiles.ensureLayers( tiles, terrain, walls, true, W, H );
		assertEquals( count, tiles.size(), "an old save's stray layers go too" );
	}

	@Test
	void noPoolNoMotherLayers() {
		List<CustomTilemap> tiles = new ArrayList<>(), terrain = new ArrayList<>(), walls = new ArrayList<>();
		MotherRoomTiles.ensureLayers( tiles, terrain, walls, true, W, H );
		MotherRoomTiles.ensureLayers( tiles, terrain, walls, false, W, H );
		assertEquals( 0, tiles.size() + terrain.size() + walls.size() );
	}

	@Test
	void layerRectsMatchThePlan() {
		List<List<CustomTilemap>> all = laid( true );
		int rows = MotherRoomTiles.roomRows( W );
		for (CustomTilemap t : all.get( 0 )) {
			if (t instanceof MotherRoomVisuals.PondWater || t instanceof MotherRoomVisuals.BasinDepth) assertRect( t, 4, 5, 7, 7 );
			else if (t instanceof MotherRoomVisuals.CustomGroundVisuals) assertRect( t, 0, 0, W, rows );
			else assertRect( t, 0, 0, W, H );
		}
		assertRect( all.get( 1 ).get( 0 ), 0, 0, W, rows + 1 );
		assertRect( all.get( 2 ).get( 0 ), 0, 0, W, rows + 1 );
		assertEquals( SanctuaryLayout.lockedDoorCell( 1 ) / W, rows, "terrain and walls reach the door's row, so its changes reach them" );
		assertNotEquals( 0, rows );
	}

	private static void assertRect( CustomTilemap t, int x, int y, int w, int h ) {
		String name = t.getClass().getSimpleName();
		assertEquals( x, t.tileX, name );
		assertEquals( y, t.tileY, name );
		assertEquals( w, t.tileW, name );
		assertEquals( h, t.tileH, name );
	}

	// ---- the altar ----

	@Test
	void theAltarCellsFollowTheDepthCellsAtTheEndOfTheAtlas() {
		assertEquals( MotherRoomTiles.DEPTH_BASE + 49, MotherRoomTiles.ALTAR_BASE );
		assertEquals( MotherRoomTiles.ALTAR_BASE, MotherRoomTiles.ALTAR );
		assertEquals( MotherRoomTiles.ALTAR_BASE + 1, MotherRoomTiles.ALTAR_LIT );
		assertEquals( MotherRoomTiles.ALTAR_BASE + 3, MotherRoomTiles.CHEST_DAIS );
	}

	@Test
	void theAltarShowsItsDarkRuneUntilTheRitualLightsItThenBreathesBetweenTwoLitFrames() {
		int altar = SanctuaryLayout.altarCell( 1 );
		assertEquals( cell( 7, 3 ), altar );
		assertEquals( MotherRoomTiles.ALTAR, MotherRoomTiles.terrainFrame( MAP, W, altar, false, false, 0 ) );
		assertEquals( MotherRoomTiles.ALTAR, MotherRoomTiles.terrainFrame( MAP, W, altar, false, false, 7 ), "the beat means nothing while dark" );
		assertEquals( MotherRoomTiles.ALTAR_LIT, MotherRoomTiles.terrainFrame( MAP, W, altar, false, true, 0 ) );
		assertEquals( MotherRoomTiles.ALTAR_LIT + 1, MotherRoomTiles.terrainFrame( MAP, W, altar, false, true, 1 ) );
		assertEquals( MotherRoomTiles.ALTAR_LIT, MotherRoomTiles.terrainFrame( MAP, W, altar, false, true, 2 ) );
		assertEquals( MotherRoomTiles.ALTAR_LIT + 1, MotherRoomTiles.terrainFrame( MAP, W, altar, false, true, -1 ), "a negative beat still lands on a frame" );
		assertEquals( MotherRoomTiles.ALTAR, MotherRoomTiles.terrainFrame( MAP, W, altar, false ), "the old four-argument call is the dark altar" );
	}

	@Test
	void theChestCellIsADaisAndNothingElseGetsAnAltarFrame() {
		int chest = SanctuaryLayout.chestCell( 1 );
		assertEquals( MotherRoomTiles.CHEST_DAIS, MotherRoomTiles.terrainFrame( MAP, W, chest, false, true, 0 ) );
		assertEquals( MotherRoomTiles.CHEST_DAIS, MotherRoomTiles.terrainFrame( MAP, W, chest, false, false, 0 ) );
		for (int c = 0; c < MAP.length; c++) {
			if (c == chest || c == SanctuaryLayout.altarCell( 1 ) || c == SanctuaryLayout.lockedDoorCell( 1 )) continue;
			int frame = MotherRoomTiles.terrainFrame( MAP, W, c, false, true, 1 );
			assertTrue( frame < MotherRoomTiles.ALTAR_BASE, "cell " + c + " is no altar cell" );
		}
	}

	//The collar paints floor over everything outside the drawn round pond (radius 47.5 px about the basin's middle), so a water
	//cell that is mostly outside it would look like dry stone with her standing on it.
	@Test
	void everyWaterCellOfHerRoomIsMostlyInsideTheDrawnPond() {
		double centre = ( MotherRoomTiles.BASIN_SIZE * 16 - 1 ) / 2.0;
		int roomEnd = SanctuaryLayout.lockedDoorCell( 1 ) / W;
		for (int y = 0; y < roomEnd; y++) {
			for (int x = 0; x < W; x++) {
				if (MAP[cell( x, y )] != Terrain.WATER) continue;
				int covered = 0;
				for (int j = 0; j < 16; j++) {
					for (int i = 0; i < 16; i++) {
						double dx = ( x - MotherRoomTiles.BASIN_X ) * 16 + i - centre, dy = ( y - MotherRoomTiles.BASIN_Y ) * 16 + j - centre;
						if (dx * dx + dy * dy >= 47.5 * 47.5) covered++;
					}
				}
				assertTrue( covered <= 128, "water cell " + x + "," + y + " is " + covered + "/256 under the collar" );
			}
		}
	}

	@Test
	void anOldSaveWithTheBiggerPondIsRestampedToStone() {
		int[] old = MAP.clone();
		int[] corners = { cell( 6, 5 ), cell( 4, 8 ), cell( 10, 8 ), cell( 7, 11 ) };
		for (int c : corners) old[c] = Terrain.WATER;
		List<Integer> found = new ArrayList<>();
		for (int c : SanctuaryLayout.restampCells( 1, old )) found.add( c );
		for (int c : corners) assertTrue( found.contains( c ), "restamped " + c );
		assertEquals( Terrain.EMPTY, MAP[cell( 4, 8 )] );
	}
}
