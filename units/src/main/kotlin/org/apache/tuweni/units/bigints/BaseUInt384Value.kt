// Copyright The Tuweni Authors
// SPDX-License-Identifier: Apache-2.0
package org.apache.tuweni.units.bigints

import org.apache.tuweni.bytes.Bytes
import org.apache.tuweni.bytes.Bytes48
import java.math.BigInteger
import java.util.function.Function

/**
 * Base class for [UInt384Value].
 *
 * @param T The concrete type of the value.
 */
abstract class BaseUInt384Value<T : UInt384Value<T>> : UInt384Value<T> {

  private val value: UInt384
  private val ctor: Function<UInt384, T>

  protected constructor(value: UInt384, ctor: Function<UInt384, T>) {
    this.value = value
    this.ctor = ctor
  }

  protected constructor(value: Long, ctor: Function<UInt384, T>) {
    this.value = UInt384.valueOf(value)
    this.ctor = ctor
  }

  protected constructor(value: BigInteger, ctor: Function<UInt384, T>) {
    this.value = UInt384.valueOf(value)
    this.ctor = ctor
  }

  protected open fun copy(): T = ctor.apply(value)

  protected open fun zero(): T = ctor.apply(UInt384.ZERO)

  override fun add(value: T): T = add(value.toUInt384())

  open fun add(value: UInt384): T {
    if (value.isZero()) {
      return copy()
    }
    return ctor.apply(this.value.add(value))
  }

  override fun add(value: Long): T {
    if (value == 0L) {
      return copy()
    }
    return ctor.apply(this.value.add(value))
  }

  override fun addMod(value: T, modulus: UInt384): T = addMod(value.toUInt384(), modulus)

  open fun addMod(value: UInt384, modulus: UInt384): T = ctor.apply(this.value.addMod(value, modulus))

  override fun addMod(value: Long, modulus: UInt384): T = ctor.apply(this.value.addMod(value, modulus))

  override fun addMod(value: Long, modulus: Long): T = ctor.apply(this.value.addMod(value, modulus))

  override fun subtract(value: T): T = subtract(value.toUInt384())

  open fun subtract(value: UInt384): T {
    if (value.isZero()) {
      return copy()
    }
    return ctor.apply(this.value.subtract(value))
  }

  override fun subtract(value: Long): T {
    if (value == 0L) {
      return copy()
    }
    return ctor.apply(this.value.subtract(value))
  }

  override fun multiply(value: T): T = multiply(value.toUInt384())

  open fun multiply(value: UInt384): T {
    if (isZero() || value.isZero()) {
      return zero()
    }
    if (value == UInt384.ONE) {
      return copy()
    }
    return ctor.apply(this.value.multiply(value))
  }

  override fun multiply(value: Long): T {
    if (value == 0L || isZero()) {
      return zero()
    }
    if (value == 1L) {
      return copy()
    }
    return ctor.apply(this.value.multiply(value))
  }

  override fun multiplyMod(value: T, modulus: UInt384): T = multiplyMod(value.toUInt384(), modulus)

  open fun multiplyMod(value: UInt384, modulus: UInt384): T =
    ctor.apply(this.value.multiplyMod(value, modulus))

  override fun multiplyMod(value: Long, modulus: UInt384): T =
    ctor.apply(this.value.multiplyMod(value, modulus))

  override fun multiplyMod(value: Long, modulus: Long): T =
    ctor.apply(this.value.multiplyMod(value, modulus))

  override fun divide(value: T): T = divide(value.toUInt384())

  open fun divide(value: UInt384): T = ctor.apply(this.value.divide(value))

  override fun divide(value: Long): T = ctor.apply(this.value.divide(value))

  override fun pow(exponent: UInt384): T = ctor.apply(this.value.pow(exponent))

  override fun pow(exponent: Long): T = ctor.apply(this.value.pow(exponent))

  override fun mod(modulus: UInt384): T = ctor.apply(this.value.mod(modulus))

  override fun mod(modulus: Long): T = ctor.apply(this.value.mod(modulus))

  override fun compareTo(other: T): Int = compareTo(other.toUInt384())

  open fun compareTo(other: UInt384): Int = this.value.compareTo(other)

  override fun equals(other: Any?): Boolean {
    if (other === this) {
      return true
    }
    if (other !is UInt384Value<*>) {
      return false
    }
    return this.value == other.toUInt384()
  }

  override fun hashCode(): Int = value.hashCode()

  override fun toString(): String = value.toString()

  override fun toUInt384(): UInt384 = value

  override fun toBytes(): Bytes48 = value.toBytes()

  override fun toMinimalBytes(): Bytes = value.toMinimalBytes()
}
