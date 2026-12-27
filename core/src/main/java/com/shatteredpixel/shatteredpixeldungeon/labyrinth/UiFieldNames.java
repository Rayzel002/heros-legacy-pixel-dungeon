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

import com.watabou.noosa.Gizmo;
import com.watabou.noosa.Group;
import com.watabou.noosa.GroupMembers;

import java.lang.reflect.Field;
import java.lang.reflect.Modifier;
import java.lang.reflect.ParameterizedType;
import java.lang.reflect.Type;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;

//UI inspector (debug only): finds which Java field holds each Gizmo of the scene ("GameScene.toolbar"), by reflection.
//Private and static fields count, and so do Gizmo arrays and lists (kept with their index). The holder is any object in
//the tree, not only the direct parent: GameScene.tiles sits inside the group GameScene.terrain, and is still found.
//Everything is guarded: a field that can not be read is skipped, never an error.
final class UiFieldNames {

	private UiFieldNames() {}

	static final class Ref {
		final String owner, field;
		final int index;
		final Gizmo holder;

		Ref( String owner, String field, int index, Gizmo holder ) {
			this.owner = owner;
			this.field = field;
			this.index = index;
			this.holder = holder;
		}

		//dictionary key: "Owner.field", with "[]" for an array or list element
		String key() {
			return owner + "." + field + ( index >= 0 ? "[]" : "" );
		}

		//"Owner.field" or "Owner.field[2]"
		String path() {
			return owner + "." + field + ( index >= 0 ? "[" + index + "]" : "" );
		}

		String local() {
			return field + ( index >= 0 ? "[" + index + "]" : "" );
		}
	}

	//the Gizmo-holding fields of a class and its superclasses, up to the engine (com.watabou.*) classes
	private static final Map<Class<?>, Field[]> CACHE = new HashMap<>();

	private static synchronized Field[] fieldsOf( Class<?> c ) {
		Field[] cached = CACHE.get( c );
		if (cached != null) return cached;
		List<Field> found = new ArrayList<>();
		for (Class<?> k = c; k != null && k != Object.class && !k.getName().startsWith( "com.watabou." ); k = k.getSuperclass()) {
			for (Field f : k.getDeclaredFields()) {
				if (f.isSynthetic() || !holdsGizmos( f )) continue;
				//a static pointer to the class's own live instance (Toolbar.instance) names nothing
				if (Modifier.isStatic( f.getModifiers() ) && f.getType().isAssignableFrom( f.getDeclaringClass() )) continue;
				try {
					f.setAccessible( true );
					found.add( f );
				} catch (RuntimeException e) {
					//not readable here: skipped
				}
			}
		}
		//instance fields before static ones, then by name, so a name never depends on the VM's field order
		Collections.sort( found, new Comparator<Field>() {
			@Override
			public int compare( Field a, Field b ) {
				boolean sa = Modifier.isStatic( a.getModifiers() ), sb = Modifier.isStatic( b.getModifiers() );
				if (sa != sb) return sa ? 1 : -1;
				return a.getName().compareTo( b.getName() );
			}
		} );
		Field[] out = found.toArray( new Field[0] );
		CACHE.put( c, out );
		return out;
	}

	private static boolean holdsGizmos( Field f ) {
		Class<?> t = f.getType();
		if (Gizmo.class.isAssignableFrom( t )) return true;
		if (t.isArray()) return Gizmo.class.isAssignableFrom( t.getComponentType() );
		if (Collection.class.isAssignableFrom( t )) {
			Type g = f.getGenericType();
			if (g instanceof ParameterizedType) {
				Type[] args = ( (ParameterizedType)g ).getActualTypeArguments();
				return args.length == 1 && args[0] instanceof Class && Gizmo.class.isAssignableFrom( (Class<?>)args[0] );
			}
		}
		return false;
	}

	//Walks the tree under root; the first field found for a Gizmo names it. The holder itself and the root are never named
	//(a static `scene` field pointing at itself says nothing).
	static IdentityHashMap<Gizmo, Ref> scan( Group root ) {
		return scan( root, null );
	}

	//skip: a member left out whole (the inspector's own overlay)
	static IdentityHashMap<Gizmo, Ref> scan( Group root, Gizmo skip ) {
		IdentityHashMap<Gizmo, Ref> refs = new IdentityHashMap<>();
		IdentityHashMap<Gizmo, Boolean> visited = new IdentityHashMap<>();
		if (skip != null) visited.put( skip, Boolean.TRUE );
		visit( root, root, refs, visited, 0 );
		return refs;
	}

	private static void visit( Gizmo g, Group root, IdentityHashMap<Gizmo, Ref> refs,
			IdentityHashMap<Gizmo, Boolean> visited, int depth ) {
		if (g == null || depth > 64 || visited.put( g, Boolean.TRUE ) != null) return;
		for (Field f : fieldsOf( g.getClass() )) readField( f, g, root, refs );
		if (g instanceof Group) {
			for (Gizmo kid : GroupMembers.snapshot( (Group)g )) visit( kid, root, refs, visited, depth + 1 );
		}
	}

	private static void readField( Field f, Gizmo holder, Group root, IdentityHashMap<Gizmo, Ref> refs ) {
		Object value;
		try {
			value = f.get( Modifier.isStatic( f.getModifiers() ) ? null : holder );
		} catch (Exception e) {
			return;
		}
		String owner = f.getDeclaringClass().getSimpleName();
		if (value instanceof Gizmo) {
			note( refs, (Gizmo)value, new Ref( owner, f.getName(), -1, holder ), holder, root );
		} else if (value instanceof Object[]) {
			Object[] array = (Object[])value;
			for (int i = 0; i < array.length; i++) {
				if (array[i] instanceof Gizmo) note( refs, (Gizmo)array[i], new Ref( owner, f.getName(), i, holder ), holder, root );
			}
		} else if (value instanceof Collection) {
			int i = 0;
			try {
				for (Object o : new ArrayList<Object>( (Collection<?>)value )) {
					if (o instanceof Gizmo) note( refs, (Gizmo)o, new Ref( owner, f.getName(), i, holder ), holder, root );
					i++;
				}
			} catch (RuntimeException e) {
				//changed under us by another thread: this refresh simply misses it
			}
		}
	}

	private static void note( IdentityHashMap<Gizmo, Ref> refs, Gizmo value, Ref ref, Gizmo holder, Group root ) {
		if (value == holder || value == root || refs.containsKey( value )) return;
		refs.put( value, ref );
	}

	//"GameScene.toolbar.btnQuick[2]": the holder's own path, then this field. "" when the Gizmo has no field.
	static String pathOf( Gizmo g, Map<Gizmo, Ref> refs ) {
		Ref ref = refs.get( g );
		if (ref == null) return "";
		StringBuilder tail = new StringBuilder( ref.local() );
		Gizmo holder = ref.holder;
		for (int guard = 0; guard < 16; guard++) {
			Ref up = holder == null ? null : refs.get( holder );
			if (up == null) {
				return ( holder == null ? ref.owner : holder.getClass().getSimpleName() ) + "." + tail;
			}
			tail.insert( 0, up.local() + "." );
			holder = up.holder;
		}
		return tail.toString();
	}
}
