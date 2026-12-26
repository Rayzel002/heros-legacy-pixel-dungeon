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

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.shatteredpixel.shatteredpixeldungeon.levels.Terrain;

import org.junit.jupiter.api.Test;

//The deer's scanning light and the fawn mirrors on the real map: eight octants, shadows behind turned-away mirrors, reflections off
//facing ones, and the proof that standing still never works. Uses the real ShadowCaster, MirrorField and the same GazeRules the deer plays with.
class GazePlanTest {

	private static final int LAIR = DeerRules.LAIR;
	private static final int W = SanctuaryLayout.lairWidth( LAIR );
	private static final int H = SanctuaryLayout.lairHeight( LAIR );
	private static final int DEER = SanctuaryLayout.beastCell( LAIR );

	private static int cell( int x, int y ) {
		return y * W + x;
	}

	private static boolean[] solid() {
		int[] tiles = SanctuaryLayout.lairTiles( LAIR );
		boolean[] solid = new boolean[tiles.length];
		for (int c = 0; c < tiles.length; c++) solid[c] = tiles[c] == Terrain.WALL || tiles[c] == Terrain.LOCKED_DOOR;
		return solid;
	}

	private static GazeArena arena() {
		return new GazeArena( DEER, W, H, solid(), SanctuaryLayout.gazeRoom( LAIR ), SanctuaryLayout.doorLane( LAIR ) );
	}

	private static boolean contains( int[] cells, int cell ) {
		for (int c : cells) if (c == cell) return true;
		return false;
	}

	// ---- octants ----

	@Test
	void octantOfCompassPoints() {
		assertEquals( 0, GazePlan.octantOf( 0, -3 ) );
		assertEquals( 1, GazePlan.octantOf( 3, -3 ) );
		assertEquals( 2, GazePlan.octantOf( 3, 0 ) );
		assertEquals( 3, GazePlan.octantOf( 3, 3 ) );
		assertEquals( 4, GazePlan.octantOf( 0, 3 ) );
		assertEquals( 5, GazePlan.octantOf( -3, 3 ) );
		assertEquals( 6, GazePlan.octantOf( -3, 0 ) );
		assertEquals( 7, GazePlan.octantOf( -3, -3 ) );
		assertEquals( -1, GazePlan.octantOf( 0, 0 ), "his own cell is in none" );
	}

	@Test
	void exactDiagonalsGoToDiagonalOctants() {
		for (int k = 1; k <= 20; k++) {
			assertEquals( 1, GazePlan.octantOf( k, -k ) );
			assertEquals( 3, GazePlan.octantOf( k, k ) );
			assertEquals( 5, GazePlan.octantOf( -k, k ) );
			assertEquals( 7, GazePlan.octantOf( -k, -k ) );
			assertEquals( 0, GazePlan.octantOf( 0, -k ) );
			assertEquals( 2, GazePlan.octantOf( k, 0 ) );
		}
	}

	@Test
	void noCellOnABoundary() {
		for (int dx = -20; dx <= 20; dx++) {
			for (int dy = -20; dy <= 20; dy++) {
				if (dx == 0 && dy == 0) continue;
				int a = Math.abs( dx ), b = Math.abs( dy );
				assertNotEquals( 2 * b * b, ( a + b ) * ( a + b ), "(" + dx + "," + dy + ") sits on an axis boundary" );
				assertNotEquals( 2 * a * a, ( a + b ) * ( a + b ), "(" + dx + "," + dy + ") sits on an axis boundary" );
			}
		}
	}

	@Test
	void eightWedgesPartitionTheRoom() {
		boolean[] room = SanctuaryLayout.gazeRoom( LAIR );
		int roomCells = 0;
		for (boolean in : room) if (in) roomCells++;
		int total = 0;
		java.util.Set<Integer> seen = new java.util.HashSet<>();
		for (int o = 0; o < GazePlan.OCTANTS; o++) {
			for (int c : GazePlan.wedge( DEER, o, W, H, room )) {
				assertTrue( seen.add( c ), "cell " + c + " is in two wedges" );
				total++;
			}
		}
		assertEquals( roomCells - 1, total, "every room cell but his own is in one wedge" );
		assertFalse( seen.contains( DEER ) );
	}

	@Test
	void nextTurnsClockwiseAndWraps() {
		assertEquals( 1, GazePlan.next( 0 ) );
		assertEquals( 0, GazePlan.next( 7 ) );
	}

	@Test
	void startOctantFacesAwayFromTheHero() {
		//hero north of him: the light starts south; hero in the south-west: it starts north-east
		assertEquals( 4, GazePlan.startOctant( DEER, cell( 7, 2 ), W ) );
		assertEquals( 1, GazePlan.startOctant( DEER, cell( 4, 10 ), W ) );
		assertEquals( 6, GazePlan.startOctant( DEER, cell( 12, 7 ), W ) );
	}

	// ---- the mirrors ----

	private static final int NE_OFF = cell( 10, 5 );

	private static boolean[] none() {
		return new boolean[W * H];
	}

	private static MirrorField field( int... cells ) {
		MirrorField field = new MirrorField();
		for (int c : cells) assertTrue( field.born( c ) );
		return field;
	}

	private static GazeClock started( int octant, boolean grace ) {
		GazeClock clock = new GazeClock();
		clock.start( octant );
		if (!grace) clock.graceLeft = 0;
		return clock;
	}

	private static int countOf( int[] cells, int cell ) {
		int n = 0;
		for (int c : cells) if (c == cell) n++;
		return n;
	}

	@Test
	void aMirrorCastsAShadowBehindItUntilItReflects() {
		GazeArena arena = arena();
		MirrorField mirrors = field( NE_OFF );

		int[] shadow = GazeRules.shadowCells( arena, mirrors );

		assertTrue( shadow.length >= 2, "shadow cells: " + shadow.length );
		for (int c : shadow) {
			assertTrue( Math.max( Math.abs( c % W - DEER % W ), Math.abs( c / W - DEER / W ) ) >= 3, "behind the mirror, not before it" );
			int octant = GazePlan.octantOf( c % W - DEER % W, c / W - DEER / W );
			assertTrue( octant == 1 || octant == 2 );
		}
		assertEquals( 0, GazeRules.shadowCells( arena, new MirrorField() ).length, "the bare cavern has no shadow" );
		int[] reach = GazeRules.reach( arena, mirrors, 1 );
		assertTrue( contains( reach, NE_OFF ), "the mirror itself is lit" );
		assertFalse( contains( reach, shadow[0] ), "the shadow is not lit" );
	}

	@Test
	void aLitMirrorAddsBetweenCellsAndDeerToReach() {
		GazeArena arena = arena();

		int[] reach = GazeRules.reach( arena, field( NE_OFF ), 1 );

		assertTrue( contains( reach, NE_OFF ) );
		for (int c : MirrorPlan.between( DEER, NE_OFF, W )) assertTrue( contains( reach, c ), "between cell " + c % W + "," + c / W );
		assertTrue( contains( reach, DEER ), "the light comes back to him" );
		assertFalse( contains( GazeRules.reach( arena, field( NE_OFF ), 5 ), DEER ), "and only in its own octant" );
	}

	@Test
	void reflectDealsSixAndShatters() {
		GazeArena arena = arena();
		MirrorField mirrors = field( NE_OFF );
		GazeClock clock = started( 1, false );
		GazeRules.warn( clock, mirrors, arena, 0f );
		assertArrayEquals( new int[]{ NE_OFF }, clock.mirrors );

		GazeRules.Result result = GazeRules.land( clock, mirrors, arena, false );

		assertEquals( 1, result.deerHits );
		assertEquals( 6, DeerRules.REFLECT_DAMAGE );
		assertArrayEquals( new int[]{ NE_OFF }, result.shattered );
		assertFalse( mirrors.has( NE_OFF ) );
		assertFalse( contains( result.hit, DEER ), "his own cell is never in the cells hit" );
		assertEquals( 2, clock.next, "the light moved clockwise" );
	}

	//A body on a cell between takes the gaze but never stops the reflection.
	@Test
	void bodyOnBetweenCellTakesGazeAndDeerStillTakesTheReflection() {
		GazeArena arena = arena();
		MirrorField mirrors = field( NE_OFF );
		GazeClock clock = started( 1, false );
		GazeRules.warn( clock, mirrors, arena, 0f );
		int between = MirrorPlan.between( DEER, NE_OFF, W )[0];

		GazeRules.Result result = GazeRules.land( clock, mirrors, arena, false );

		assertEquals( 1, countOf( result.hit, between ) );
		assertEquals( 1, result.deerHits );
		assertFalse( mirrors.has( NE_OFF ) );
	}

	@Test
	void aShadowedMirrorWaitsUntilTheFrontOneShattersThenReflectsLater() {
		GazeArena arena = arena();
		int front = cell( 9, 5 ), back = cell( 11, 3 );
		MirrorField mirrors = field( front, back );
		GazeClock clock = started( 1, false );

		GazeRules.warn( clock, mirrors, arena, 0f );
		assertArrayEquals( new int[]{ front }, clock.mirrors, "only the front one is in his light" );
		assertFalse( GazeRules.facingLit( arena, mirrors, back ) );
		GazeRules.Result first = GazeRules.land( clock, mirrors, arena, false );
		assertEquals( 1, first.deerHits );
		assertTrue( mirrors.has( back ), "it was in the dark and stays" );
		assertTrue( GazeRules.facingLit( arena, mirrors, back ), "the shadow went with the front mirror" );

		//a circle later his light reaches it
		float now = 1f;
		int second = 0;
		for (int turn = 0; turn < 2 * GazePlan.OCTANTS && second == 0; turn++, now += 1f) {
			GazeRules.warn( clock, mirrors, arena, now );
			if (clock.dueToLand( now + 1f )) second += GazeRules.land( clock, mirrors, arena, false ).deerHits;
		}
		assertEquals( 1, second );
		assertEquals( 0, mirrors.count() );
	}

	@Test
	void unwarnedCellNeverHit() {
		GazeArena arena = arena();
		int mirror = cell( 9, 5 );
		MirrorField mirrors = field( mirror );
		GazeClock clock = started( 1, false );
		GazeRules.warn( clock, mirrors, arena, 0f );
		int[] warned = clock.cells.clone();
		int[] shadow = GazeRules.shadowCells( arena, mirrors );
		assertTrue( shadow.length > 0 );

		GazeRules.Result result = GazeRules.land( clock, mirrors, arena, false );

		for (int c : result.hit) assertTrue( contains( warned, c ), "nothing unwarned is ever hit" );
		for (int c : shadow) assertFalse( contains( result.hit, c ), "the shadow the mirror left is not hit this landing" );
	}

	@Test
	void graceLandingNeverReflectsOrShatters() {
		GazeArena arena = arena();
		MirrorField mirrors = field( NE_OFF );
		GazeClock clock = started( 1, true );
		GazeRules.warn( clock, mirrors, arena, 0f );

		GazeRules.Result result = GazeRules.land( clock, mirrors, arena, true );

		assertEquals( 0, result.hit.length );
		assertEquals( 0, result.deerHits );
		assertEquals( 0, result.shattered.length );
		assertTrue( mirrors.has( NE_OFF ) );
		assertEquals( 2, clock.next, "but the light still turns on" );
	}

	@Test
	void twoMirrorsInOneOctantBothReflect() {
		GazeArena arena = arena();
		MirrorField mirrors = field( NE_OFF, cell( 9, 4 ) );
		GazeClock clock = started( 1, false );
		GazeRules.warn( clock, mirrors, arena, 0f );
		assertEquals( 2, clock.mirrors.length );

		GazeRules.Result result = GazeRules.land( clock, mirrors, arena, false );

		assertEquals( 2, result.deerHits );
		assertEquals( 0, mirrors.count() );
	}

	@Test
	void facingMirrorShowsBrightOnlyWhereHisLightReaches() {
		GazeArena arena = arena();
		int front = cell( 9, 5 ), hidden = cell( 11, 3 ), open = cell( 5, 7 );
		MirrorField mirrors = new MirrorField();
		mirrors.born( front );
		mirrors.born( hidden );

		assertFalse( GazeRules.facingLit( arena, mirrors, hidden ), "inside another mirror's shadow: dull" );
		MirrorField alone = field( open );
		assertTrue( GazeRules.facingLit( arena, alone, open ), "in the open: it will work" );
		assertTrue( GazeRules.facingLit( arena, mirrors, front ) );
		assertFalse( GazeRules.facingLit( arena, mirrors, cell( 3, 3 ) ), "no mirror there" );
		mirrors.shatter( front );
		assertTrue( GazeRules.facingLit( arena, mirrors, hidden ), "the shadow is gone with its mirror" );
	}

	@Test
	void lightNeverEntersTheHall() {
		GazeArena arena = arena();
		int doorRow = SanctuaryLayout.lockedDoorCell( LAIR ) / W;
		MirrorField mirrors = field( cell( 7, 9 ), cell( 3, 11 ) );

		for (int o = 0; o < GazePlan.OCTANTS; o++) {
			for (int c : GazeRules.reach( arena, mirrors, o )) assertTrue( c / W <= doorRow );
		}
	}

	@Test
	void farCellIsTheLastRoomCellOnTheOctantCentreLine() {
		boolean[] room = SanctuaryLayout.gazeRoom( LAIR );

		assertEquals( cell( 7, 1 ), GazePlan.farCell( DEER, 0, W, H, room ) );
		assertEquals( cell( 13, 7 ), GazePlan.farCell( DEER, 2, W, H, room ) );
		int northwest = GazePlan.farCell( DEER, 7, W, H, room );
		assertTrue( room[northwest] );
		assertEquals( 7 - northwest % W, 7 - northwest / W, "on the diagonal" );
	}

	// ---- the turtle proofs ----

	private static boolean[] floorOfTheRoom() {
		boolean[] room = SanctuaryLayout.gazeRoom( LAIR );
		boolean[] floor = new boolean[room.length];
		int[] tiles = SanctuaryLayout.lairTiles( LAIR );
		int door = SanctuaryLayout.lockedDoorCell( LAIR );
		for (int c = 0; c < floor.length; c++) floor[c] = room[c] && c != DEER && c != door && tiles[c] == Terrain.EMPTY;
		return floor;
	}

	//Plays a deer turn by turn with a hero who never acts and the given mirrors: the warned octant lands, the next octant is warned.
	//Returns the first turn he is hit (-1 for never), the deer's hits from reflections, and the mirrors left.
	private static int[] standStill( int hero, int start, int turns, boolean grace, int... mirrorCells ) {
		GazeArena arena = arena();
		MirrorField mirrors = field( mirrorCells );
		GazeClock clock = started( start, grace );
		int firstHit = -1, reflections = 0;
		float now = 0f;
		for (int turn = 0; turn < turns; turn++, now += 1f) {
			if (clock.dueToLand( now )) {
				GazeRules.Result result = GazeRules.land( clock, mirrors, arena, clock.takeGrace() );
				if (firstHit < 0 && contains( result.hit, hero )) firstHit = turn;
				reflections += result.deerHits;
			}
			GazeRules.warn( clock, mirrors, arena, now );
		}
		return new int[]{ firstHit, reflections, mirrors.count() };
	}

	@Test
	void noCellIsSafeWithoutMirrors() {
		boolean[] floor = floorOfTheRoom();
		int tested = 0;
		for (int hero = 0; hero < floor.length; hero++) {
			if (!floor[hero]) continue;
			for (int start = 0; start < GazePlan.OCTANTS; start++) {
				tested++;
				int hit = standStill( hero, start, 12, false )[0];
				assertTrue( hit >= 0 && hit <= GazePlan.OCTANTS, "hit at turn " + hit + " at " + hero % W + "," + hero / W );
			}
		}
		assertTrue( tested > 800, "the proof covers every floor cell of the cavern: " + tested );
	}

	//A mirror hides the cells behind it for the pass that shatters it: after that one circle the next pass finds him.
	@Test
	void noCellBehindOneMirrorIsSafeLongerThanTwoCircles() {
		boolean[] floor = floorOfTheRoom();
		GazeArena arena = arena();
		int bound = 2 * GazePlan.OCTANTS + 1;
		int tested = 0;
		for (int mirror = 0; mirror < floor.length; mirror++) {
			if (!MirrorPlan.validBirth( arena, none(), mirror )) continue;
			for (int hero : GazeRules.shadowCells( arena, field( mirror ) )) {
				for (int start = 0; start < GazePlan.OCTANTS; start += 3) {
					tested++;
					int hit = standStill( hero, start, bound + 4, false, mirror )[0];
					assertTrue( hit >= 0 && hit <= bound, "mirror " + mirror % W + "," + mirror / W + " hero " + hero % W + ","
							+ hero / W + " start " + start + ": hit at " + hit );
				}
			}
		}
		assertTrue( tested > 300, "cases: " + tested );
	}

	//With the grace circle first, the same proof: grace, then one circle for the mirror, then the hit.
	@Test
	void noCellBehindOneMirrorIsSafeLongerThanGracePlusTwoCircles() {
		int mirror = cell( 7, 4 ), hero = cell( 7, 3 );
		int bound = DeerRules.GAZE_GRACE_TURNS + 2 * GazePlan.OCTANTS + 1;

		for (int start = 0; start < GazePlan.OCTANTS; start++) {
			int hit = standStill( hero, start, bound + 4, true, mirror )[0];
			assertTrue( hit >= 0 && hit <= bound, "start " + start + ": hit at " + hit );
		}
	}

	@Test
	void aLineOfMirrorsBuysOneCircleEach() {
		int[] line = { cell( 7, 5 ), cell( 7, 4 ) };
		int hero = cell( 7, 3 );
		int bound = 3 * GazePlan.OCTANTS + 1;

		for (int start = 0; start < GazePlan.OCTANTS; start++) {
			int[] result = standStill( hero, start, bound + 4, false, line );
			assertTrue( result[0] >= 0 && result[0] <= bound, "start " + start + ": hit at " + result[0] );
			assertEquals( 2, result[1], "both mirrors reflected" );
			assertEquals( 0, result[2] );
		}
	}

	//The deer's light hurts him only by mirrors that were there: a hero standing still among them loses nothing the mirrors did not earn.
	@Test
	void everyMirrorReflectsOnceAndIsGone() {
		for (int start = 0; start < GazePlan.OCTANTS; start++) {
			int[] result = standStill( cell( 1, 5 ), start, 3 * GazePlan.OCTANTS, false, cell( 7, 4 ), NE_OFF );
			assertEquals( DeerRules.MAX_MIRRORS, result[1] );
			assertEquals( 0, result[2] );
		}
	}
}
