// Copyright The Tuweni Authors
// SPDX-License-Identifier: Apache-2.0
package org.apache.tuweni.units.bigints

import org.apache.tuweni.bytes.Bytes
import java.math.BigInteger

/**
 * Represents a 64-bit (8 bytes) unsigned integer value.
 *
 * @param T The concrete type of the value.
 */
interface UInt64Value<T : UInt64Value<T>> : Comparable<T> {

  /** Returns true if this is 0. */
  fun isZero(): Boolean = toBytes().isZero()

  /** Returns a value that is `(this + value)`. */
  fun add(value: T): T

  fun addExact(value: T): T {
    val result = add(value)
    if (compareTo(result) > 0) {
      throw ArithmeticException("UInt64 overflow")
    }
    return result
  }

  fun add(value: Long): T

  fun addExact(value: Long): T {
    val result = add(value)
    if ((value > 0 && compareTo(result) > 0) || (value < 0 && compareTo(result) < 0)) {
      throw ArithmeticException("UInt64 overflow")
    }
    return result
  }

  fun addMod(value: T, modulus: UInt64): T

  fun addMod(value: Long, modulus: UInt64): T

  fun addMod(value: Long, modulus: Long): T

  fun subtract(value: T): T

  fun subtractExact(value: T): T {
    val result = subtract(value)
    if (compareTo(result) < 0) {
      throw ArithmeticException("UInt64 overflow")
    }
    return result
  }

  fun subtract(value: Long): T

  fun subtractExact(value: Long): T {
    val result = subtract(value)
    if ((value > 0 && compareTo(result) < 0) || (value < 0 && compareTo(result) > 0)) {
      throw ArithmeticException("UInt64 overflow")
    }
    return result
  }

  fun multiply(value: T): T

  fun multiply(value: Long): T

  fun multiplyMod(value: T, modulus: UInt64): T

  fun multiplyMod(value: Long, modulus: UInt64): T

  fun multiplyMod(value: Long, modulus: Long): T

  fun divide(value: T): T

  fun divide(value: Long): T

  fun pow(exponent: UInt64): T

  fun pow(exponent: Long): T

  fun mod(modulus: UInt64): T

  fun mod(modulus: Long): T

  fun fitsInt(): Boolean {
    // Ints are 4 bytes, so anything but the 4 last bytes must be zeroes
    val bytes = toBytes()
    for (i in 0 until 8 - 4) {
      if (bytes.get(i).toInt() != 0) return false
    }
    // Lastly, the left-most byte of the int must not start with a 1.
    return bytes.get(4) >= 0
  }

  fun intValue(): Int {
    if (!fitsInt()) {
      throw ArithmeticException("Value does not fit a 4 byte int")
    }
    return toBytes().getInt(4)
  }

  fun fitsLong(): Boolean = true

  fun toLong(): Long {
    if (!fitsLong()) {
      throw ArithmeticException("Value does not fit a 8 byte long")
    }
    return toBytes().getLong(0)
  }

  fun toBigInteger(): BigInteger = toBytes().toUnsignedBigInteger()

  fun toHexString(): String = toBytes().toHexString()

  fun toShortHexString(): String = toBytes().toShortHexString()

  fun toUInt64(): UInt64

  fun toBytes(): Bytes

  fun toMinimalBytes(): Bytes

  fun numberOfLeadingZeros(): Int = toBytes().numberOfLeadingZeros()

  fun bitLength(): Int = toBytes().bitLength()

  fun toDecimalString(): String = toBigInteger().toString(10)
}
