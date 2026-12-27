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

import com.watabou.noosa.BitmapText;
import com.watabou.noosa.Camera;
import com.watabou.noosa.Gizmo;
import com.watabou.noosa.Group;
import com.watabou.noosa.GroupMembers;
import com.watabou.noosa.PointerArea;
import com.watabou.noosa.Visual;
import com.watabou.noosa.particles.Emitter;
import com.watabou.noosa.ui.Component;

import java.util.ArrayList;
import java.util.IdentityHashMap;
import java.util.List;

//UI inspector: reads the live scene tree into UiRecords. It never calls Gizmo.camera() (that caches a camera into the
//gizmo) and never changes the scene: it reads the public `camera` fields up the parent chain instead. Group members are
//copied under the group's lock, because the actor thread can change them.
final class UiTreeWalker {

	static final int DEFAULT_CAP = 3000;
	private static final int MAX_DEPTH = 64;

	interface CameraNamer {
		String name( Camera camera );
	}

	//What a lookup knows about an element: its display name, dictionary key, field path, whether it is a concept, and
	//whether the name was made up from the field name.
	static final class Naming {
		final String name, key, path;
		final boolean concept, auto;

		Naming( String name, String key, String path, boolean concept, boolean auto ) {
			this.name = name;
			this.key = key;
			this.path = path;
			this.concept = concept;
			this.auto = auto;
		}
	}

	//Optional: names an element (null = unnamed). `topLevel` is true for the scene's own members (the layer roots).
	//Without a lookup every element is called by its class name; with one, an unnamed element is "part of <ancestor>".
	interface NameLookup {
		Naming nameOf( Gizmo parent, Gizmo child, boolean topLevel );
	}

	static final class Options {
		//what a gizmo with no camera anywhere above it draws on: Scene.camera() = Camera.main
		Camera defaultCamera;
		boolean particles;
		int maxRecords = DEFAULT_CAP;
	}

	static final class Layer {
		final int n, slot;
		final String name, cls, cameraName;
		int count;

		Layer( int n, int slot, String name, String cls, String cameraName ) {
			this.n = n;
			this.slot = slot;
			this.name = name;
			this.cls = cls;
			this.cameraName = cameraName;
		}
	}

	static final class Result {
		final List<UiRecord> records = new ArrayList<>();
		final List<Layer> layers = new ArrayList<>();
		//every PointerArea found in the tree, even those with no rect to outline
		final java.util.Set<Object> areas = java.util.Collections.newSetFromMap( new IdentityHashMap<Object, Boolean>() );
		boolean truncated;
	}

	//A record being built; becomes a UiRecord once group rects and screen mapping are known.
	private static final class Node {
		int layer, slot, depth, parent;
		String chain, cls, name, key = "", path = "";
		boolean concept, auto;
		UiRecord.Kind kind;
		Camera camera;
		float[] own;
		boolean exists, alive, active, visible, effVisible, effActive;
		int blockLevel = -1;
		String text = "";
		Object area;
		float alpha = 1f;
	}

	private final Options options;
	private final CameraNamer namer;
	private final NameLookup lookup;
	private final Gizmo skip;
	private final List<Node> nodes = new ArrayList<>();
	private final Result result = new Result();

	private UiTreeWalker( Gizmo skip, CameraNamer namer, NameLookup lookup, Options options ) {
		this.skip = skip;
		this.namer = namer;
		this.lookup = lookup;
		this.options = options;
	}

	//Walks the scene's top-level members (the layers, in draw order) and everything under them. `skip` (the inspector's
	//own overlay) is left out by identity.
	static Result walk( Group scene, Gizmo skip, CameraNamer namer, NameLookup lookup, UiCam ui, Options options ) {
		UiTreeWalker w = new UiTreeWalker( skip, namer, lookup, options );
		w.run( scene );
		w.finish( ui );
		return w.result;
	}

	private void run( Group scene ) {
		List<Gizmo> top = GroupMembers.snapshot( scene );
		int layer = 0;
		for (int slot = 0; slot < top.size(); slot++) {
			Gizmo g = top.get( slot );
			if (g == null || g == skip) continue;
			Camera cam = g.camera != null ? g.camera : options.defaultCamera;
			String cls = UiInspectRules.className( g.getClass() );
			Naming naming = lookup == null ? null : lookup.nameOf( scene, g, true );
			result.layers.add( new Layer( layer, slot, naming == null ? cls : naming.name, cls, cameraName( cam ) ) );
			visit( g, scene, -1, layer, slot, 0, "", true, true, options.defaultCamera, "" );
			layer++;
		}
	}

	private String cameraName( Camera c ) {
		return c == null ? "none" : namer.name( c );
	}

	private void visit( Gizmo g, Group parent, int parentNode, int layer, int slot, int depth, String chain,
			boolean parentEffVisible, boolean parentEffActive, Camera inherited, String ancestorName ) {
		if (nodes.size() >= options.maxRecords) {
			result.truncated = true;
			return;
		}
		Camera cam = g.camera != null ? g.camera : inherited;
		UiRecord.Kind kind = kindOf( g );
		if (kind == null) return;

		Node n = new Node();
		n.layer = layer;
		n.slot = slot;
		n.depth = depth;
		n.parent = parentNode;
		n.chain = chain;
		n.cls = UiInspectRules.className( g.getClass() );
		Naming naming = lookup == null ? null : lookup.nameOf( parent, g, depth == 0 );
		if (naming != null) {
			n.name = naming.name;
			n.key = naming.key;
			n.path = naming.path;
			n.concept = naming.concept;
			n.auto = naming.auto;
		} else if (lookup != null && depth > 0 && !ancestorName.isEmpty()) {
			n.name = "part of " + ancestorName + " (" + n.cls + ")";
		} else {
			n.name = n.cls;
		}
		n.kind = kind;
		n.camera = cam;
		n.exists = g.exists;
		n.alive = g.alive;
		n.active = g.active;
		n.visible = g.visible;
		n.effVisible = parentEffVisible && g.exists && g.visible;
		n.effActive = parentEffActive && g.active;
		if (g instanceof PointerArea) {
			n.blockLevel = ( (PointerArea)g ).blockLevel;
			n.area = g;
			result.areas.add( g );
		}
		if (g instanceof Visual) n.alpha = ( (Visual)g ).alpha();
		if (g instanceof BitmapText) n.text = textOf( (BitmapText)g );
		if (kind == UiRecord.Kind.HIT) {
			Visual target = ( (PointerArea)g ).target;
			if (target != null && target != g) {
				n.own = visualRect( target );
				if (target.camera != null) n.camera = target.camera;
			} else {
				n.own = visualRect( (Visual)g );
			}
		} else if (kind == UiRecord.Kind.COMPONENT) {
			Component c = (Component)g;
			n.own = rect( c.left(), c.top(), c.width(), c.height() );
		} else if (kind == UiRecord.Kind.EMITTER) {
			Emitter e = (Emitter)g;
			n.own = rect( e.x, e.y, e.width, e.height );
		} else if (kind == UiRecord.Kind.VISUAL) {
			n.own = visualRect( (Visual)g );
		}
		int index = nodes.size();
		nodes.add( n );

		if (!( g instanceof Group ) || depth >= MAX_DEPTH) return;
		if (g instanceof Emitter && !options.particles) return;
		String childChain = chain.isEmpty() ? n.name : chain + " > " + n.name;
		List<Gizmo> kids = GroupMembers.snapshot( (Group)g );
		for (Gizmo kid : kids) {
			if (kid == null || kid == skip) continue;
			visit( kid, (Group)g, index, layer, slot, depth + 1, childChain, n.effVisible, n.effActive, cam, naming != null ? naming.name : ancestorName );
		}
	}

	private static String textOf( BitmapText t ) {
		String s = t.text();
		return s == null ? "" : s;
	}

	private static UiRecord.Kind kindOf( Gizmo g ) {
		if (g instanceof PointerArea) return UiRecord.Kind.HIT;
		if (g instanceof Emitter) return UiRecord.Kind.EMITTER;
		if (g instanceof Component) return UiRecord.Kind.COMPONENT;
		if (g instanceof Group) return UiRecord.Kind.GROUP;
		if (g instanceof Visual) return UiRecord.Kind.VISUAL;
		return null;
	}

	//null when there is nothing to outline (zero size or a broken number)
	private static float[] rect( float x, float y, float w, float h ) {
		if (Float.isNaN( x + y + w + h ) || Float.isInfinite( x + y + w + h )) return null;
		if (w == 0 && h == 0) return null;
		return new float[]{ x, y, w, h };
	}

	private static float[] visualRect( Visual v ) {
		float[] b = UiInspectRules.bounds( v.x, v.y, v.width, v.height, v.origin.x, v.origin.y, v.scale.x, v.scale.y, v.angle );
		return rect( b[0], b[1], b[2], b[3] );
	}

	// ---- second pass ----

	private void finish( UiCam ui ) {
		//plain groups take the union of their children that share their camera; children come after parents, so going
		//backwards finishes each group's children before the group itself
		float[][] union = new float[nodes.size()][];
		for (int i = nodes.size() - 1; i >= 0; i--) {
			Node n = nodes.get( i );
			if (n.kind == UiRecord.Kind.GROUP) n.own = union[i];
			if (n.own == null || n.parent < 0) continue;
			Node p = nodes.get( n.parent );
			if (p.kind == UiRecord.Kind.GROUP && p.camera == n.camera) union[n.parent] = merge( union[n.parent], n.own );
		}

		int[] emittedAs = new int[nodes.size()];
		java.util.Arrays.fill( emittedAs, -1 );
		IdentityHashMap<Camera, UiCam> cams = new IdentityHashMap<>();
		for (int i = 0; i < nodes.size(); i++) {
			Node n = nodes.get( i );
			if (n.own == null || n.camera == null) continue;
			UiCam cam = cams.get( n.camera );
			if (cam == null) {
				cam = UiCam.of( n.camera );
				cams.put( n.camera, cam );
			}
			int parentIndex = n.parent;
			while (parentIndex >= 0 && emittedAs[parentIndex] < 0) parentIndex = nodes.get( parentIndex ).parent;
			int parentRecord = parentIndex < 0 ? -1 : emittedAs[parentIndex];
			emittedAs[i] = result.records.size();
			result.records.add( toRecord( n, emittedAs[i], parentRecord, cam, ui ) );
			result.layers.get( n.layer ).count++;
		}
	}

	private static float[] merge( float[] a, float[] b ) {
		if (a == null) return b.clone();
		float x0 = Math.min( a[0], b[0] );
		float y0 = Math.min( a[1], b[1] );
		float x1 = Math.max( a[0] + a[2], b[0] + b[2] );
		float y1 = Math.max( a[1] + a[3], b[1] + b[3] );
		return new float[]{ x0, y0, x1 - x0, y1 - y0 };
	}

	private UiRecord toRecord( Node n, int index, int parentRecord, UiCam cam, UiCam ui ) {
		float sx0 = cam.toScreenX( n.own[0] );
		float sy0 = cam.toScreenY( n.own[1] );
		float sx1 = cam.toScreenX( n.own[0] + n.own[2] );
		float sy1 = cam.toScreenY( n.own[1] + n.own[3] );
		float[] view = cam.screenRect();
		float cx0 = Math.max( sx0, view[0] );
		float cy0 = Math.max( sy0, view[1] );
		float cx1 = Math.min( sx1, view[0] + view[2] );
		float cy1 = Math.min( sy1, view[1] + view[3] );
		boolean visible = cx1 > cx0 && cy1 > cy0;
		boolean clipped = !visible || cx0 != sx0 || cy0 != sy0 || cx1 != sx1 || cy1 != sy1;
		float[] screen = visible ? new float[]{ cx0, cy0, cx1 - cx0, cy1 - cy0 } : new float[4];
		float[] uiRect = visible
				? new float[]{ ui.toCamX( cx0 ), ui.toCamY( cy0 ), ( cx1 - cx0 ) / ui.zoom, ( cy1 - cy0 ) / ui.zoom }
				: new float[4];
		boolean world = n.camera == options.defaultCamera;
		return new UiRecord( index, n.layer, n.slot, n.depth, parentRecord, n.chain, n.cls, n.name, n.kind,
				cameraName( n.camera ), world, n.own, uiRect, screen,
				n.exists, n.alive, n.active, n.visible, n.effVisible, clipped, n.key, n.path, n.concept, n.auto,
				n.blockLevel, n.effActive, n.text, n.area, n.alpha );
	}
}
