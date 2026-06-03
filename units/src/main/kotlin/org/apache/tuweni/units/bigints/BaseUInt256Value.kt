// Copyright The Tuweni Authors
// SPDX-License-Identifier: Apache-2.0
package org.apache.tuweni.units.bigints

import org.apache.tuweni.bytes.Bytes
import org.apache.tuweni.bytes.Bytes32
import org.apache.tuweni.bytes.MutableBytes32
import java.math.BigInteger
import java.nio.ByteOrder
import java.util.function.Function

/**
 * Base class for [UInt256Value].
 *
 * @param T The concrete type of the value.
 */
abstract class BaseUInt256Value<T : UInt256Value<T>> : UInt256Value<T> {

  private val value: UInt256
  private val ctor: Function<UInt256, T>

  protected constructor(value: UInt256, ctor: Function<UInt256, T>) {
    this.value = value
    this.ctor = ctor
  }

  protected constructor(value: Long, ctor: Function<UInt256, T>) {
    this.value = UInt256.valueOf(value)
    this.ctor = ctor
  }

  protected constructor(value: BigInteger, ctor: Function<UInt256, T>) {
    this.value = UInt256.valueOf(value)
    this.ctor = ctor
  }

  override fun copy(): T = ctor.apply(value)

  protected open fun zero(): T = ctor.apply(UInt256.ZERO)

  override fun max(): T = ctor.apply(UInt256.MAX_VALUE)

  override fun add(value: T): T = add(value.toUInt256())

  open fun add(value: UInt256): T {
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

  override fun addMod(value: T, modulus: UInt256): T = addMod(value.toUInt256(), modulus)

  open fun addMod(value: UInt256, modulus: UInt256): T = ctor.apply(this.value.addMod(value, modulus))

  override fun addMod(value: Long, modulus: UInt256): T = ctor.apply(this.value.addMod(value, modulus))

  override fun addMod(value: Long, modulus: Long): T = ctor.apply(this.value.addMod(value, modulus))

  override fun subtract(value: T): T = subtract(value.toUInt256())

  open fun subtract(value: UInt256): T {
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

  override fun multiply(value: T): T = multiply(value.toUInt256())

  open fun multiply(value: UInt256): T {
    if (isZero() || value.isZero()) {
      return zero()
    }
    if (value == UInt256.ONE) {
      return copy()
    }
    if (this.value == UInt256.ONE) {
      return ctor.apply(value)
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
    if (this.value == UInt256.ONE) {
      return ctor.apply(UInt256.valueOf(value))
    }
    return ctor.apply(this.value.multiply(value))
  }

  override fun multiplyMod(value: T, modulus: UInt256): T = multiplyMod(value.toUInt256(), modulus)

  open fun multiplyMod(value: UInt256, modulus: UInt256): T =
    ctor.apply(this.value.multiplyMod(value, modulus))

  override fun multiplyMod(value: Long, modulus: UInt256): T =
    ctor.apply(this.value.multiplyMod(value, modulus))

  override fun multiplyMod(value: Long, modulus: Long): T =
    ctor.apply(this.value.multiplyMod(value, modulus))

  override fun divide(value: T): T = divide(value.toUInt256())

  open fun divide(value: UInt256): T = ctor.apply(this.value.divide(value))

  override fun divide(value: Long): T = ctor.apply(this.value.divide(value))

  override fun divideCeil(value: T): T = divideCeil(value.toUInt256())

  open fun divideCeil(value: UInt256): T = ctor.apply(this.value.divideCeil(value))

  override fun divideCeil(value: Long): T = ctor.apply(this.value.divideCeil(value))

  override fun pow(exponent: UInt256): T = ctor.apply(this.value.pow(exponent))

  override fun pow(exponent: Long): T = ctor.apply(this.value.pow(exponent))

  override fun mod(modulus: UInt256): T = ctor.apply(this.value.mod(modulus))

  override fun mod(modulus: Long): T = ctor.apply(this.value.mod(modulus))

  override fun mod0(modulus: UInt256): T = ctor.apply(this.value.mod0(modulus))

  override fun mod0(modulus: Long): T = ctor.apply(this.value.mod0(modulus))

  /** Compare two [UInt256] values. */
  open fun compareTo(other: UInt256): Int = this.value.compareTo(other)

  override fun equals(other: Any?): Boolean = this.value == other

  override fun hashCode(): Int = value.hashCode()

  override fun toString(): String = value.toString()

  override fun toUInt256(): UInt256 = value

  override fun toBytes(): Bytes32 = value

  override fun toMinimalBytes(): Bytes = value.toMinimalBytes()

  override fun get(i: Int): Byte = value.get(i)

  override fun slice(i: Int, length: Int): Bytes = value.slice(i, length)

  override fun mutableCopy(): MutableBytes32 = MutableBytes32.wrap(value.toArrayUnsafe())

  override fun toLong(order: ByteOrder): Long = value.toLong(order)
}
