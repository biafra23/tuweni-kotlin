// Copyright The Tuweni Authors
// SPDX-License-Identifier: Apache-2.0
package org.apache.tuweni.units.bigints

import org.apache.tuweni.bytes.Bytes
import java.math.BigInteger
import java.util.function.Function

/**
 * Base class for [UInt32Value].
 *
 * @param T The concrete type of the value.
 */
abstract class BaseUInt32Value<T : UInt32Value<T>> : UInt32Value<T> {

  private val value: UInt32
  private val ctor: Function<UInt32, T>

  protected constructor(value: UInt32, ctor: Function<UInt32, T>) {
    this.value = value
    this.ctor = ctor
  }

  protected constructor(value: Int, ctor: Function<UInt32, T>) {
    this.value = UInt32.valueOf(value)
    this.ctor = ctor
  }

  protected constructor(value: BigInteger, ctor: Function<UInt32, T>) {
    this.value = UInt32.valueOf(value)
    this.ctor = ctor
  }

  /**
   * Return a copy of this value, or itself if immutable.
   */
  protected open fun copy(): T = ctor.apply(value)

  /**
   * Return the zero value for this type.
   */
  protected open fun zero(): T = ctor.apply(UInt32.ZERO)

  override fun add(value: T): T = add(value.toUInt32())

  /** Returns a value that is `(this + value)`. */
  open fun add(value: UInt32): T {
    if (value.isZero()) {
      return copy()
    }
    return ctor.apply(this.value.add(value))
  }

  override fun add(value: Int): T {
    if (value == 0) {
      return copy()
    }
    return ctor.apply(this.value.add(value))
  }

  override fun addMod(value: T, modulus: UInt32): T = addMod(value.toUInt32(), modulus)

  open fun addMod(value: UInt32, modulus: UInt32): T = ctor.apply(this.value.addMod(value, modulus))

  override fun addMod(value: Long, modulus: UInt32): T = ctor.apply(this.value.addMod(value, modulus))

  override fun addMod(value: Long, modulus: Long): T = ctor.apply(this.value.addMod(value, modulus))

  override fun subtract(value: T): T = subtract(value.toUInt32())

  /** Returns a value that is `(this - value)`. */
  open fun subtract(value: UInt32): T {
    if (value.isZero()) {
      return copy()
    }
    return ctor.apply(this.value.subtract(value))
  }

  override fun subtract(value: Int): T {
    if (value == 0) {
      return copy()
    }
    return ctor.apply(this.value.subtract(value))
  }

  override fun multiply(value: T): T = multiply(value.toUInt32())

  /** Returns a value that is `(this * value)`. */
  open fun multiply(value: UInt32): T {
    if (isZero() || value.isZero()) {
      return zero()
    }
    if (value == UInt32.ONE) {
      return copy()
    }
    return ctor.apply(this.value.multiply(value))
  }

  override fun multiply(value: Int): T {
    if (value == 0 || isZero()) {
      return zero()
    }
    if (value == 1) {
      return copy()
    }
    return ctor.apply(this.value.multiply(value))
  }

  override fun multiplyMod(value: T, modulus: UInt32): T = multiplyMod(value.toUInt32(), modulus)

  open fun multiplyMod(value: UInt32, modulus: UInt32): T =
    ctor.apply(this.value.multiplyMod(value, modulus))

  override fun multiplyMod(value: Int, modulus: UInt32): T =
    ctor.apply(this.value.multiplyMod(value, modulus))

  override fun multiplyMod(value: Int, modulus: Int): T =
    ctor.apply(this.value.multiplyMod(value, modulus))

  override fun divide(value: T): T = divide(value.toUInt32())

  /** Returns a value that is `(this / value)`. */
  open fun divide(value: UInt32): T = ctor.apply(this.value.divide(value))

  override fun divide(value: Int): T = ctor.apply(this.value.divide(value))

  override fun pow(exponent: UInt32): T = ctor.apply(this.value.pow(exponent))

  override fun pow(exponent: Long): T = ctor.apply(this.value.pow(exponent))

  override fun mod(modulus: UInt32): T = ctor.apply(this.value.mod(modulus))

  override fun mod(modulus: Int): T = ctor.apply(this.value.mod(modulus))

  override fun compareTo(other: T): Int = compareTo(other.toUInt32())

  /** Compare two [UInt32] values. */
  open fun compareTo(other: UInt32): Int = this.value.compareTo(other)

  override fun equals(other: Any?): Boolean {
    if (other === this) {
      return true
    }
    if (other !is UInt32Value<*>) {
      return false
    }
    return this.value == other.toUInt32()
  }

  override fun hashCode(): Int = value.hashCode()

  override fun toString(): String = value.toString()

  override fun toUInt32(): UInt32 = value

  override fun toBytes(): Bytes = value.toBytes()

  override fun toMinimalBytes(): Bytes = value.toMinimalBytes()
}
