// Copyright The Tuweni Authors
// SPDX-License-Identifier: Apache-2.0
package org.apache.tuweni.units.bigints

import org.apache.tuweni.bytes.Bytes
import org.apache.tuweni.bytes.Bytes32
import java.math.BigInteger
import java.nio.ByteOrder

/**
 * Represents a 256-bit (32 bytes) unsigned integer value.
 *
 * @param T The concrete type of the value.
 */
interface UInt256Value<T : UInt256Value<T>> : Bytes32 {

  fun add(value: T): T

  fun plus(value: T): T = add(value)

  fun plus(value: Long): T = add(value)

  fun addExact(value: T): T {
    val result = add(value)
    if (compareTo(result) > 0) {
      throw ArithmeticException("UInt256 overflow")
    }
    return result
  }

  fun addSafe(value: T): T {
    val result = add(value)
    if (compareTo(result) > 0) {
      return max()
    }
    return result
  }

  fun add(value: Long): T

  fun addExact(value: Long): T {
    val result = add(value)
    if ((value > 0 && compareTo(result) > 0) || (value < 0 && compareTo(result) < 0)) {
      throw ArithmeticException("UInt256 overflow")
    }
    return result
  }

  fun addSafe(value: Long): T {
    val result = add(value)
    if ((value > 0 && compareTo(result) > 0) || (value < 0 && compareTo(result) < 0)) {
      return max()
    }
    return result
  }

  fun addMod(value: T, modulus: UInt256): T

  fun addMod(value: Long, modulus: UInt256): T

  fun addMod(value: Long, modulus: Long): T

  fun subtract(value: T): T

  fun subtractExact(value: T): T {
    val result = subtract(value)
    if (compareTo(result) < 0) {
      throw ArithmeticException("UInt256 overflow")
    }
    return result
  }

  fun subtract(value: Long): T

  fun subtractExact(value: Long): T {
    val result = subtract(value)
    if ((value > 0 && compareTo(result) < 0) || (value < 0 && compareTo(result) > 0)) {
      throw ArithmeticException("UInt256 overflow")
    }
    return result
  }

  /** Return the max value for this type. */
  fun max(): T

  fun multiply(value: T): T

  fun multiply(value: Long): T

  fun multiplyMod(value: T, modulus: UInt256): T

  fun multiplyMod(value: Long, modulus: UInt256): T

  fun multiplyMod(value: Long, modulus: Long): T

  fun divide(value: T): T

  fun divide(value: Long): T

  fun divideCeil(value: T): T

  fun divideCeil(value: Long): T

  fun pow(exponent: UInt256): T

  fun pow(exponent: Long): T

  fun mod(modulus: UInt256): T

  fun mod(modulus: Long): T

  fun mod0(modulus: UInt256): T

  fun mod0(modulus: Long): T

  fun fitsInt(): Boolean = fitsInt(ByteOrder.BIG_ENDIAN)

  fun fitsInt(order: ByteOrder): Boolean {
    return if (order == ByteOrder.BIG_ENDIAN) {
      // Ints are 4 bytes, so anything but the 4 last bytes must be zeroes
      for (i in 0 until Bytes32.SIZE - 4) {
        if (get(i).toInt() != 0) return false
      }
      // Lastly, the left-most byte of the int must not start with a 1.
      get(Bytes32.SIZE - 4) >= 0
    } else {
      // Ints are 4 bytes, so only the 4 first bytes must not be zeroes
      for (i in 4 until Bytes32.SIZE - 4) {
        if (get(i).toInt() != 0) return false
      }
      // Lastly, the right-most byte of the int must not start with a 1.
      get(3) >= 0
    }
  }

  fun intValue(): Int {
    if (!fitsInt()) {
      throw ArithmeticException("Value does not fit a 4 byte int")
    }
    return getInt(Bytes32.SIZE - 4)
  }

  override fun toInt(order: ByteOrder): Int {
    if (!fitsInt(order)) {
      throw ArithmeticException("Value does not fit a 4 byte int")
    }
    return if (order == ByteOrder.BIG_ENDIAN) {
      getInt(Bytes32.SIZE - 4, order)
    } else {
      getInt(0, order)
    }
  }

  override fun toLong(order: ByteOrder): Long {
    if (!fitsLong(order)) {
      throw ArithmeticException("Value does not fit a 8 byte long")
    }
    return if (order == ByteOrder.BIG_ENDIAN) {
      getLong(Bytes32.SIZE - 8, order)
    } else {
      getLong(0, order)
    }
  }

  fun fitsLong(): Boolean = fitsLong(ByteOrder.BIG_ENDIAN)

  fun fitsLong(order: ByteOrder): Boolean {
    return if (order == ByteOrder.BIG_ENDIAN) {
      // Longs are 8 bytes, so anything but the 8 last bytes must be zeroes
      for (i in 0 until Bytes32.SIZE - 8) {
        if (get(i).toInt() != 0) return false
      }
      // Lastly, the left-most byte of the long must not start with a 1.
      get(Bytes32.SIZE - 8) >= 0
    } else {
      // Longs are 8 bytes, so only the 8 first bytes may not be zeroes
      for (i in 8 until Bytes32.SIZE) {
        if (get(i).toInt() != 0) return false
      }
      get(7) >= 0
    }
  }

  fun toUInt256(): UInt256

  fun toBytes(): Bytes32

  fun toMinimalBytes(): Bytes

  fun greaterThan(other: UInt256Value<T>): Boolean = compareTo(other) > 0

  fun greaterOrEqualThan(other: UInt256Value<T>): Boolean = compareTo(other) >= 0

  fun lessThan(other: UInt256Value<T>): Boolean = compareTo(other) < 0

  fun lessOrEqualThan(other: UInt256Value<T>): Boolean = compareTo(other) <= 0

  fun toDecimalString(): String = toBigInteger().toString(10)

  fun toSignedBigInteger(): BigInteger = toSignedBigInteger(ByteOrder.BIG_ENDIAN)

  fun toSignedBigInteger(order: ByteOrder): BigInteger {
    if (size() == 0) {
      return BigInteger.ZERO
    }
    return BigInteger(if (order == ByteOrder.BIG_ENDIAN) toArrayUnsafe() else reverse().toArrayUnsafe())
  }

  override fun toBigInteger(): BigInteger = toUnsignedBigInteger()

  override fun toBigInteger(order: ByteOrder): BigInteger = toUnsignedBigInteger(order)
}
