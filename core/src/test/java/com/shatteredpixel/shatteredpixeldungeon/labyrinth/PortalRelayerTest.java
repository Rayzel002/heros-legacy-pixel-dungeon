package com.shatteredpixel.shatteredpixeldungeon.labyrinth;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.shatteredpixel.shatteredpixeldungeon.tiles.CustomTilemap;
import java.util.ArrayList;
import org.junit.jupiter.api.Test;

class PortalRelayerTest {

	@Test
	void portalMovesFromWallsToTerrain() {
		ArrayList<CustomTilemap> walls = new ArrayList<>();
		ArrayList<CustomTilemap> terrain = new ArrayList<>();
		PortalTilemap portal = new PortalTilemap();
		walls.add( portal );
		assertEquals( 1, Portal.relayer( walls, terrain ) );
		assertTrue( walls.isEmpty() );
		assertEquals( 1, terrain.size() );
	}

	@Test
	void otherWallPicturesStay() {
		ArrayList<CustomTilemap> walls = new ArrayList<>();
		walls.add( new HallUpperTilemap() );
		ArrayList<CustomTilemap> terrain = new ArrayList<>();
		assertEquals( 0, Portal.relayer( walls, terrain ) );
		assertEquals( 1, walls.size() );
		assertTrue( terrain.isEmpty() );
	}
}
