// Copyright The Tuweni Authors
// SPDX-License-Identifier: Apache-2.0
package org.apache.tuweni.concurrent

import java.util.Objects.requireNonNull
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.PriorityBlockingQueue
import java.util.function.Consumer
import java.util.function.LongSupplier

/**
 * A concurrent hash set that stores values along with an expiry.
 *
 * Elements are stored in the set until their expiry is reached, after which they will no longer be
 * available and will appear as if removed. The actual removal is done lazily whenever the set is
 * accessed, or when the [purgeExpired] method is invoked.
 *
 * @param E The element type.
 */
class ExpiringSet<E : Any>
internal constructor(
  evictionTimeout: Long,
  private val currentTimeSupplier: LongSupplier,
  private val globalExpiryListener: Consumer<E>?,
) : MutableSet<E> {

  // Uses object equality, to ensure uniqueness as a value in the storage map
  private class ExpiringEntry<E>(
    val element: E,
    val expiry: Long,
    val expiryListener: Consumer<E>?,
  ) : Comparable<ExpiringEntry<E>> {
    override fun compareTo(other: ExpiringEntry<E>): Int = expiry.compareTo(other.expiry)
  }

  private val storage: ConcurrentHashMap<E, ExpiringEntry<E>> = ConcurrentHashMap()
  private val expiryQueue: PriorityBlockingQueue<ExpiringEntry<E>> = PriorityBlockingQueue()
  private val evictionTimeout: Long

  init {
    require(evictionTimeout > 0) { "Invalid eviction timeout $evictionTimeout" }
    this.evictionTimeout = evictionTimeout
  }

  /**
   * Construct an empty expiring set.
   *
   * @param evictionTimeout the default eviction timeout for entries in milliseconds.
   */
  constructor(evictionTimeout: Long) :
    this(evictionTimeout, LongSupplier { System.currentTimeMillis() }, null)

  /**
   * Construct an empty expiring set.
   *
   * @param evictionTimeout the default eviction timeout for entries in milliseconds.
   * @param expiryListener a listener that will be called for each entry expiration
   */
  constructor(evictionTimeout: Long, expiryListener: Consumer<E>) :
    this(evictionTimeout, LongSupplier { System.currentTimeMillis() }, expiryListener)

  /** Construct an empty set. */
  constructor() : this(Long.MAX_VALUE, LongSupplier { System.currentTimeMillis() }, null)

  override fun contains(element: E): Boolean {
    purgeExpired()
    return storage.containsKey(element)
  }

  override fun containsAll(elements: Collection<E>): Boolean {
    purgeExpired()
    for (element in elements) {
      if (!storage.containsKey(element)) {
        return false
      }
    }
    return true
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

  override fun iterator(): MutableIterator<E> {
    purgeExpired()
    return storage.keys.iterator()
  }

  override fun add(element: E): Boolean {
    requireNonNull(element)
    purgeExpired()
    val oldEntry =
      storage.put(
        element,
        ExpiringEntry(
          element,
          currentTimeSupplier.asLong + evictionTimeout,
          globalExpiryListener,
        ),
      )
    return oldEntry == null
  }

  /**
   * Adds the specified element to this set if it is not already present, and expires the entry
   * when the specified expiry time is reached.
   *
   * @param element The element to add to the set.
   * @param expiry The expiry time for the element, in milliseconds since the epoch.
   * @return `true` if this set did not already contain the specified element.
   */
  fun add(element: E, expiry: Long): Boolean = add(element, expiry, globalExpiryListener)

  /**
   * Adds the specified element to this set if it is not already present, and expires the entry
   * when the specified expiry time is reached.
   *
   * @param element The element to add to the set.
   * @param expiry The expiry time for the element, in milliseconds since the epoch.
   * @param expiryListener A listener that will be invoked when the entry expires.
   * @return `true` if this set did not already contain the specified element.
   */
  fun add(element: E, expiry: Long, expiryListener: Consumer<E>?): Boolean {
    requireNonNull(element)

    val now = currentTimeSupplier.asLong
    purgeExpired(now)

    if (expiry <= now) {
      val removedPrevious = remove(element)
      expiryListener?.accept(element)
      return removedPrevious
    }

    val newEntry =
      ExpiringEntry(element, expiry, expiryListener ?: globalExpiryListener)
    val oldEntry = storage.put(element, newEntry)
    expiryQueue.offer(newEntry)
    if (oldEntry != null && oldEntry.expiry < Long.MAX_VALUE) {
      expiryQueue.remove(oldEntry)
    }
    return oldEntry == null
  }

  override fun addAll(elements: Collection<E>): Boolean {
    requireNonNull(elements)
    purgeExpired()
    var noOldElements = true
    for (element in elements) {
      val oldEntry =
        storage.put(element, ExpiringEntry(element, Long.MAX_VALUE, globalExpiryListener))
      if (oldEntry != null) {
        noOldElements = false
      }
    }
    return noOldElements
  }

  override fun remove(element: E): Boolean {
    requireNonNull(element)
    purgeExpired()
    val entry = storage.remove(element) ?: return false
    if (entry.expiry < Long.MAX_VALUE) {
      expiryQueue.remove(entry)
    }
    return true
  }

  override fun removeAll(elements: Collection<E>): Boolean {
    requireNonNull(elements)
    purgeExpired()
    var changed = false
    for (element in elements) {
      val entry = storage.remove(element)
      if (entry != null) {
        if (entry.expiry < Long.MAX_VALUE) {
          expiryQueue.remove(entry)
        }
        changed = true
      }
    }
    return changed
  }

  override fun retainAll(elements: Collection<E>): Boolean = throw UnsupportedOperationException()

  override fun clear() {
    expiryQueue.clear()
    storage.clear()
  }

  /**
   * Force immediate expiration of any key/value pairs that have reached their expiry.
   *
   * @return The earliest expiry time for the current entries in the map (in milliseconds since
   *     the epoch), or `Long.MAX_VALUE` if there are no entries due to expire.
   */
  fun purgeExpired(): Long = purgeExpired(currentTimeSupplier.asLong)

  private fun purgeExpired(oldest: Long): Long {
    var entry: ExpiringEntry<E>? = expiryQueue.peek()
    while (entry != null && entry.expiry <= oldest) {
      if (!expiryQueue.remove(entry) || !storage.remove(entry.element, entry)) {
        entry = expiryQueue.peek()
        continue
      }
      entry.expiryListener?.accept(entry.element)
      entry = expiryQueue.peek()
    }
    return entry?.expiry ?: Long.MAX_VALUE
  }

  override fun equals(other: Any?): Boolean {
    if (other == null) return false
    if (other === this) return true
    if (other !is ExpiringSet<*>) return false
    return storage == other.storage
  }

  override fun hashCode(): Int = storage.hashCode()
}
