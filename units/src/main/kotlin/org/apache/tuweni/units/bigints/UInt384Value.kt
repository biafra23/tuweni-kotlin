// Copyright The Tuweni Authors
// SPDX-License-Identifier: Apache-2.0
package org.apache.tuweni.units.bigints

import org.apache.tuweni.bytes.Bytes
import org.apache.tuweni.bytes.Bytes48
import java.math.BigInteger

/**
 * Represents a 384-bit (48 bytes) unsigned integer value.
 *
 * @param T The concrete type of the value.
 */
interface UInt384Value<T : UInt384Value<T>> : Comparable<T> {

  fun isZero(): Boolean = toBytes().isZero()

  fun add(value: T): T

  fun addExact(value: T): T {
    val result = add(value)
    if (compareTo(result) > 0) {
      throw ArithmeticException("UInt384 overflow")
    }
    return result
  }

  fun add(value: Long): T

  fun addExact(value: Long): T {
    val result = add(value)
    if ((value > 0 && compareTo(result) > 0) || (value < 0 && compareTo(result) < 0)) {
      throw ArithmeticException("UInt384 overflow")
    }
    return result
  }

  fun addMod(value: T, modulus: UInt384): T

  fun addMod(value: Long, modulus: UInt384): T

  fun addMod(value: Long, modulus: Long): T

  fun subtract(value: T): T

  fun subtractExact(value: T): T {
    val result = subtract(value)
    if (compareTo(result) < 0) {
      throw ArithmeticException("UInt384 overflow")
    }
    return result
  }

  fun subtract(value: Long): T

  fun subtractExact(value: Long): T {
    val result = subtract(value)
    if ((value > 0 && compareTo(result) < 0) || (value < 0 && compareTo(result) > 0)) {
      throw ArithmeticException("UInt384 overflow")
    }
    return result
  }

  fun multiply(value: T): T

  fun multiply(value: Long): T

  fun multiplyMod(value: T, modulus: UInt384): T

  fun multiplyMod(value: Long, modulus: UInt384): T

  fun multiplyMod(value: Long, modulus: Long): T

  fun divide(value: T): T

  fun divide(value: Long): T

  fun pow(exponent: UInt384): T

  fun pow(exponent: Long): T

  fun mod(modulus: UInt384): T

  fun mod(modulus: Long): T

  fun fitsInt(): Boolean {
    val bytes = toBytes()
    for (i in 0 until Bytes48.SIZE - 4) {
      if (bytes.get(i).toInt() != 0) return false
    }
    return bytes.get(Bytes48.SIZE - 4) >= 0
  }

  fun intValue(): Int {
    if (!fitsInt()) {
      throw ArithmeticException("Value does not fit a 4 byte int")
    }
    return toBytes().getInt(Bytes48.SIZE - 4)
  }

  fun fitsLong(): Boolean {
    for (i in 0 until Bytes48.SIZE - 8) {
      if (toBytes().get(i).toInt() != 0) return false
    }
    return toBytes().get(Bytes48.SIZE - 8) >= 0
  }

  fun toLong(): Long {
    if (!fitsLong()) {
      throw ArithmeticException("Value does not fit a 8 byte long")
    }
    return toBytes().getLong(Bytes48.SIZE - 8)
  }

  fun toBigInteger(): BigInteger = toBytes().toUnsignedBigInteger()

  fun toHexString(): String = toBytes().toHexString()

  fun toShortHexString(): String = toBytes().toShortHexString()

  fun toUInt384(): UInt384

  fun toBytes(): Bytes48

  fun toMinimalBytes(): Bytes

  fun numberOfLeadingZeros(): Int = toBytes().numberOfLeadingZeros()

  fun bitLength(): Int = toBytes().bitLength()

  fun toDecimalString(): String = toBigInteger().toString(10)
}
