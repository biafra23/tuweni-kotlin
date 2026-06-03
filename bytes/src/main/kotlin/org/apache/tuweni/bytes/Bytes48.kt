// Copyright The Tuweni Authors
// SPDX-License-Identifier: Apache-2.0
package org.apache.tuweni.bytes

import java.security.SecureRandom
import java.util.Random

/** A [Bytes] value that is guaranteed to contain exactly 48 bytes. */
interface Bytes48 : Bytes {

  companion object {
    /** The number of bytes in this value - i.e. 48 */
    @JvmField
    val SIZE: Int = 48

    /** A `Bytes48` containing all zero bytes. */
    @JvmField
    val ZERO: Bytes48 = wrap(ByteArray(SIZE))

    /** Wrap the provided byte array, which must be of length 48, as a [Bytes48]. */
    @JvmStatic
    fun wrap(bytes: ByteArray): Bytes48 {
      Checks.checkNotNull(bytes)
      Checks.checkArgument(bytes.size == SIZE, "Expected %s bytes but got %s", SIZE, bytes.size)
      return wrap(bytes, 0)
    }

    /** Wrap a slice/sub-part of the provided array as a [Bytes48]. */
    @JvmStatic
    fun wrap(bytes: ByteArray, offset: Int): Bytes48 {
      Checks.checkNotNull(bytes)
      return ArrayWrappingBytes48(bytes, offset)
    }

    /** Wrap a the provided value, which must be of size 48, as a [Bytes48]. */
    @JvmStatic
    fun wrap(value: Bytes): Bytes48 {
      Checks.checkNotNull(value)
      if (value is Bytes48) {
        return value
      }
      Checks.checkArgument(value.size() == SIZE, "Expected %s bytes but got %s", SIZE, value.size())
      return DelegatingBytes48(value)
    }

    /** Wrap a slice/sub-part of the provided value as a [Bytes48]. */
    @JvmStatic
    fun wrap(value: Bytes, offset: Int): Bytes48 {
      Checks.checkNotNull(value)
      if (value is Bytes48) {
        return value
      }
      val slice = value.slice(offset, SIZE)
      if (slice is Bytes48) {
        return slice
      }
      return DelegatingBytes48(wrap(slice))
    }

    /** Left pad a [Bytes] value with zero bytes to create a [Bytes48]. */
    @JvmStatic
    fun leftPad(value: Bytes): Bytes48 {
      Checks.checkNotNull(value)
      if (value is Bytes48) {
        return value
      }
      Checks.checkArgument(value.size() <= SIZE, "Expected at most %s bytes but got %s", SIZE, value.size())
      val result = MutableBytes48.create()
      value.copyTo(result, SIZE - value.size())
      return result
    }

    /** Right pad a [Bytes] value with zero bytes to create a [Bytes48]. */
    @JvmStatic
    fun rightPad(value: Bytes): Bytes48 {
      Checks.checkNotNull(value)
      if (value is Bytes48) {
        return value
      }
      Checks.checkArgument(value.size() <= SIZE, "Expected at most %s bytes but got %s", SIZE, value.size())
      val result = MutableBytes48.create()
      value.copyTo(result, 0)
      return result
    }

    /** Parse a hexadecimal string into a [Bytes48]. */
    @JvmStatic
    fun fromHexStringLenient(str: CharSequence): Bytes48 {
      Checks.checkNotNull(str)
      return wrap(BytesValues.fromRawHexString(str, SIZE, true))
    }

    /** Parse a hexadecimal string into a [Bytes48]. */
    @JvmStatic
    fun fromHexString(str: CharSequence): Bytes48 {
      Checks.checkNotNull(str)
      return wrap(BytesValues.fromRawHexString(str, SIZE, false))
    }

    /** Generate random bytes. */
    @JvmStatic
    fun random(): Bytes48 = random(SecureRandom())

    /** Generate random bytes. */
    @JvmStatic
    fun random(generator: Random): Bytes48 {
      val array = ByteArray(48)
      generator.nextBytes(array)
      return wrap(array)
    }

    /** Parse a hexadecimal string into a [Bytes48]. */
    @JvmStatic
    fun fromHexStringStrict(str: CharSequence): Bytes48 {
      Checks.checkNotNull(str)
      return wrap(BytesValues.fromRawHexString(str, -1, false))
    }
  }

  override fun size(): Int = SIZE

  /** Return a bit-wise AND of these bytes and the supplied bytes. */
  fun and(other: Bytes48): Bytes48 = and(other, MutableBytes48.create())

  /** Return a bit-wise OR of these bytes and the supplied bytes. */
  fun or(other: Bytes48): Bytes48 = or(other, MutableBytes48.create())

  /** Return a bit-wise XOR of these bytes and the supplied bytes. */
  fun xor(other: Bytes48): Bytes48 = xor(other, MutableBytes48.create())

  override fun not(): Bytes48 = not(MutableBytes48.create())

  override fun shiftRight(distance: Int): Bytes48 = shiftRight(distance, MutableBytes48.create())

  override fun shiftLeft(distance: Int): Bytes48 = shiftLeft(distance, MutableBytes48.create())

  override fun copy(): Bytes48

  override fun mutableCopy(): MutableBytes48
}
