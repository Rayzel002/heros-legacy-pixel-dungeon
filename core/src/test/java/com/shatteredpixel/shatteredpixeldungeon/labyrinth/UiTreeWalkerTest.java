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
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.watabou.noosa.Camera;
import com.watabou.noosa.Group;
import com.watabou.noosa.Visual;
import com.watabou.noosa.particles.Emitter;
import com.watabou.noosa.ui.Component;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class UiTreeWalkerTest {

	private Camera main;
	private Camera ui;
	private UiTreeWalker.Options options;

	@BeforeEach
	void setUp() {
		main = new Camera( 0, 0, 120, 240, 3f );
		ui = new Camera( 0, 0, 60, 120, 6f );
		options = new UiTreeWalker.Options();
		options.defaultCamera = main;
	}

	private UiTreeWalker.Result walk( Group scene, com.watabou.noosa.Gizmo skip ) {
		return UiTreeWalker.walk( scene, skip, c -> c == main ? "main" : c == ui ? "ui" : "cam#x", null, UiCam.of( ui ), options );
	}

	private Visual box( float x, float y, float w, float h ) {
		return new Visual( x, y, w, h );
	}

	@Test
	void recordsFollowDrawOrderWithDepthChainAndParent() {
		Group scene = new Group();
		Group layer = new Group();
		layer.camera = ui;
		layer.add( box( 1, 2, 3, 4 ) );
		layer.add( box( 5, 6, 7, 8 ) );
		scene.add( layer );

		UiTreeWalker.Result r = walk( scene, null );

		//the Group has a rect (union of its children), then its two visuals
		assertEquals( 3, r.records.size() );
		UiRecord group = r.records.get( 0 );
		assertEquals( UiRecord.Kind.GROUP, group.kind );
		assertEquals( 0, group.layer );
		assertEquals( 0, group.depth );
		assertEquals( -1, group.parentIndex );
		UiRecord first = r.records.get( 1 );
		assertEquals( UiRecord.Kind.VISUAL, first.kind );
		assertEquals( 1, first.depth );
		assertEquals( 0, first.parentIndex );
		assertEquals( "Group", first.chain );
		assertEquals( 1f, first.own[0], 0.001f );
		assertEquals( 7f, r.records.get( 2 ).own[2], 0.001f );
	}

	@Test
	void layersAreNumberedCompactlyWhileSlotsKeepTheHoles() {
		Group scene = new Group();
		Group a = new Group();
		Group b = new Group();
		Group c = new Group();
		a.add( box( 0, 0, 1, 1 ) );
		b.add( box( 0, 0, 1, 1 ) );
		c.add( box( 0, 0, 1, 1 ) );
		scene.add( a );
		scene.add( b );
		scene.add( c );
		scene.erase( b );

		UiTreeWalker.Result r = walk( scene, null );

		assertEquals( 2, r.layers.size() );
		assertEquals( 0, r.layers.get( 0 ).n );
		assertEquals( 0, r.layers.get( 0 ).slot );
		assertEquals( 1, r.layers.get( 1 ).n );
		assertEquals( 2, r.layers.get( 1 ).slot );
		assertEquals( 2, r.layers.get( 1 ).count );
	}

	@Test
	void theOverlayItselfIsSkippedByIdentity() {
		Group scene = new Group();
		Group real = new Group();
		real.add( box( 0, 0, 1, 1 ) );
		Group overlay = new Group();
		overlay.add( box( 0, 0, 9, 9 ) );
		scene.add( real );
		scene.add( overlay );

		UiTreeWalker.Result r = walk( scene, overlay );

		assertEquals( 1, r.layers.size() );
		for (UiRecord rec : r.records) assertEquals( 0, rec.layer );
	}

	@Test
	void aHiddenParentMakesTheChildEffectivelyInvisible() {
		Group scene = new Group();
		Group parent = new Group();
		Visual child = box( 0, 0, 5, 5 );
		parent.add( child );
		scene.add( parent );
		parent.visible = false;

		UiTreeWalker.Result r = walk( scene, null );

		UiRecord rec = r.records.get( r.records.size() - 1 );
		assertTrue( rec.visible, "its own flag is still true" );
		assertFalse( rec.effVisible );
	}

	@Test
	void anExistingVisibleChainIsEffectivelyVisible() {
		Group scene = new Group();
		scene.add( box( 0, 0, 5, 5 ) );
		assertTrue( walk( scene, null ).records.get( 0 ).effVisible );
	}

	@Test
	void emitterChildrenAreSkippedUnlessParticlesAreOn() {
		Group scene = new Group();
		Emitter emitter = new Emitter();
		emitter.width = 8;
		emitter.height = 8;
		emitter.add( box( 0, 0, 1, 1 ) );
		emitter.add( box( 2, 2, 1, 1 ) );
		scene.add( emitter );

		assertEquals( 1, walk( scene, null ).records.size() );
		assertEquals( UiRecord.Kind.EMITTER, walk( scene, null ).records.get( 0 ).kind );

		options.particles = true;
		assertEquals( 3, walk( scene, null ).records.size() );
	}

	@Test
	void componentUsesItsOwnRect() {
		Group scene = new Group();
		Component c = new Component();
		c.setRect( 10, 20, 30, 40 );
		scene.add( c );

		UiRecord rec = walk( scene, null ).records.get( 0 );

		assertEquals( UiRecord.Kind.COMPONENT, rec.kind );
		assertEquals( 10f, rec.own[0], 0.001f );
		assertEquals( 40f, rec.own[3], 0.001f );
	}

	@Test
	void emptyGroupsGetNoRecordButTheirLayerStillExists() {
		Group scene = new Group();
		scene.add( new Group() );

		UiTreeWalker.Result r = walk( scene, null );

		assertTrue( r.records.isEmpty() );
		assertEquals( 1, r.layers.size() );
		assertEquals( 0, r.layers.get( 0 ).count );
	}

	@Test
	void cameraDecidesWorldOrUiAndInheritsDownTheChain() {
		Group scene = new Group();
		Group uiLayer = new Group();
		uiLayer.camera = ui;
		Visual inUi = box( 0, 0, 5, 5 );
		uiLayer.add( inUi );
		Visual inWorld = box( 0, 0, 5, 5 );
		scene.add( uiLayer );
		scene.add( inWorld );

		UiTreeWalker.Result r = walk( scene, null );

		UiRecord uiRec = r.records.get( 1 );
		UiRecord worldRec = r.records.get( 2 );
		assertFalse( uiRec.world );
		assertEquals( "ui", uiRec.cameraName );
		assertTrue( worldRec.world );
		assertEquals( "main", worldRec.cameraName );
	}

	@Test
	void walkingNeverCachesCamerasIntoGizmos() {
		Group scene = new Group();
		Visual v = box( 0, 0, 5, 5 );
		scene.add( v );
		walk( scene, null );
		assertNull( v.camera );
	}

	@Test
	void rectsMapThroughTheirCameraToScreenAndUi() {
		main.scroll.set( 5f, 0f );
		Group scene = new Group();
		scene.add( box( 15, 20, 10, 4 ) );

		UiRecord rec = walk( scene, null ).records.get( 0 );

		//main zoom 3: x (15-5)*3 = 30 screen px; ui zoom 6 => 5 ui px
		assertEquals( 30f, rec.screen[0], 0.001f );
		assertEquals( 60f, rec.screen[1], 0.001f );
		assertEquals( 30f, rec.screen[2], 0.001f );
		assertEquals( 5f, rec.ui[0], 0.001f );
		assertEquals( 10f, rec.ui[1], 0.001f );
		assertEquals( 5f, rec.ui[2], 0.001f );
	}

	@Test
	void recordsPartlyOutsideTheirCameraAreClipped() {
		Group scene = new Group();
		scene.add( box( 100, 0, 40, 10 ) ); //main camera is 120 wide
		UiRecord rec = walk( scene, null ).records.get( 0 );
		assertTrue( rec.clipped );
		assertEquals( 60f, rec.screen[2], 0.001f ); // (120-100)*3
	}

	@Test
	void recordsCompletelyOutsideTheirCameraHaveNoScreenArea() {
		Group scene = new Group();
		scene.add( box( 500, 0, 40, 10 ) );
		UiRecord rec = walk( scene, null ).records.get( 0 );
		assertFalse( rec.onScreen() );
	}

	@Test
	void groupRectIsTheUnionOfItsChildrenOnTheSameCamera() {
		Group scene = new Group();
		Group g = new Group();
		g.add( box( 10, 10, 5, 5 ) );
		g.add( box( 30, 40, 5, 5 ) );
		scene.add( g );

		UiRecord rec = walk( scene, null ).records.get( 0 );

		assertEquals( UiRecord.Kind.GROUP, rec.kind );
		assertEquals( 10f, rec.own[0], 0.001f );
		assertEquals( 25f, rec.own[2], 0.001f );
		assertEquals( 35f, rec.own[3], 0.001f );
	}

	@Test
	void recordCapStopsTheWalkAndSaysSo() {
		Group scene = new Group();
		Group g = new Group();
		for (int i = 0; i < 50; i++) g.add( box( i, 0, 1, 1 ) );
		scene.add( g );
		options.maxRecords = 10;

		UiTreeWalker.Result r = walk( scene, null );

		assertEquals( 10, r.records.size() );
		assertTrue( r.truncated );
		assertNotNull( r.layers.get( 0 ) );
	}

	@Test
	void anUnderCapWalkIsNotTruncated() {
		Group scene = new Group();
		scene.add( box( 0, 0, 1, 1 ) );
		assertFalse( walk( scene, null ).truncated );
	}

	@Test
	void aNamingFromTheLookupWinsOverTheClassName() {
		Group scene = new Group();
		Group layer = new Group();
		Visual v = box( 0, 0, 1, 1 );
		layer.add( v );
		scene.add( layer );

		UiTreeWalker.Result r = UiTreeWalker.walk( scene, null, c -> "main",
				( p, child, top ) -> child == v ? new UiTreeWalker.Naming( "Status pane", "GameScene.status", "GameScene.status", true, false ) : null,
				UiCam.of( ui ), options );

		UiRecord rec = r.records.get( 1 );
		assertEquals( "Status pane", rec.name );
		assertEquals( "GameScene.status", rec.key );
		assertEquals( "GameScene.status", rec.path );
		assertTrue( rec.concept );
		assertFalse( rec.auto );
		assertEquals( "Visual", rec.cls );
	}

	@Test
	void anUnnamedPartIsCalledPartOfItsNearestNamedAncestor() {
		Group scene = new Group();
		Group layer = new Group();
		Group inner = new Group();
		Visual v = box( 0, 0, 1, 1 );
		inner.add( v );
		layer.add( inner );
		scene.add( layer );

		UiTreeWalker.Result r = UiTreeWalker.walk( scene, null, c -> "main",
				( p, child, top ) -> child == layer ? new UiTreeWalker.Naming( "Toolbar", "GameScene.toolbar", "GameScene.toolbar", true, false ) : null,
				UiCam.of( ui ), options );

		UiRecord leaf = r.records.get( r.records.size() - 1 );
		assertEquals( "part of Toolbar (Visual)", leaf.name );
		assertFalse( leaf.concept );
		assertEquals( "", leaf.key );
	}

	@Test
	void topLevelLookupFlagIsTrueOnlyForLayerRoots() {
		Group scene = new Group();
		Group layer = new Group();
		Visual v = box( 0, 0, 1, 1 );
		layer.add( v );
		scene.add( layer );
		final boolean[] flags = new boolean[2];
		UiTreeWalker.walk( scene, null, c -> "main", ( p, child, top ) -> {
			flags[child == layer ? 0 : 1] = top;
			return null;
		}, UiCam.of( ui ), options );
		assertTrue( flags[0] );
		assertFalse( flags[1] );
	}
}
