// Copyright The Tuweni Authors
// SPDX-License-Identifier: Apache-2.0
package org.apache.tuweni.units.bigints

import org.apache.tuweni.bytes.Bytes
import org.apache.tuweni.bytes.MutableBytes
import java.math.BigInteger

/**
 * An unsigned 64-bit precision number.
 *
 * This is a raw [UInt64Value] - a 64-bit precision unsigned number of no particular unit.
 */
class UInt64 private constructor(private val value: Long) : UInt64Value<UInt64> {

  companion object {
    private const val MAX_CONSTANT: Int = 64
    private val CONSTANTS: Array<UInt64?> = arrayOfNulls(MAX_CONSTANT + 1)

    init {
      CONSTANTS[0] = UInt64(0)
      for (i in 1..MAX_CONSTANT) {
        CONSTANTS[i] = UInt64(i.toLong())
      }
    }

    /** The minimum value of a UInt64 */
    @JvmField
    val MIN_VALUE: UInt64 = valueOf(0)

    /** The maximum value of a UInt64 */
    @JvmField
    val MAX_VALUE: UInt64 = UInt64(0L.inv())

    /** The value 0 */
    @JvmField
    val ZERO: UInt64 = valueOf(0)

    /** The value 1 */
    @JvmField
    val ONE: UInt64 = valueOf(1)

    private val P_2_64: BigInteger = BigInteger.valueOf(2).pow(64)

    @JvmStatic
    fun valueOf(value: Long): UInt64 {
      require(value >= 0) { "Argument must be positive" }
      return create(value)
    }

    @JvmStatic
    fun random(): UInt64 = fromBytes(Bytes.random(8))

    @JvmStatic
    fun valueOf(value: BigInteger): UInt64 {
      require(value.signum() >= 0) { "Argument must be positive" }
      require(value.bitLength() <= 64) { "Argument is too large to represent a UInt64" }
      return create(value.toLong())
    }

    @JvmStatic
    fun fromBytes(bytes: Bytes): UInt64 {
      require(bytes.size() <= 8) { "Argument is greater than 8 bytes" }
      return create(bytes.toLong())
    }

    @JvmStatic
    fun fromHexString(str: String): UInt64 = fromBytes(Bytes.fromHexStringLenient(str))

    private fun create(value: Long): UInt64 {
      if (value in 0..MAX_CONSTANT.toLong()) {
        return CONSTANTS[value.toInt()]!!
      }
      return UInt64(value)
    }

    private fun isPowerOf2(n: Long): Boolean {
      assert(n > 0)
      return (n and (n - 1)) == 0L
    }

    private fun log2(v: Long): Int {
      assert(v > 0)
      return 63 - java.lang.Long.numberOfLeadingZeros(v)
    }
  }

  override fun isZero(): Boolean = this.value == 0L

  override fun add(value: UInt64): UInt64 {
    if (value.value == 0L) {
      return this
    }
    if (this.value == 0L) {
      return value
    }
    return create(this.value + value.value)
  }

  override fun add(value: Long): UInt64 {
    if (value == 0L) {
      return this
    }
    return create(this.value + value)
  }

  override fun addMod(value: UInt64, modulus: UInt64): UInt64 {
    if (modulus.isZero()) {
      throw ArithmeticException("addMod with zero modulus")
    }
    return create(toBigInteger().add(value.toBigInteger()).mod(modulus.toBigInteger()).toLong())
  }

  override fun addMod(value: Long, modulus: UInt64): UInt64 {
    if (modulus.isZero()) {
      throw ArithmeticException("addMod with zero modulus")
    }
    return create(
      toBigInteger().add(BigInteger.valueOf(value)).mod(modulus.toBigInteger()).toLong(),
    )
  }

  override fun addMod(value: Long, modulus: Long): UInt64 {
    if (modulus == 0L) {
      throw ArithmeticException("addMod with zero modulus")
    }
    if (modulus < 0) {
      throw ArithmeticException("addMod unsigned with negative modulus")
    }
    return create(
      toBigInteger().add(BigInteger.valueOf(value)).mod(BigInteger.valueOf(modulus)).toLong(),
    )
  }

  override fun subtract(value: UInt64): UInt64 {
    if (value.isZero()) {
      return this
    }
    return create(this.value - value.value)
  }

  override fun subtract(value: Long): UInt64 = add(-value)

  override fun multiply(value: UInt64): UInt64 {
    if (this.value == 0L || value.value == 0L) {
      return ZERO
    }
    if (value.value == 1L) {
      return this
    }
    return create(this.value * value.value)
  }

  override fun multiply(value: Long): UInt64 {
    if (value < 0) {
      throw ArithmeticException("multiply unsigned by negative")
    }
    if (value == 0L || this.value == 0L) {
      return ZERO
    }
    if (value == 1L) {
      return this
    }
    return create(this.value * value)
  }

  override fun multiplyMod(value: UInt64, modulus: UInt64): UInt64 {
    if (modulus.isZero()) {
      throw ArithmeticException("multiplyMod with zero modulus")
    }
    if (this.value == 0L || value.value == 0L) {
      return ZERO
    }
    if (value.value == 1L) {
      return mod(modulus)
    }
    return create(
      toBigInteger().multiply(value.toBigInteger()).mod(modulus.toBigInteger()).toLong(),
    )
  }

  override fun multiplyMod(value: Long, modulus: UInt64): UInt64 {
    if (modulus.isZero()) {
      throw ArithmeticException("multiplyMod with zero modulus")
    }
    if (value == 0L || this.value == 0L) {
      return ZERO
    }
    if (value == 1L) {
      return mod(modulus)
    }
    if (value < 0) {
      throw ArithmeticException("multiplyMod unsigned by negative")
    }
    return create(
      toBigInteger().multiply(BigInteger.valueOf(value)).mod(modulus.toBigInteger()).toLong(),
    )
  }

  override fun multiplyMod(value: Long, modulus: Long): UInt64 {
    if (modulus == 0L) {
      throw ArithmeticException("multiplyMod with zero modulus")
    }
    if (modulus < 0) {
      throw ArithmeticException("multiplyMod unsigned with negative modulus")
    }
    if (value == 0L || this.value == 0L) {
      return ZERO
    }
    if (value == 1L) {
      return mod(modulus)
    }
    if (value < 0) {
      throw ArithmeticException("multiplyMod unsigned by negative")
    }
    return create(
      toBigInteger()
        .multiply(BigInteger.valueOf(value))
        .mod(BigInteger.valueOf(modulus))
        .toLong(),
    )
  }

  override fun divide(value: UInt64): UInt64 {
    if (value.value == 0L) {
      throw ArithmeticException("divide by zero")
    }
    if (value.value == 1L) {
      return this
    }
    return create(toBigInteger().divide(value.toBigInteger()).toLong())
  }

  override fun divide(value: Long): UInt64 {
    if (value == 0L) {
      throw ArithmeticException("divide by zero")
    }
    if (value < 0) {
      throw ArithmeticException("divide unsigned by negative")
    }
    if (value == 1L) {
      return this
    }
    if (isPowerOf2(value)) {
      return shiftRight(log2(value))
    }
    return create(toBigInteger().divide(BigInteger.valueOf(value)).toLong())
  }

  override fun pow(exponent: UInt64): UInt64 =
    create(toBigInteger().modPow(exponent.toBigInteger(), P_2_64).toLong())

  override fun pow(exponent: Long): UInt64 =
    create(toBigInteger().modPow(BigInteger.valueOf(exponent), P_2_64).toLong())

  override fun mod(modulus: UInt64): UInt64 {
    if (modulus.isZero()) {
      throw ArithmeticException("mod by zero")
    }
    return create(toBigInteger().mod(modulus.toBigInteger()).toLong())
  }

  override fun mod(modulus: Long): UInt64 {
    if (modulus == 0L) {
      throw ArithmeticException("mod by zero")
    }
    if (modulus < 0) {
      throw ArithmeticException("mod by negative")
    }
    return create(this.value % modulus)
  }

  /** Return a bit-wise AND of this value and the supplied value. */
  fun and(value: UInt64): UInt64 {
    if (this.value == 0L || value.value == 0L) {
      return ZERO
    }
    return create(this.value and value.value)
  }

  /** Return a bit-wise AND of this value and the supplied bytes. */
  fun and(bytes: Bytes): UInt64 {
    require(bytes.size() <= 8) { "and with more than 8 bytes" }
    if (this.value == 0L) {
      return ZERO
    }
    val v = bytes.toLong()
    if (v == 0L) {
      return ZERO
    }
    return create(this.value and v)
  }

  /** Return a bit-wise OR of this value and the supplied value. */
  fun or(value: UInt64): UInt64 = create(this.value or value.value)

  /** Return a bit-wise OR of this value and the supplied bytes. */
  fun or(bytes: Bytes): UInt64 {
    require(bytes.size() <= 8) { "or with more than 8 bytes" }
    return create(this.value or bytes.toLong())
  }

  /** Return a bit-wise XOR of this value and the supplied value. */
  fun xor(value: UInt64): UInt64 = create(this.value xor value.value)

  /** Return a bit-wise XOR of this value and the supplied bytes. */
  fun xor(bytes: Bytes): UInt64 {
    require(bytes.size() <= 8) { "xor with more than 8 bytes" }
    return create(this.value xor bytes.toLong())
  }

  /** Return a bit-wise NOT of this value. */
  fun not(): UInt64 = create(this.value.inv())

  /** Shift all bits in this value to the right. */
  fun shiftRight(distance: Int): UInt64 {
    if (distance == 0) {
      return this
    }
    if (distance >= 64) {
      return ZERO
    }
    return create(this.value ushr distance)
  }

  /** Shift all bits in this value to the left. */
  fun shiftLeft(distance: Int): UInt64 {
    if (distance == 0) {
      return this
    }
    if (distance >= 64) {
      return ZERO
    }
    return create(this.value shl distance)
  }

  override fun equals(other: Any?): Boolean {
    if (other === this) {
      return true
    }
    if (other !is UInt64) {
      return false
    }
    return this.value == other.value
  }

  override fun hashCode(): Int = java.lang.Long.hashCode(this.value)

  override fun compareTo(other: UInt64): Int = java.lang.Long.compareUnsigned(this.value, other.value)

  override fun fitsInt(): Boolean = this.value in 0..Integer.MAX_VALUE.toLong()

  override fun intValue(): Int {
    if (!fitsInt()) {
      throw ArithmeticException("Value does not fit a 4 byte int")
    }
    return this.value.toInt()
  }

  override fun fitsLong(): Boolean = this.value >= 0

  override fun toLong(): Long {
    if (!fitsLong()) {
      throw ArithmeticException("Value does not fit a 8 byte long")
    }
    return this.value
  }

  override fun toString(): String = toBigInteger().toString()

  override fun toBigInteger(): BigInteger {
    val mag = ByteArray(8)
    mag[0] = ((this.value ushr 56) and 0xFFL).toByte()
    mag[1] = ((this.value ushr 48) and 0xFFL).toByte()
    mag[2] = ((this.value ushr 40) and 0xFFL).toByte()
    mag[3] = ((this.value ushr 32) and 0xFFL).toByte()
    mag[4] = ((this.value ushr 24) and 0xFFL).toByte()
    mag[5] = ((this.value ushr 16) and 0xFFL).toByte()
    mag[6] = ((this.value ushr 8) and 0xFFL).toByte()
    mag[7] = (this.value and 0xFFL).toByte()
    return BigInteger(1, mag)
  }

  override fun toUInt64(): UInt64 = this

  override fun toBytes(): Bytes {
    val bytes = MutableBytes.create(8)
    bytes.setLong(0, this.value)
    return bytes
  }

  override fun toMinimalBytes(): Bytes {
    val requiredBytes = 8 - (java.lang.Long.numberOfLeadingZeros(this.value) / 8)
    val bytes = MutableBytes.create(requiredBytes)
    var j = 0
    when (requiredBytes) {
      8 -> {
        bytes.set(j++, (this.value ushr 56).toByte())
        bytes.set(j++, ((this.value ushr 48) and 0xFFL).toByte())
        bytes.set(j++, ((this.value ushr 40) and 0xFFL).toByte())
        bytes.set(j++, ((this.value ushr 32) and 0xFFL).toByte())
        bytes.set(j++, ((this.value ushr 24) and 0xFFL).toByte())
        bytes.set(j++, ((this.value ushr 16) and 0xFFL).toByte())
        bytes.set(j++, ((this.value ushr 8) and 0xFFL).toByte())
        bytes.set(j, (this.value and 0xFFL).toByte())
      }
      7 -> {
        bytes.set(j++, ((this.value ushr 48) and 0xFFL).toByte())
        bytes.set(j++, ((this.value ushr 40) and 0xFFL).toByte())
        bytes.set(j++, ((this.value ushr 32) and 0xFFL).toByte())
        bytes.set(j++, ((this.value ushr 24) and 0xFFL).toByte())
        bytes.set(j++, ((this.value ushr 16) and 0xFFL).toByte())
        bytes.set(j++, ((this.value ushr 8) and 0xFFL).toByte())
        bytes.set(j, (this.value and 0xFFL).toByte())
      }
      6 -> {
        bytes.set(j++, ((this.value ushr 40) and 0xFFL).toByte())
        bytes.set(j++, ((this.value ushr 32) and 0xFFL).toByte())
        bytes.set(j++, ((this.value ushr 24) and 0xFFL).toByte())
        bytes.set(j++, ((this.value ushr 16) and 0xFFL).toByte())
        bytes.set(j++, ((this.value ushr 8) and 0xFFL).toByte())
        bytes.set(j, (this.value and 0xFFL).toByte())
      }
      5 -> {
        bytes.set(j++, ((this.value ushr 32) and 0xFFL).toByte())
        bytes.set(j++, ((this.value ushr 24) and 0xFFL).toByte())
        bytes.set(j++, ((this.value ushr 16) and 0xFFL).toByte())
        bytes.set(j++, ((this.value ushr 8) and 0xFFL).toByte())
        bytes.set(j, (this.value and 0xFFL).toByte())
      }
      4 -> {
        bytes.set(j++, ((this.value ushr 24) and 0xFFL).toByte())
        bytes.set(j++, ((this.value ushr 16) and 0xFFL).toByte())
        bytes.set(j++, ((this.value ushr 8) and 0xFFL).toByte())
        bytes.set(j, (this.value and 0xFFL).toByte())
      }
      3 -> {
        bytes.set(j++, ((this.value ushr 16) and 0xFFL).toByte())
        bytes.set(j++, ((this.value ushr 8) and 0xFFL).toByte())
        bytes.set(j, (this.value and 0xFFL).toByte())
      }
      2 -> {
        bytes.set(j++, ((this.value ushr 8) and 0xFFL).toByte())
        bytes.set(j, (this.value and 0xFFL).toByte())
      }
      1 -> bytes.set(j, (this.value and 0xFFL).toByte())
    }
    return bytes
  }

  override fun numberOfLeadingZeros(): Int = java.lang.Long.numberOfLeadingZeros(this.value)

  override fun bitLength(): Int = 64 - java.lang.Long.numberOfLeadingZeros(this.value)
}
