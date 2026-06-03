// Copyright The Tuweni Authors
// SPDX-License-Identifier: Apache-2.0
package org.apache.tuweni.units.bigints

import org.apache.tuweni.bytes.Bytes
import java.math.BigInteger

/**
 * Represents a 32-bit (8 bytes) unsigned integer value.
 *
 * A [UInt32Value] is an unsigned integer value whose value can range between 0 and 2^32-1.
 *
 * This interface defines operations for value types with a 32-bit precision range. The methods
 * provided by this interface take parameters of the same type (and also `long`. This provides
 * type safety by ensuring calculations cannot mix different `UInt32Value` types.
 *
 * Where only a pure numerical 32-bit value is required, [UInt32] should be used.
 *
 * It is strongly advised to extend [BaseUInt32Value] rather than implementing this
 * interface directly. Doing so provides type safety in that quantities of different units cannot be
 * mixed accidentally.
 *
 * @param T The concrete type of the value.
 */
interface UInt32Value<T : UInt32Value<T>> : Comparable<T> {

  /** Returns true is this is 0. */
  fun isZero(): Boolean = toBytes().isZero()

  /** Returns a value that is `(this + value)`. */
  fun add(value: T): T

  /**
   * Returns a value that is `(this + value)`.
   * @throws ArithmeticException if the result of the addition overflows
   */
  fun addExact(value: T): T {
    val result = add(value)
    if (compareTo(result) > 0) {
      throw ArithmeticException("UInt32 overflow")
    }
    return result
  }

  /** Returns a value that is `(this + value)`. */
  fun add(value: Int): T

  /**
   * Returns a value that is `(this + value)`.
   * @throws ArithmeticException if the result of the addition overflows
   */
  fun addExact(value: Int): T {
    val result = add(value)
    if ((value > 0 && compareTo(result) > 0) || (value < 0 && compareTo(result) < 0)) {
      throw ArithmeticException("UInt32 overflow")
    }
    return result
  }

  /**
   * Returns a value equivalent to `((this + value) mod modulus)`.
   * @throws ArithmeticException `modulus` == 0.
   */
  fun addMod(value: T, modulus: UInt32): T

  /**
   * Returns a value equivalent to `((this + value) mod modulus)`.
   * @throws ArithmeticException `modulus` == 0.
   */
  fun addMod(value: Long, modulus: UInt32): T

  /**
   * Returns a value equivalent to `((this + value) mod modulus)`.
   * @throws ArithmeticException `modulus` <= 0.
   */
  fun addMod(value: Long, modulus: Long): T

  /** Returns a value that is `(this - value)`. */
  fun subtract(value: T): T

  /**
   * Returns a value that is `(this - value)`.
   * @throws ArithmeticException if the result of the subtraction overflows
   */
  fun subtractExact(value: T): T {
    val result = subtract(value)
    if (compareTo(result) < 0) {
      throw ArithmeticException("UInt32 overflow")
    }
    return result
  }

  /** Returns a value that is `(this - value)`. */
  fun subtract(value: Int): T

  /**
   * Returns a value that is `(this - value)`.
   * @throws ArithmeticException if the result of the subtraction overflows
   */
  fun subtractExact(value: Int): T {
    val result = subtract(value)
    if ((value > 0 && compareTo(result) < 0) || (value < 0 && compareTo(result) > 0)) {
      throw ArithmeticException("UInt32 overflow")
    }
    return result
  }

  /** Returns a value that is `(this * value)`. */
  fun multiply(value: T): T

  /**
   * Returns a value that is `(this * value)`.
   * @throws ArithmeticException `value` < 0.
   */
  fun multiply(value: Int): T

  /**
   * Returns a value that is `((this * value) mod modulus)`.
   * @throws ArithmeticException `value` < 0 or `modulus` == 0.
   */
  fun multiplyMod(value: T, modulus: UInt32): T

  /**
   * Returns a value that is `((this * value) mod modulus)`.
   * @throws ArithmeticException `value` < 0 or `modulus` == 0.
   */
  fun multiplyMod(value: Int, modulus: UInt32): T

  /**
   * Returns a value that is `((this * value) mod modulus)`.
   * @throws ArithmeticException `value` < 0 or `modulus` <= 0.
   */
  fun multiplyMod(value: Int, modulus: Int): T

  /**
   * Returns a value that is `(this / value)`.
   * @throws ArithmeticException `value` == 0.
   */
  fun divide(value: T): T

  /**
   * Returns a value that is `(this / value)`.
   * @throws ArithmeticException `value` <= 0.
   */
  fun divide(value: Int): T

  /** Returns a value that is `(this^exponent mod 2^32)`. */
  fun pow(exponent: UInt32): T

  /** Returns a value that is `(this^exponent mod 2^32)`. */
  fun pow(exponent: Long): T

  /**
   * Returns a value that is `(this mod modulus)`.
   * @throws ArithmeticException `modulus` == 0.
   */
  fun mod(modulus: UInt32): T

  /**
   * Returns a value that is `(this mod modulus)`.
   * @throws ArithmeticException `modulus` <= 0.
   */
  fun mod(modulus: Int): T

  /** Returns true if this value fits an int. */
  fun fitsInt(): Boolean = !UInt32.MAX_VALUE.equals(this)

  /**
   * Returns this value as an int.
   * @throws ArithmeticException If the value does not fit an `int`.
   */
  fun intValue(): Int = toBigInteger().intValueExact()

  /** Returns true if this value fits a long. */
  fun fitsLong(): Boolean = true

  /**
   * Returns this value as a long.
   * @throws ArithmeticException If the value does not fit a `long`.
   */
  fun toLong(): Long = toBigInteger().longValueExact()

  /** Provides this value as a BigInteger. */
  fun toBigInteger(): BigInteger = toBytes().toUnsignedBigInteger()

  /** This value represented as an hexadecimal string. */
  fun toHexString(): String = toBytes().toHexString()

  /** Returns this value represented as a minimal hexadecimal string (without any leading zero). */
  fun toShortHexString(): String = toBytes().toShortHexString()

  /** Convert this value to a [UInt32]. */
  fun toUInt32(): UInt32

  /** Provides the value as bytes. */
  fun toBytes(): Bytes

  /** Provides the value as bytes without any leading zero bytes. */
  fun toMinimalBytes(): Bytes

  /** Provides the number of zero bits preceding the highest-order ("leftmost") one-bit. */
  fun numberOfLeadingZeros(): Int = toBytes().numberOfLeadingZeros()

  /** Provides the number of bits following and including the highest-order ("leftmost") one-bit. */
  fun bitLength(): Int = toBytes().bitLength()

  /** Returns the decimal representation of this value as a String. */
  fun toDecimalString(): String = toBigInteger().toString(10)
}
