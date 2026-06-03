// Copyright The Tuweni Authors
// SPDX-License-Identifier: Apache-2.0
package org.apache.tuweni.concurrent

import java.util.Objects.requireNonNull
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.PriorityBlockingQueue
import java.util.function.BiConsumer
import java.util.function.BiFunction
import java.util.function.Function
import java.util.function.LongSupplier

/**
 * A concurrent hash map that stores values along with an expiry.
 *
 * Values are stored in the map until their expiry is reached, after which they will no longer be
 * available and will appear as if removed. The actual removal is done lazily whenever the map is
 * accessed, or when the [purgeExpired] method is invoked.
 *
 * @param K The key type.
 * @param V The value type.
 */
class ExpiringMap<K : Any, V : Any>
internal constructor(
  private val currentTimeSupplier: LongSupplier,
  private val defaultTimeout: Long,
  private val globalExpiryListener: BiConsumer<K, V>?,
) : MutableMap<K, V> {

  // Uses object equality, to ensure uniqueness as a value in the storage map
  private class ExpiringEntry<K, V>(
    val key: K,
    val value: V,
    val expiry: Long,
    val expiryListener: BiConsumer<K, V>?,
  ) : Comparable<ExpiringEntry<K, V>> {
    override fun compareTo(other: ExpiringEntry<K, V>): Int = expiry.compareTo(other.expiry)
  }

  private val storage: ConcurrentHashMap<K, ExpiringEntry<K, V>> = ConcurrentHashMap()
  private val expiryQueue: PriorityBlockingQueue<ExpiringEntry<K, V>> = PriorityBlockingQueue()

  /** Construct an empty map. */
  constructor() : this(LongSupplier { System.currentTimeMillis() }, Long.MAX_VALUE, null)

  /**
   * Construct a map with a default timeout value.
   *
   * @param defaultTimeout the default timeout in milliseconds
   */
  constructor(defaultTimeout: Long) :
    this(LongSupplier { System.currentTimeMillis() }, defaultTimeout, null)

  /**
   * Construct a map with a default timeout value and a global expiration listener.
   *
   * @param defaultTimeout the default timeout in milliseconds
   * @param expiryListener a listener that will be called for each entry expiration
   */
  constructor(defaultTimeout: Long, expiryListener: BiConsumer<K, V>) :
    this(LongSupplier { System.currentTimeMillis() }, defaultTimeout, expiryListener)

  override fun get(key: K): V? {
    requireNonNull(key)
    purgeExpired()
    return storage[key]?.value
  }

  override fun getOrDefault(key: K, defaultValue: V): V = get(key) ?: defaultValue

  override fun containsKey(key: K): Boolean {
    requireNonNull(key)
    purgeExpired()
    return storage.containsKey(key)
  }

  override fun containsValue(value: V): Boolean {
    requireNonNull(value)
    purgeExpired()
    return storage.values.any { it.value == value }
  }

  override val size: Int
    get() {
      purgeExpired()
      return storage.size
    }

  override fun isEmpty(): Boolean {
    purgeExpired()
    return storage.isEmpty()
  }

  override fun put(key: K, value: V): V? {
    requireNonNull(key)
    requireNonNull(value)
    purgeExpired()
    val oldEntry =
      storage.put(key, ExpiringEntry(key, value, defaultTimeout, globalExpiryListener))
    return oldEntry?.value
  }

  /**
   * Associates the specified value with the specified key in this map, and expires the entry when
   * the specified expiry time is reached.
   *
   * @param key The key with which the specified value is to be associated.
   * @param value The value to be associated with the specified key.
   * @param expiry The expiry time for the value, in milliseconds since the epoch.
   * @return The previous value associated with `key`, or `null` if there was no mapping for `key`.
   */
  fun put(key: K, value: V, expiry: Long): V? = put(key, value, expiry, globalExpiryListener)

  /**
   * Associates the specified value with the specified key in this map, and expires the entry when
   * the specified expiry time is reached.
   *
   * @param key The key with which the specified value is to be associated.
   * @param value The value to be associated with the specified key.
   * @param expiry The expiry time for the value, in milliseconds since the epoch.
   * @param expiryListener A listener that will be invoked when the entry expires.
   * @return The previous value associated with `key`, or `null` if there was no mapping for `key`.
   */
  fun put(key: K, value: V, expiry: Long, expiryListener: BiConsumer<K, V>?): V? {
    requireNonNull(key)
    requireNonNull(value)
    if (expiry >= Long.MAX_VALUE) {
      return put(key, value)
    }

    val now = currentTimeSupplier.asLong
    purgeExpired(now)

    if (expiry <= now) {
      val previous = remove(key)
      expiryListener?.accept(key, value)
      return previous
    }

    val newEntry =
      ExpiringEntry(key, value, expiry, expiryListener ?: globalExpiryListener)
    val oldEntry = storage.put(key, newEntry)
    expiryQueue.offer(newEntry)
    if (oldEntry != null && oldEntry.expiry < Long.MAX_VALUE) {
      expiryQueue.remove(oldEntry)
    }
    return oldEntry?.value
  }

  override fun putAll(from: Map<out K, V>) {
    requireNonNull(from)
    purgeExpired()
    for ((k, v) in from) {
      storage.put(k, ExpiringEntry(k, v, defaultTimeout, globalExpiryListener))
    }
  }

  override fun putIfAbsent(key: K, value: V): V? {
    requireNonNull(key)
    requireNonNull(value)
    purgeExpired()
    val oldEntry =
      storage.putIfAbsent(key, ExpiringEntry(key, value, defaultTimeout, globalExpiryListener))
    return oldEntry?.value
  }

  /**
   * If the specified key is not already associated with a value, associates the specified value
   * with the specified key in this map, and expires the entry when the specified expiry time is
   * reached.
   */
  fun putIfAbsent(key: K, value: V, expiry: Long): V? =
    putIfAbsent(key, value, expiry, globalExpiryListener)

  /**
   * If the specified key is not already associated with a value, associates the specified value
   * with the specified key in this map, and expires the entry when the specified expiry time is
   * reached.
   */
  fun putIfAbsent(key: K, value: V, expiry: Long, expiryListener: BiConsumer<K, V>?): V? {
    requireNonNull(key)
    requireNonNull(value)
    if (expiry >= Long.MAX_VALUE) {
      return put(key, value)
    }

    val now = currentTimeSupplier.asLong
    purgeExpired(now)

    if (expiry <= now) {
      val previous = remove(key)
      expiryListener?.accept(key, value)
      return previous
    }

    val newEntry =
      ExpiringEntry(key, value, expiry, expiryListener ?: globalExpiryListener)
    val oldEntry = storage.putIfAbsent(key, newEntry)
    if (oldEntry == null) {
      expiryQueue.offer(newEntry)
      return null
    }
    return oldEntry.value
  }

  override fun compute(key: K, remappingFunction: BiFunction<in K, in V?, out V?>): V? {
    @Suppress("UNCHECKED_CAST")
    val nullableStorage =
      storage as java.util.concurrent.ConcurrentMap<K, ExpiringEntry<K, V>?>
    val newEntry =
      nullableStorage.compute(key) { k, oldEntry ->
        if (oldEntry != null && oldEntry.expiry < Long.MAX_VALUE) {
          expiryQueue.remove(oldEntry)
        }
        val oldValue = oldEntry?.value
        val newValue = remappingFunction.apply(k, oldValue)
        if (newValue == null) null else ExpiringEntry(k, newValue, defaultTimeout, null)
      }
    return newEntry?.value
  }

  override fun computeIfAbsent(key: K, mappingFunction: Function<in K, out V>): V =
    computeIfAbsent(key, defaultTimeout, mappingFunction)!!

  fun computeIfAbsent(key: K, expiration: Long, mappingFunction: Function<in K, out V?>): V? {
    @Suppress("UNCHECKED_CAST")
    val nullableStorage =
      storage as java.util.concurrent.ConcurrentMap<K, ExpiringEntry<K, V>?>
    val newEntry =
      nullableStorage.computeIfAbsent(key) { k ->
        val newValue = mappingFunction.apply(k)
        if (newValue == null) null else ExpiringEntry(k, newValue, expiration, null)
      }
    return newEntry?.value
  }

  override fun computeIfPresent(
    key: K,
    remappingFunction: BiFunction<in K, in V, out V?>,
  ): V? {
    @Suppress("UNCHECKED_CAST")
    val nullableStorage =
      storage as java.util.concurrent.ConcurrentMap<K, ExpiringEntry<K, V>?>
    val newEntry =
      nullableStorage.computeIfPresent(key) { k, oldEntry ->
        if (oldEntry!!.expiry < Long.MAX_VALUE) {
          expiryQueue.remove(oldEntry)
        }
        val newValue = remappingFunction.apply(k, oldEntry.value)
        if (newValue == null) null else ExpiringEntry(k, newValue, defaultTimeout, globalExpiryListener)
      }
    return newEntry?.value
  }

  override fun merge(
    key: K,
    value: V,
    remappingFunction: BiFunction<in V, in V, out V?>,
  ): V? {
    @Suppress("UNCHECKED_CAST")
    val nullableStorage =
      storage as java.util.concurrent.ConcurrentMap<K, ExpiringEntry<K, V>?>
    val entry =
      nullableStorage.merge(
        key,
        ExpiringEntry(key, value, defaultTimeout, null),
      ) { oldEntry, newEntry ->
        if (oldEntry!!.expiry < Long.MAX_VALUE) {
          expiryQueue.remove(oldEntry)
        }
        val newValue = remappingFunction.apply(oldEntry.value, newEntry!!.value)
        if (newValue == null) null else ExpiringEntry(key, newValue, defaultTimeout, globalExpiryListener)
      }
    return entry?.value
  }

  override fun replace(key: K, value: V): V? {
    val oldEntry =
      storage.replace(key, ExpiringEntry(key, value, defaultTimeout, globalExpiryListener))
    if (oldEntry != null) {
      if (oldEntry.expiry < Long.MAX_VALUE) {
        expiryQueue.remove(oldEntry)
      }
      return oldEntry.value
    }
    return null
  }

  override fun replace(key: K, oldValue: V, newValue: V): Boolean {
    requireNonNull(oldValue)
    requireNonNull(newValue)
    val entry =
      storage.computeIfPresent(key) { k, oldEntry ->
        if (oldEntry.value == oldValue) {
          if (oldEntry.expiry < Long.MAX_VALUE) {
            expiryQueue.remove(oldEntry)
          }
          ExpiringEntry(k, newValue, defaultTimeout, globalExpiryListener)
        } else {
          oldEntry
        }
      }
    return entry != null && entry.value == newValue
  }

  override fun replaceAll(function: BiFunction<in K, in V, out V>) {
    storage.replaceAll { k, oldEntry ->
      if (oldEntry.expiry < Long.MAX_VALUE) {
        expiryQueue.remove(oldEntry)
      }
      ExpiringEntry(
        k,
        requireNonNull(function.apply(k, oldEntry.value)),
        defaultTimeout,
        globalExpiryListener,
      )
    }
  }

  override fun remove(key: K): V? {
    requireNonNull(key)
    purgeExpired()
    val entry = storage.remove(key) ?: return null
    if (entry.expiry < Long.MAX_VALUE) {
      expiryQueue.remove(entry)
    }
    return entry.value
  }

  override fun remove(key: K, value: V): Boolean {
    requireNonNull(key)
    requireNonNull(value)
    purgeExpired()
    val entry = storage[key]
    if (entry == null || value != entry.value) {
      return false
    }
    if (!storage.remove(key, entry)) {
      return false
    }
    if (entry.expiry < Long.MAX_VALUE) {
      expiryQueue.remove(entry)
    }
    return true
  }

  override fun clear() {
    expiryQueue.clear()
    storage.clear()
  }

  override val keys: MutableSet<K>
    get() {
      purgeExpired()
      return storage.keys
    }

  override val values: MutableCollection<V>
    get() {
      purgeExpired()
      return storage.values.map { it.value }.toMutableList()
    }

  override val entries: MutableSet<MutableMap.MutableEntry<K, V>>
    get() {
      purgeExpired()
      return storage.entries
        .map { e ->
          object : MutableMap.MutableEntry<K, V> {
            override val key: K = e.key
            override val value: V get() = e.value.value
            override fun setValue(newValue: V): V = throw UnsupportedOperationException()
          }
        }
        .toMutableSet()
    }

  override fun forEach(action: BiConsumer<in K, in V>) {
    storage.forEach { (k, v) -> action.accept(k, v.value) }
  }

  /**
   * Force immediate expiration of any key/value pairs that have reached their expiry.
   *
   * @return The earliest expiry time for the current entries in the map (in milliseconds since
   *     the epoch), or `Long.MAX_VALUE` if there are no entries due to expire.
   */
  fun purgeExpired(): Long = purgeExpired(currentTimeSupplier.asLong)

  private fun purgeExpired(oldest: Long): Long {
    var entry: ExpiringEntry<K, V>? = expiryQueue.peek()
    while (entry != null && entry.expiry <= oldest) {
      if (!expiryQueue.remove(entry) || !storage.remove(entry.key, entry)) {
        entry = expiryQueue.peek()
        continue
      }
      entry.expiryListener?.accept(entry.key, entry.value)
      entry = expiryQueue.peek()
    }
    return entry?.expiry ?: Long.MAX_VALUE
  }

  override fun equals(other: Any?): Boolean {
    if (other == null) return false
    if (other === this) return true
    if (other !is ExpiringMap<*, *>) return false
    return storage == other.storage
  }

  override fun hashCode(): Int = storage.hashCode()
}
