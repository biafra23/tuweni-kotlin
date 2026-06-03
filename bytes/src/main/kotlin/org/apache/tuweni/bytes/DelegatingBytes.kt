// Copyright The Tuweni Authors
// SPDX-License-Identifier: Apache-2.0
package org.apache.tuweni.bytes

import io.vertx.core.buffer.Buffer
import java.math.BigInteger
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.security.MessageDigest

/**
 * A class that holds and delegates all operations to its inner bytes field.
 *
 * This class may be used to create more types that represent bytes, but need a different name
 * for business logic.
 */
open class DelegatingBytes(
  internal val delegate: Bytes,
) : AbstractBytes(), Bytes {

  override fun size(): Int = delegate.size()

  override fun get(i: Int): Byte = delegate.get(i)

  override fun slice(index: Int, length: Int): Bytes = delegate.slice(index, length)

  override fun copy(): Bytes = Bytes.wrap(toArray())

  override fun mutableCopy(): MutableBytes = MutableBytes.wrap(toArray())

  override fun toArray(): ByteArray = delegate.toArray()

  override fun toArray(byteOrder: ByteOrder): ByteArray = delegate.toArray(byteOrder)

  override fun toArrayUnsafe(): ByteArray = delegate.toArrayUnsafe()

  override fun toString(): String = delegate.toString()

  override fun getInt(i: Int): Int = delegate.getInt(i)

  override fun getInt(i: Int, order: ByteOrder): Int = delegate.getInt(i, order)

  override fun toInt(): Int = delegate.toInt()

  override fun toInt(order: ByteOrder): Int = delegate.toInt(order)

  override fun isEmpty(): Boolean = delegate.isEmpty()

  override fun getLong(i: Int): Long = delegate.getLong(i)

  override fun getLong(i: Int, order: ByteOrder): Long = delegate.getLong(i, order)

  override fun toLong(): Long = delegate.toLong()

  override fun toLong(order: ByteOrder): Long = delegate.toLong(order)

  override fun toBigInteger(): BigInteger = delegate.toBigInteger()

  override fun toBigInteger(order: ByteOrder): BigInteger = delegate.toBigInteger(order)

  override fun toUnsignedBigInteger(): BigInteger = delegate.toUnsignedBigInteger()

  override fun toUnsignedBigInteger(order: ByteOrder): BigInteger = delegate.toUnsignedBigInteger(order)

  override fun isZero(): Boolean = delegate.isZero()

  override fun hasLeadingZero(): Boolean = delegate.hasLeadingZero()

  override fun numberOfLeadingZeros(): Int = delegate.numberOfLeadingZeros()

  override fun hasLeadingZeroByte(): Boolean = delegate.hasLeadingZeroByte()

  override fun numberOfLeadingZeroBytes(): Int = delegate.numberOfLeadingZeroBytes()

  override fun numberOfTrailingZeroBytes(): Int = delegate.numberOfTrailingZeroBytes()

  override fun bitLength(): Int = delegate.bitLength()

  override fun and(other: Bytes): Bytes = delegate.and(other)

  override fun <T : MutableBytes> and(other: Bytes, result: T): T = delegate.and(other, result)

  override fun or(other: Bytes): Bytes = delegate.or(other)

  override fun <T : MutableBytes> or(other: Bytes, result: T): T = delegate.or(other, result)

  override fun xor(other: Bytes): Bytes = delegate.xor(other)

  override fun <T : MutableBytes> xor(other: Bytes, result: T): T = delegate.xor(other, result)

  override fun <T : MutableBytes> shiftRight(distance: Int, result: T): T = delegate.shiftRight(distance, result)

  override fun <T : MutableBytes> shiftLeft(distance: Int, result: T): T = delegate.shiftLeft(distance, result)

  override fun slice(i: Int): Bytes = delegate.slice(i)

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

  override fun <T : Appendable> appendHexTo(appendable: T): T = delegate.appendHexTo(appendable)

  override fun commonPrefixLength(other: Bytes): Int = delegate.commonPrefixLength(other)

  override fun commonPrefix(other: Bytes): Bytes = delegate.commonPrefix(other)

  override fun trimLeadingZeros(): Bytes = delegate.trimLeadingZeros()

  override fun update(digest: MessageDigest) {
    delegate.update(digest)
  }

  override fun reverse(): Bytes = delegate.reverse()

  override fun toHexString(): String = delegate.toHexString()

  override fun toUnprefixedHexString(): String = delegate.toUnprefixedHexString()

  override fun toEllipsisHexString(): String = delegate.toEllipsisHexString()

  override fun toShortHexString(): String = delegate.toShortHexString()

  override fun toQuantityHexString(): String = delegate.toQuantityHexString()

  override fun toBase64String(): String = delegate.toBase64String()

  override fun compareTo(other: Bytes): Int = delegate.compareTo(other)

  override fun equals(obj: Any?): Boolean = delegate.equals(obj)

  override fun hashCode(): Int = delegate.hashCode()
}
