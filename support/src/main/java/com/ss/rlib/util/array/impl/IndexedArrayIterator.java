package com.ss.rlib.util.array.impl;

import com.ss.rlib.util.array.ArrayIterator;
import java.util.NoSuchElementException;

/** Shared cursor rules for object and primitive arrays, including swap removal. */
abstract class IndexedArrayIterator<E> implements ArrayIterator<E> {
    private int cursor;
    private boolean canRemove;

    abstract int size();
    abstract E elementAt(int index);
    abstract void removeAt(int index, boolean ordered);

    @Override
    public final boolean hasNext() {
        return cursor < size();
    }

    @Override
    public final int index() {
        return cursor - 1;
    }

    @Override
    public final E next() {
        if (!hasNext()) throw new NoSuchElementException();
        E value = elementAt(cursor);
        cursor++;
        canRemove = true;
        return value;
    }

    @Override
    public final void remove() {
        removeCurrent(true);
    }

    @Override
    public final void fastRemove() {
        removeCurrent(false);
    }

    private void removeCurrent(boolean ordered) {
        if (!canRemove) throw new IllegalStateException();
        removeAt(cursor - 1, ordered);
        cursor--;
        canRemove = false;
    }
}
