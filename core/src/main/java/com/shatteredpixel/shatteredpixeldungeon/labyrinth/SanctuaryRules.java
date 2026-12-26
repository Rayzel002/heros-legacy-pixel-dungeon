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

//Pure rules for the Sanctuary: a hub and six lairs stored as depth 0 levels on branches 2 to 8
//(branch 1 is Shattered's own side branch). No engine imports, so they are unit-tested.
public class SanctuaryRules {

	public static final int LAIRS = 6;
	public static final int HUB_BRANCH = 2;
	public static final int FIRST_LAIR_BRANCH = 3;

	public static boolean isSanctuary( int depth, int branch ) {
		return depth == 0 && branch >= HUB_BRANCH && branch < FIRST_LAIR_BRANCH + LAIRS;
	}

	public static boolean isHub( int depth, int branch ) {
		return depth == 0 && branch == HUB_BRANCH;
	}

	//The lair (0..5) a level is, or -1 when it is not a lair.
	public static int lairOf( int depth, int branch ) {
		return isSanctuary( depth, branch ) && branch >= FIRST_LAIR_BRANCH ? branch - FIRST_LAIR_BRANCH : -1;
	}

	//An old quarry (saved before the dying barbarian existed) is topped up with him; no other lair has one.
	public static boolean needsBarbarian( int lair, boolean present ) {
		return lair == 0 && !present;
	}

	public static int branchOf( int lair ) {
		return FIRST_LAIR_BRANCH + lair;
	}

	//The town gate goes to the Sanctuary until the character has a core; after that it goes to the regions.
	public static boolean gateLeadsToSanctuary( boolean hasCore, boolean sanctuaryDone ) {
		return !hasCore && !sanctuaryDone;
	}

	//Nothing in the Sanctuary drops loot or gold: only essences may be farmed there.
	//The Sanctuary gives no experience: the character is raised by the sewers and the regions, not by the beasts.
	public static boolean grantsExp( int depth, int branch ) {
		return !isSanctuary( depth, branch );
	}

	public static boolean dropsLoot( int depth, int branch ) {
		return !isSanctuary( depth, branch );
	}

	//A death before the character has a core wipes the Sanctuary so any beast can be picked again.
	public static boolean resetsOnDeath( boolean hasCore ) {
		return !hasCore;
	}

	//The generatedLevels keys (depth 0 + 1000 * branch) of every Sanctuary level, hub and lairs.
	public static int[] sanctuaryKeys() {
		int[] keys = new int[FIRST_LAIR_BRANCH + LAIRS - HUB_BRANCH];
		for (int i = 0; i < keys.length; i++) keys[i] = 1000 * ( HUB_BRANCH + i );
		return keys;
	}

	//A hero who comes home by the lair portal stands on the hub's arrival cell, beside the shrine keeper.
	public static int portalArrival( boolean byPortal, int heroPos, int arrivalCell ) {
		return byPortal ? arrivalCell : heroPos;
	}

	//Coming back into the hub the hero stands on the first gate by default; put them at the gate of the lair they left.
	public static int hubArrival( int heroPos, int defaultGate, int lastLair, int lastLairGate ) {
		return lastLair >= 0 && heroPos == defaultGate ? lastLairGate : heroPos;
	}

	//A hub saved at another size was rebuilt: when the game is loaded inside it, the saved cell means nothing, so the
	//hero stands on the arrival cell. Returning from a lair or arriving from the town keeps its own spot.
	public static int rebuiltArrival( int heroPos, boolean rebuilt, boolean continuing, int arrivalCell ) {
		return rebuilt && continuing ? arrivalCell : heroPos;
	}

	//A hero who arrives on the way back to the town (coming in from it) steps off the stairs onto the arrival cell.
	public static int fromEntrance( int heroPos, int entranceCell, int arrivalCell ) {
		return heroPos == entranceCell ? arrivalCell : heroPos;
	}

	//Up to count free cells nearest the origin (a square ring grows outward, lowest cell first). Free cells are
	//the true entries of free; the origin counts when it is free.
	public static int[] dropCells( int origin, int width, boolean[] free, int count ) {
		int height = free.length / width;
		int[] found = new int[count];
		int n = 0;
		int ox = origin % width, oy = origin / width;
		for (int r = 0; r <= Math.max( width, height ) && n < count; r++) {
			for (int y = Math.max( 0, oy - r ); y <= Math.min( height - 1, oy + r ) && n < count; y++) {
				for (int x = Math.max( 0, ox - r ); x <= Math.min( width - 1, ox + r ) && n < count; x++) {
					if (Math.max( Math.abs( x - ox ), Math.abs( y - oy ) ) != r) continue;
					if (free[y * width + x]) found[n++] = y * width + x;
				}
			}
		}
		return java.util.Arrays.copyOf( found, n );
	}

	//Every lair is open until a beast dies; then only that beast's lair stays open.
	public static boolean lairOpen( int lair, int killedBeast ) {
		if (lair < 0 || lair >= LAIRS) return false;
		return killedBeast < 0 || killedBeast == lair;
	}

	//The quarry's locked door (lair 0) opens when the last ram beetle dies. otherLivingBeetles excludes the dying one.
	public static boolean opensQuarryDoor( int lair, boolean isRamBeetle, int otherLivingBeetles, boolean doorLocked ) {
		return lair == 0 && isRamBeetle && otherLivingBeetles == 0 && doorLocked;
	}

	//The Mother's locked door (lair 1) opens when the last brood Lamprey dies. otherLivingBrood excludes the dying one.
	public static boolean opensBroodDoor( int lair, boolean isBroodLamprey, int otherLivingBrood, boolean doorLocked ) {
		return lair == 1 && isBroodLamprey && otherLivingBrood == 0 && doorLocked;
	}

	//The Mother's locked door also opens when the hero reaches the far shore of the nave (the row just below it).
	public static boolean opensOnShore( int lair, int heroCell, boolean doorLocked ) {
		int row = SanctuaryLayout.farShoreRow( lair );
		return doorLocked && row >= 0 && heroCell >= 0 && heroCell / SanctuaryLayout.lairWidth( lair ) == row;
	}

	//Where a debug jump puts the hero in a lair: the cell above its way back, from the current layout.
	public static int lairJumpArrival( int lair ) {
		return SanctuaryLayout.lairEntranceCell( lair ) - SanctuaryLayout.lairWidth( lair );
	}

	//A saved lair 4 may still be the old 15x16 template, whose cells do not match the current map: a jump rebuilds it.
	public static boolean lairJumpRebuilds( int lair ) {
		return lair == DeerRules.LAIR;
	}

	//The Sacred Deer's locked door (lair 4) opens when the hero reaches the row just below it, so it opens as they walk up.
	public static boolean opensOnApproach( int lair, int heroCell, boolean doorLocked ) {
		int row = SanctuaryLayout.doorApproachRow( lair );
		return lair == DeerRules.LAIR && doorLocked && row >= 0 && heroCell >= 0 && heroCell / SanctuaryLayout.lairWidth( lair ) == row;
	}

	// ---- the nave's causeway: one stretch of it, rolled at random ----

	//A stretch is this many cells long, at the shortest and the longest.
	public static final int CAUSEWAY_MIN = 6;
	public static final int CAUSEWAY_MAX = 10;
	//Walks tried before the straight line is used; the chance in a hundred of a sideways step, and the longest sideways run.
	private static final int CAUSEWAY_TRIES = 400;
	private static final int CAUSEWAY_SIDE_PERCENT = 30;
	private static final int CAUSEWAY_RUN = 3;

	//One stretch of the causeway across water rows top..bottom (top is the northern row), a single cell wide, joined by
	//eight-way steps: it starts on the bottom row at a cell touching the start ground and ends on the top row at a cell
	//touching the end ground. Only its first cell touches the start ground, only its last the end ground, and no cell touches
	//a later one but the next, so every cell is needed. It mostly climbs a row a step, with short sideways runs, stays
	//between columns 1 and width - 2, and keeps off blocked cells. Cells are listed from the start; empty when no way fits.
	public static int[] causeway( int width, int top, int bottom, int[] startGround, int[] endGround, boolean[] blocked,
			java.util.Random random ) {
		boolean[] touchStart = touching( width, startGround, blocked.length );
		boolean[] touchEnd = touching( width, endGround, blocked.length );
		for (int attempt = 0; attempt < CAUSEWAY_TRIES; attempt++) {
			int[] path = walkCauseway( width, top, bottom, touchStart, touchEnd, blocked, random );
			if (path != null) return path;
		}
		return straightCauseway( width, top, bottom, touchStart, touchEnd, blocked );
	}

	//The cells within radius (Chebyshev, never round the edge of a row) of any cell of the path, but not the path itself:
	//where the brood lurk. length is the number of cells of the level.
	public static boolean[] lurkBand( int width, int length, int[] path, int radius ) {
		boolean[] band = new boolean[length];
		for (int p : path) {
			for (int dy = -radius; dy <= radius; dy++) {
				for (int dx = -radius; dx <= radius; dx++) {
					int x = p % width + dx, y = p / width + dy;
					int cell = y * width + x;
					if (x >= 0 && x < width && y >= 0 && cell >= 0 && cell < length) band[cell] = true;
				}
			}
		}
		for (int p : path) band[p] = false;
		return band;
	}

	//The cells that stand beside any of the ground cells (eight ways, never round the edge of a row).
	private static boolean[] touching( int width, int[] ground, int length ) {
		boolean[] touched = new boolean[length];
		for (int g : ground) {
			for (int dy = -1; dy <= 1; dy++) {
				for (int dx = -1; dx <= 1; dx++) {
					int x = g % width + dx, y = g / width + dy;
					int cell = y * width + x;
					if (( dx != 0 || dy != 0 ) && x >= 0 && x < width && y >= 0 && cell >= 0 && cell < length) touched[cell] = true;
				}
			}
		}
		return touched;
	}

	private static boolean near( int width, int a, int b ) {
		return a != b && Math.max( Math.abs( a % width - b % width ), Math.abs( a / width - b / width ) ) == 1;
	}

	private static int[] walkCauseway( int width, int top, int bottom, boolean[] touchStart, boolean[] touchEnd, boolean[] blocked,
			java.util.Random random ) {
		java.util.ArrayList<Integer> openings = new java.util.ArrayList<>();
		for (int x = 1; x < width - 1; x++) {
			int cell = bottom * width + x;
			if (touchStart[cell] && !blocked[cell]) openings.add( cell );
		}
		if (openings.isEmpty()) return null;
		java.util.ArrayList<Integer> path = new java.util.ArrayList<>();
		path.add( openings.get( random.nextInt( openings.size() ) ) );
		int run = 0;
		while (!touchEnd[path.get( path.size() - 1 )]) {
			if (path.size() >= CAUSEWAY_MAX) return null;
			int cur = path.get( path.size() - 1 );
			java.util.ArrayList<Integer> climbs = new java.util.ArrayList<>();
			java.util.ArrayList<Integer> sides = new java.util.ArrayList<>();
			for (int dx = -1; dx <= 1; dx++) {
				if (cur / width > top && causewayStep( width, top, bottom, cur, dx, -1, path, touchStart, blocked )) {
					climbs.add( cur + dx - width );
				}
				if (dx != 0 && run < CAUSEWAY_RUN && causewayStep( width, top, bottom, cur, dx, 0, path, touchStart, blocked )) {
					sides.add( cur + dx );
				}
			}
			boolean sideways = !sides.isEmpty() && ( climbs.isEmpty() || random.nextInt( 100 ) < CAUSEWAY_SIDE_PERCENT );
			if (sideways) {
				path.add( sides.get( random.nextInt( sides.size() ) ) );
				run++;
			} else if (!climbs.isEmpty()) {
				path.add( climbs.get( random.nextInt( climbs.size() ) ) );
				run = 0;
			} else {
				return null;
			}
		}
		if (path.size() < CAUSEWAY_MIN) return null;
		int[] cells = new int[path.size()];
		for (int i = 0; i < cells.length; i++) cells[i] = path.get( i );
		return cells;
	}

	//Whether the walk may step from cur by (dx, dy): inside the band and the walls, free, new, off the start ground, and
	//touching no earlier cell of the path but cur.
	private static boolean causewayStep( int width, int top, int bottom, int cur, int dx, int dy, java.util.List<Integer> path,
			boolean[] touchStart, boolean[] blocked ) {
		int x = cur % width + dx, y = cur / width + dy;
		int next = y * width + x;
		if (x < 1 || x > width - 2 || y < top || y > bottom || blocked[next] || touchStart[next] || path.contains( next )) return false;
		for (int i = 0; i < path.size() - 1; i++) {
			if (near( width, path.get( i ), next )) return false;
		}
		return true;
	}

	//The straight way up the column nearest the middle that fits the same rules, or none.
	private static int[] straightCauseway( int width, int top, int bottom, boolean[] touchStart, boolean[] touchEnd, boolean[] blocked ) {
		for (int offset = 0; offset < width; offset++) {
			for (int sign = -1; sign <= 1; sign += 2) {
				int x = width / 2 + sign * offset;
				if (x < 1 || x > width - 2 || ( offset == 0 && sign == 1 )) continue;
				int[] cells = new int[bottom - top + 1];
				boolean fits = true;
				for (int i = 0; i < cells.length && fits; i++) {
					int cell = ( bottom - i ) * width + x;
					cells[i] = cell;
					fits = !blocked[cell] && touchStart[cell] == ( i == 0 ) && touchEnd[cell] == ( i == cells.length - 1 );
				}
				if (fits) return cells;
			}
		}
		return new int[0];
	}

	//A sleeping beast behind the quarry's door ignores noise, sight and Rage's roar until the hero is inside its room.
	public static boolean beastStaysDormant( int lair, int heroCell, boolean asleep ) {
		return asleep && heroCell >= 0 && SanctuaryLayout.lockedDoorCell( lair ) >= 0
				&& !SanctuaryLayout.inBeastRoom( lair, heroCell );
	}
}
