// Copyright The Tuweni Authors
// SPDX-License-Identifier: Apache-2.0
package org.apache.tuweni.bytes

import io.vertx.core.buffer.Buffer
import java.math.BigInteger
import java.nio.ByteBuffer
import java.security.MessageDigest

/**
 * A class that holds and delegates all operations to its inner bytes field.
 *
 * This class may be used to create more types that represent bytes, but need a different name
 * for business logic.
 */
open class DelegatingMutableBytes(
  internal val delegate: MutableBytes,
) : MutableBytes {

  override fun set(i: Int, b: Byte) {
    delegate.set(i, b)
  }

  override fun set(offset: Int, bytes: Bytes) {
    delegate.set(offset, bytes)
  }

  override fun setInt(i: Int, value: Int) {
    delegate.setInt(i, value)
  }

  override fun setLong(i: Int, value: Long) {
    delegate.setLong(i, value)
  }

  override fun increment(): MutableBytes = delegate.increment()

  override fun decrement(): MutableBytes = delegate.decrement()

  override fun mutableSlice(i: Int, length: Int): MutableBytes = delegate.mutableSlice(i, length)

  override fun fill(b: Byte) {
    delegate.fill(b)
  }

  override fun clear() {
    delegate.clear()
  }

  override fun size(): Int = delegate.size()

  override fun get(i: Int): Byte = delegate.get(i)

  override fun getInt(i: Int): Int = delegate.getInt(i)

  override fun toInt(): Int = delegate.toInt()

  override fun getLong(i: Int): Long = delegate.getLong(i)

  override fun toLong(): Long = delegate.toLong()

  override fun toBigInteger(): BigInteger = delegate.toBigInteger()

  override fun toUnsignedBigInteger(): BigInteger = delegate.toUnsignedBigInteger()

  override fun isZero(): Boolean = delegate.isZero()

  override fun numberOfLeadingZeros(): Int = delegate.numberOfLeadingZeros()

  override fun numberOfLeadingZeroBytes(): Int = delegate.numberOfLeadingZeroBytes()

  override fun hasLeadingZeroByte(): Boolean = delegate.hasLeadingZeroByte()

  override fun hasLeadingZero(): Boolean = delegate.hasLeadingZero()

  override fun bitLength(): Int = delegate.bitLength()

  override fun and(other: Bytes): Bytes = delegate.and(other)

  override fun <T : MutableBytes> and(other: Bytes, result: T): T = delegate.and(other, result)

  override fun or(other: Bytes): Bytes = delegate.or(other)

  override fun <T : MutableBytes> or(other: Bytes, result: T): T = delegate.or(other, result)

  override fun xor(other: Bytes): Bytes = delegate.xor(other)

  override fun <T : MutableBytes> xor(other: Bytes, result: T): T = delegate.xor(other, result)

  override fun <T : MutableBytes> not(result: T): T = delegate.not(result)

  override fun <T : MutableBytes> shiftRight(distance: Int, result: T): T = delegate.shiftRight(distance, result)

  override fun <T : MutableBytes> shiftLeft(distance: Int, result: T): T = delegate.shiftLeft(distance, result)

  override fun slice(i: Int): Bytes = delegate.slice(i)

  override fun slice(i: Int, length: Int): Bytes = delegate.slice(i, length)

  override fun copy(): Bytes = Bytes.wrap(delegate.toArray())

  override fun mutableCopy(): MutableBytes = MutableBytes.wrap(delegate.toArray())

  override fun copyTo(destination: MutableBytes) {
    delegate.copyTo(destination)
  }

  override fun copyTo(destination: MutableBytes, destinationOffset: Int) {
    delegate.copyTo(destination, destinationOffset)
  }

  override fun appendTo(byteBuffer: ByteBuffer) {
    delegate.appendTo(byteBuffer)
  }

  override fun appendTo(buffer: Buffer) {
    delegate.appendTo(buffer)
  }

  override fun commonPrefixLength(other: Bytes): Int = delegate.commonPrefixLength(other)

  override fun commonPrefix(other: Bytes): Bytes = delegate.commonPrefix(other)

  override fun update(digest: MessageDigest) {
    delegate.update(digest)
  }

  override fun toArray(): ByteArray = delegate.toArray()

  override fun toArrayUnsafe(): ByteArray = delegate.toArrayUnsafe()

  override fun toString(): String = delegate.toString()

  override fun toHexString(): String = delegate.toHexString()

  override fun toShortHexString(): String = delegate.toShortHexString()

  override fun equals(other: Any?): Boolean = delegate.equals(other)

  override fun hashCode(): Int = delegate.hashCode()
}
