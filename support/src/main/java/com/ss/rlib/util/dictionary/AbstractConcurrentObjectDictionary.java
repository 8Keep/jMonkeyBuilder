package com.ss.rlib.util.dictionary;

import org.jetbrains.annotations.NotNull;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * The base implementation of the {@link ConcurrentObjectDictionary}.
 *
 * @param <K> the type parameter
 * @param <V> the type parameter
 * @author JavaSaBr
 */
public abstract class AbstractConcurrentObjectDictionary<K, V> extends AbstractObjectDictionary<K, V> implements ConcurrentObjectDictionary<K, V> {

    /**
     * Тhe array of entries.
     */
    private volatile ObjectEntry<K, V>[] content;

    /**
     * The next size value at which to resize (capacity * load factor).
     */
    private volatile int threshold;

    /**
     * The count of values in this {@link Dictionary}.
     */
    private final AtomicInteger size = new AtomicInteger();

    /**
     * Instantiates a new Abstract concurrent object dictionary.
     */
    protected AbstractConcurrentObjectDictionary() {
        this(DEFAULT_LOAD_FACTOR, DEFAULT_INITIAL_CAPACITY);
    }

    /**
     * Instantiates a new Abstract concurrent object dictionary.
     *
     * @param loadFactor the load factor
     */
    protected AbstractConcurrentObjectDictionary(final float loadFactor) {
        this(loadFactor, DEFAULT_INITIAL_CAPACITY);
    }

    /**
     * Instantiates a new Abstract concurrent object dictionary.
     *
     * @param initCapacity the init capacity
     */
    protected AbstractConcurrentObjectDictionary(final int initCapacity) {
        this(DEFAULT_LOAD_FACTOR, initCapacity);
    }

    /**
     * Instantiates a new Abstract concurrent object dictionary.
     *
     * @param loadFactor   the load factor
     * @param initCapacity the init capacity
     */
    protected AbstractConcurrentObjectDictionary(final float loadFactor, final int initCapacity) {
        super(loadFactor, initCapacity);
    }

    @Override
    public void setContent(@NotNull final ObjectEntry<K, V>[] content) {
        this.content = content;
    }

    @NotNull
    @Override
    public ObjectEntry<K, V>[] content() {
        return content;
    }

    @Override
    public int getThreshold() {
        return threshold;
    }

    @Override
    protected void setSize(final int size) {
        this.size.set(size);
    }

    @Override
    public void setThreshold(final int threshold) {
        this.threshold = threshold;
    }

    @Override
    protected int decrementSizeAndGet() {
        return size.decrementAndGet();
    }

    @Override
    protected int incrementSizeAndGet() {
        return size.incrementAndGet();
    }

    @Override
    public final int size() {
        return size.get();
    }
}
