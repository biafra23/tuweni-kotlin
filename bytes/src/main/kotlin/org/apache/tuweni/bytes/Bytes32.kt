// Copyright The Tuweni Authors
// SPDX-License-Identifier: Apache-2.0
package org.apache.tuweni.bytes

import java.security.SecureRandom
import java.util.Random

/** A [Bytes] value that is guaranteed to contain exactly 32 bytes. */
interface Bytes32 : Bytes {

  companion object {
    /** The number of bytes in this value - i.e. 32 */
    @JvmField
    val SIZE: Int = 32

    /** A `Bytes32` containing all zero bytes. */
    @JvmField
    val ZERO: Bytes32 = repeat(0.toByte())

    /** Generate a bytes object filled with the same byte. */
    @JvmStatic
    fun repeat(b: Byte): Bytes32 = ConstantBytes32Value(b)

    /** Wrap the provided byte array, which must be of length 32, as a [Bytes32]. */
    @JvmStatic
    fun wrap(bytes: ByteArray): Bytes32 {
      Checks.checkNotNull(bytes)
      Checks.checkArgument(bytes.size == SIZE, "Expected %s bytes but got %s", SIZE, bytes.size)
      return wrap(bytes, 0)
    }

    /** Wrap a slice/sub-part of the provided array as a [Bytes32]. */
    @JvmStatic
    fun wrap(bytes: ByteArray, offset: Int): Bytes32 {
      Checks.checkNotNull(bytes)
      return ArrayWrappingBytes32(bytes, offset)
    }

    /** Secures the provided byte array, which must be of length 32, as a [Bytes32]. */
    @JvmStatic
    fun secure(bytes: ByteArray): Bytes32 {
      Checks.checkNotNull(bytes)
      Checks.checkArgument(bytes.size == SIZE, "Expected %s bytes but got %s", SIZE, bytes.size)
      return secure(bytes, 0)
    }

    /** Secures a slice/sub-part of the provided array as a [Bytes32]. */
    @JvmStatic
    fun secure(bytes: ByteArray, offset: Int): Bytes32 {
      Checks.checkNotNull(bytes)
      return GuardedByteArrayBytes32(bytes, offset)
    }

    /** Wrap a the provided value, which must be of size 32, as a [Bytes32]. */
    @JvmStatic
    fun wrap(value: Bytes): Bytes32 {
      Checks.checkNotNull(value)
      if (value is Bytes32) {
        return value
      }
      Checks.checkArgument(value.size() == SIZE, "Expected %s bytes but got %s", SIZE, value.size())
      return DelegatingBytes32(value)
    }

    /** Wrap a slice/sub-part of the provided value as a [Bytes32]. */
    @JvmStatic
    fun wrap(value: Bytes, offset: Int): Bytes32 {
      Checks.checkNotNull(value)
      val slice = value.slice(offset, SIZE)
      if (slice is Bytes32) {
        return slice
      }
      return DelegatingBytes32(slice)
    }

    /** Left pad a [Bytes] value with a fill byte to create a [Bytes32]. */
    @JvmStatic
    fun leftPad(value: Bytes, fill: Byte): Bytes32 {
      Checks.checkNotNull(value)
      if (value is Bytes32) {
        return value
      }
      Checks.checkArgument(value.size() <= SIZE, "Expected at most %s bytes but got %s", SIZE, value.size())
      val result = MutableBytes32.create()
      result.fill(fill)
      value.copyTo(result, SIZE - value.size())
      return result
    }

    /** Left pad a [Bytes] value with zero bytes to create a [Bytes32]. */
    @JvmStatic
    fun leftPad(value: Bytes): Bytes32 {
      Checks.checkNotNull(value)
      if (value is Bytes32) {
        return value
      }
      Checks.checkArgument(value.size() <= SIZE, "Expected at most %s bytes but got %s", SIZE, value.size())
      val result = MutableBytes32.create()
      value.copyTo(result, SIZE - value.size())
      return result
    }

    /** Right pad a [Bytes] value with zero bytes to create a [Bytes32]. */
    @JvmStatic
    fun rightPad(value: Bytes): Bytes32 {
      Checks.checkNotNull(value)
      if (value is Bytes32) {
        return value
      }
      Checks.checkArgument(value.size() <= SIZE, "Expected at most %s bytes but got %s", SIZE, value.size())
      val result = MutableBytes32.create()
      value.copyTo(result, 0)
      return result
    }

    /** Parse a hexadecimal string into a [Bytes32]. */
    @JvmStatic
    fun fromHexStringLenient(str: CharSequence): Bytes32 {
      Checks.checkNotNull(str)
      return wrap(BytesValues.fromRawHexString(str, SIZE, true))
    }

    /** Parse a hexadecimal string into a [Bytes32]. */
    @JvmStatic
    fun fromHexString(str: CharSequence): Bytes32 {
      Checks.checkNotNull(str)
      return wrap(BytesValues.fromRawHexString(str, SIZE, false))
    }

    /** Generate random bytes. */
    @JvmStatic
    fun random(): Bytes32 = random(SecureRandom())

    /** Generate random bytes. */
    @JvmStatic
    fun random(generator: Random): Bytes32 {
      val array = ByteArray(32)
      generator.nextBytes(array)
      return wrap(array)
    }

    /** Parse a hexadecimal string into a [Bytes32]. */
    @JvmStatic
    fun fromHexStringStrict(str: CharSequence): Bytes32 {
      Checks.checkNotNull(str)
      return wrap(BytesValues.fromRawHexString(str, -1, false))
    }
  }

  override fun size(): Int = SIZE

  /** Return a bit-wise AND of these bytes and the supplied bytes. */
  fun and(other: Bytes32): Bytes32 = and(other, MutableBytes32.create())

  /** Return a bit-wise OR of these bytes and the supplied bytes. */
  fun or(other: Bytes32): Bytes32 = or(other, MutableBytes32.create())

  /** Return a bit-wise XOR of these bytes and the supplied bytes. */
  fun xor(other: Bytes32): Bytes32 = xor(other, MutableBytes32.create())

  override fun not(): Bytes32 = not(MutableBytes32.create())

  override fun shiftRight(distance: Int): Bytes32 = shiftRight(distance, MutableBytes32.create())

  override fun shiftLeft(distance: Int): Bytes32 = shiftLeft(distance, MutableBytes32.create())

  override fun copy(): Bytes32

  override fun mutableCopy(): MutableBytes32
}
