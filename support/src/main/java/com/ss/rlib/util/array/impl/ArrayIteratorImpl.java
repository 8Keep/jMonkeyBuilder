package com.ss.rlib.util.array.impl;

import com.ss.rlib.util.array.Array;

public class ArrayIteratorImpl<E> extends IndexedArrayIterator<E> {
    private final Array<E> array;

    public ArrayIteratorImpl(Array<E> array) {
        this.array = array;
    }

    @Override int size() { return array.size(); }
    @Override E elementAt(int index) { return array.get(index); }

    @Override
    void removeAt(int index, boolean ordered) {
        if (ordered) array.slowRemove(index);
        else array.fastRemove(index);
    }
}
