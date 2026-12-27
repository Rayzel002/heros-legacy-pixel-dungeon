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
import static org.junit.jupiter.api.Assertions.assertNull;

import com.watabou.noosa.Group;
import com.watabou.noosa.Visual;

import java.util.ArrayList;
import java.util.IdentityHashMap;
import java.util.List;

import org.junit.jupiter.api.Test;

class UiFieldNamesTest {

	static class Holder extends Group {
		private final Visual single = new Visual( 0, 0, 1, 1 );
		private static Visual shared = new Visual( 0, 0, 1, 1 );
		private final Visual[] row = { new Visual( 0, 0, 1, 1 ), new Visual( 0, 0, 1, 1 ) };
		private final List<Visual> list = new ArrayList<>();
		private final Group box = new Group();
		private final Visual deep = new Visual( 0, 0, 1, 1 );
		private static Holder self;
		final Visual stranger = new Visual( 0, 0, 1, 1 );

		Holder() {
			self = this;
			Visual listed = new Visual( 0, 0, 1, 1 );
			list.add( listed );
			add( single );
			add( shared );
			add( row[0] );
			add( row[1] );
			add( listed );
			add( box );
			box.add( deep );
		}

		Visual rowItem( int i ) { return row[i]; }
		Visual listItem( int i ) { return list.get( i ); }
		Visual deepOne() { return deep; }
		Visual singleOne() { return single; }
		static Visual sharedOne() { return shared; }
		Group boxGroup() { return box; }
	}

	static class Inner extends Group {
		private final Visual leaf = new Visual( 0, 0, 1, 1 );

		Inner() { add( leaf ); }

		Visual leafOne() { return leaf; }
	}

	static class Outer extends Group {
		private final Inner inner = new Inner();

		Outer() { add( inner ); }

		Inner innerOne() { return inner; }
	}

	static class Both extends Group {
		static Visual zebra;
		static Visual alpha;
		private final Visual own = new Visual( 0, 0, 1, 1 );

		Both() {
			zebra = own;
			alpha = own;
			add( own );
		}

		Visual ownOne() { return own; }
	}

	static class Single extends Group {
		static Single instance;
		Single() { instance = this; }
	}

	@Test
	void anInstanceFieldBeatsAStaticOneHoldingTheSameObject() {
		Both b = new Both();
		assertEquals( "Both.own", UiFieldNames.scan( b ).get( b.ownOne() ).key() );
	}

	@Test
	void aSingletonPointerToItsOwnClassNamesNothing() {
		Group root = new Group();
		Single one = new Single();
		root.add( one );
		assertNull( UiFieldNames.scan( root ).get( one ) );
	}

	@Test
	void aPrivateInstanceFieldIsFound() {
		Holder h = new Holder();
		IdentityHashMap<com.watabou.noosa.Gizmo, UiFieldNames.Ref> refs = UiFieldNames.scan( h );
		assertEquals( "Holder.single", refs.get( h.singleOne() ).key() );
		assertEquals( "Holder.single", refs.get( h.singleOne() ).path() );
	}

	@Test
	void aStaticFieldIsFound() {
		Holder h = new Holder();
		assertEquals( "Holder.shared", UiFieldNames.scan( h ).get( Holder.sharedOne() ).key() );
	}

	@Test
	void arrayAndListElementsKeepTheirIndex() {
		Holder h = new Holder();
		IdentityHashMap<com.watabou.noosa.Gizmo, UiFieldNames.Ref> refs = UiFieldNames.scan( h );
		assertEquals( "Holder.row[]", refs.get( h.rowItem( 1 ) ).key() );
		assertEquals( "Holder.row[1]", refs.get( h.rowItem( 1 ) ).path() );
		assertEquals( 0, refs.get( h.rowItem( 0 ) ).index );
		assertEquals( "Holder.list[]", refs.get( h.listItem( 0 ) ).key() );
		assertEquals( "Holder.list[0]", refs.get( h.listItem( 0 ) ).path() );
	}

	@Test
	void theOwnerCanBeAnAncestorOtherThanTheDirectParent() {
		Holder h = new Holder();
		assertEquals( "Holder.deep", UiFieldNames.scan( h ).get( h.deepOne() ).key() );
	}

	@Test
	void theHolderItselfAndItsOwnStaticSelfReferenceAreNotNamed() {
		Holder h = new Holder();
		assertNull( UiFieldNames.scan( h ).get( h ) );
	}

	@Test
	void packageVisibleFieldsAreFoundToo() {
		Holder h = new Holder();
		assertEquals( "Holder.stranger", UiFieldNames.scan( h ).get( h.stranger ).key() );
	}

	@Test
	void aPathFollowsTheHoldersDownTheTree() {
		Outer o = new Outer();
		IdentityHashMap<com.watabou.noosa.Gizmo, UiFieldNames.Ref> refs = UiFieldNames.scan( o );
		assertEquals( "Inner.leaf", refs.get( o.innerOne().leafOne() ).key() );
		assertEquals( "Outer.inner.leaf", UiFieldNames.pathOf( o.innerOne().leafOne(), refs ) );
		assertEquals( "Outer.inner", UiFieldNames.pathOf( o.innerOne(), refs ) );
	}

	@Test
	void anObjectWithNoFieldHasNoPath() {
		Holder h = new Holder();
		assertEquals( "", UiFieldNames.pathOf( new Visual( 0, 0, 1, 1 ), UiFieldNames.scan( h ) ) );
	}
}
