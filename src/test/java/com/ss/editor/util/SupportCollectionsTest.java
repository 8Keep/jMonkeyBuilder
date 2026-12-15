package com.ss.editor.util;

import com.ss.rlib.io.impl.ReuseBytesInputStream;
import com.ss.rlib.util.array.ArrayFactory;
import com.ss.rlib.util.array.ArrayIterator;
import com.ss.rlib.util.array.impl.FastIntegerArray;
import com.ss.rlib.util.array.impl.FastLongArray;
import com.ss.rlib.util.dictionary.DictionaryFactory;
import java.io.IOException;
import java.util.NoSuchElementException;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;

import static org.junit.jupiter.api.Assertions.*;

class SupportCollectionsTest {
    static Stream<ArrayIterator<?>> iterators() {
        var elements = ArrayFactory.newArray(Integer.class);
        elements.add(42);
        elements.add(23);
        elements.add(19);
        return Stream.of(elements.iterator(), new FastIntegerArray(8).add(42).add(23).add(19).iterator(),
                new FastLongArray(8).add(42).add(23).add(19).iterator());
    }

    @ParameterizedTest
    @MethodSource("iterators")
    void removeHonorsPositionAndOrderAndStopsAtTheLogicalEnd(ArrayIterator<?> iterator) {
        assertThrows(IllegalStateException.class, iterator::remove);
        assertEquals(42, ((Number) iterator.next()).intValue());
        iterator.remove();
        assertThrows(IllegalStateException.class, iterator::fastRemove);
        assertEquals(23, ((Number) iterator.next()).intValue());
        assertEquals(19, ((Number) iterator.next()).intValue());
        assertFalse(iterator.hasNext());
        assertThrows(NoSuchElementException.class, iterator::next);
    }

    @ParameterizedTest
    @MethodSource("iterators")
    void fastRemoveRevisitsTheSwappedElement(ArrayIterator<?> iterator) {
        iterator.next();
        iterator.fastRemove();
        assertEquals(19, ((Number) iterator.next()).intValue());
        assertEquals(23, ((Number) iterator.next()).intValue());
        assertThrows(NoSuchElementException.class, iterator::next);
    }

    @Test void slicesCountFromTheirOwnOffsetEvenAfterReuseOrReset() throws IOException {
        var input = new ReuseBytesInputStream(new byte[]{5, 6, 7, 8}, 1, 2);
        assertEquals(6, input.read());
        input.reset();
        assertArrayEquals(new byte[]{6, 7}, input.readAllBytes());
        input.initFor(new byte[]{0, 1, 2, 3, 4, 5}, 3, 2);
        assertEquals(2, input.available());
        assertArrayEquals(new byte[]{3, 4}, input.readAllBytes());
        assertThrows(IndexOutOfBoundsException.class, () -> input.initFor(new byte[1], 1, 1));
    }

    @Test void concurrentDictionarySizesFollowInsertsUpdatesRemovalAndClear() {
        var ints = DictionaryFactory.<String>newConcurrentAtomicIntegerDictionary();
        var longs = DictionaryFactory.<String>newConcurrentAtomicLongDictionary();
        var keys = DictionaryFactory.<String, String>newConcurrentAtomicObjectDictionary();
        for (int key = 0; key < 64; key++) {
            ints.put(key, "number");
            longs.put(key, "large");
            keys.put("key" + key, "value");
        }
        ints.put(10, "new");
        longs.remove(20);
        keys.clear();
        assertEquals(64, ints.size());
        assertEquals(63, longs.size());
        assertEquals(0, keys.size());
    }
}
