// Copyright The Tuweni Authors
// SPDX-License-Identifier: Apache-2.0
package org.apache.tuweni.units.bigints

import org.apache.tuweni.bytes.Bytes
import java.math.BigInteger
import java.nio.ByteOrder

/**
 * An unsigned 32-bit precision number.
 *
 * This is a raw [UInt32Value] - a 32-bit precision unsigned number of no particular unit.
 */
class UInt32 private constructor(bytes: ByteArray) : UInt32Value<UInt32> {

  private val value: Bytes = Bytes.wrap(bytes)

  companion object {
    private const val MAX_CONSTANT: Int = 0xff
    private val CONSTANTS: Array<UInt32?> = arrayOfNulls(MAX_CONSTANT + 1)

    init {
      CONSTANTS[0] = UInt32(ByteArray(4))
      for (i in 1..MAX_CONSTANT) {
        CONSTANTS[i] = UInt32(
          byteArrayOf(
            ((i shr 24) and 0xff).toByte(),
            ((i shr 16) and 0xff).toByte(),
            ((i shr 8) and 0xff).toByte(),
            ((i shr 0) and 0xff).toByte(),
          ),
        )
      }
    }

    /** The minimum value of a UInt32 */
    @JvmField
    val MIN_VALUE: UInt32 = valueOf(0)

    /** The maximum value of a UInt32 */
    @JvmField
    val MAX_VALUE: UInt32 = create(
      byteArrayOf(0xff.toByte(), 0xff.toByte(), 0xff.toByte(), 0xff.toByte()),
    )

    /** The value 0 */
    @JvmField
    val ZERO: UInt32 = valueOf(0)

    /** The value 1 */
    @JvmField
    val ONE: UInt32 = valueOf(1)

    private val P_2_32: BigInteger = BigInteger.valueOf(2).pow(32)

    /**
     * Return a [UInt32] containing the specified value.
     * @throws IllegalArgumentException If the value is negative.
     */
    @JvmStatic
    fun valueOf(value: Int): UInt32 {
      require(value >= 0) { "Argument must be positive" }
      return create(value)
    }

    /**
     * Return a [UInt32] containing the specified value.
     * @throws IllegalArgumentException if the value is negative or too large.
     */
    @JvmStatic
    fun valueOf(value: BigInteger): UInt32 {
      require(value.bitLength() <= 32) { "Argument is too large to represent a UInt32" }
      require(value.signum() >= 0) { "Argument must be positive" }
      return create(value.toByteArray())
    }

    /**
     * Return a [UInt32] containing the value described by the specified bytes.
     * @throws IllegalArgumentException if `bytes.size > 4`.
     */
    @JvmStatic
    fun fromBytes(bytes: Bytes): UInt32 = fromBytes(bytes, ByteOrder.BIG_ENDIAN)

    /**
     * Return a [UInt32] containing the value described by the specified bytes.
     * @throws IllegalArgumentException if `bytes.size > 4`.
     */
    @JvmStatic
    fun fromBytes(bytes: Bytes, byteOrder: ByteOrder): UInt32 {
      require(bytes.size() <= 4) { "Argument is greater than 4 bytes" }
      return create(if (byteOrder == ByteOrder.LITTLE_ENDIAN) bytes.reverse() else bytes)
    }

    /**
     * Parse a hexadecimal string into a [UInt32].
     */
    @JvmStatic
    fun fromHexString(str: String): UInt32 = fromBytes(Bytes.fromHexStringLenient(str))

    private fun create(value: Bytes): UInt32 = create(value.toArrayUnsafe())

    private fun create(value: ByteArray): UInt32 {
      var v = value
      if (v.size == 4 && v[0].toInt() == 0 && v[1].toInt() == 0 && v[2].toInt() == 0) {
        return CONSTANTS[v[3].toInt() and 0xff]!!
      }
      v = when (v.size) {
        3 -> byteArrayOf(0, v[0], v[1], v[2])
        2 -> byteArrayOf(0, 0, v[0], v[1])
        1 -> byteArrayOf(0, 0, 0, v[0])
        0 -> ByteArray(4)
        else -> v
      }
      return UInt32(v)
    }

    private fun create(value: Int): UInt32 {
      if (value in 0..MAX_CONSTANT) {
        return CONSTANTS[value]!!
      }
      return UInt32(
        byteArrayOf(
          ((value shr 24) and 0xff).toByte(),
          ((value shr 16) and 0xff).toByte(),
          ((value shr 8) and 0xff).toByte(),
          ((value shr 0) and 0xff).toByte(),
        ),
      )
    }

    private fun isPowerOf2(n: Long): Boolean {
      assert(n > 0)
      return (n and (n - 1)) == 0L
    }

    private fun log2(v: Int): Int {
      assert(v > 0)
      return 63 - java.lang.Long.numberOfLeadingZeros(v.toLong())
    }
  }

  override fun isZero(): Boolean = ZERO == this

  override fun add(value: UInt32): UInt32 {
    if (value.isZero()) {
      return this
    }
    if (this.isZero()) {
      return value
    }
    val result = ByteArray(4)
    var carry = 0
    for (i in 3 downTo 0) {
      val sum = (this.value.get(i).toInt() and 0xff) + (value.value.get(i).toInt() and 0xff) + carry
      result[i] = sum.toByte()
      carry = sum ushr 8
    }
    return create(result)
  }

  override fun add(value: Int): UInt32 {
    if (value == 0) {
      return this
    }
    return create(this.value.toInt() + value)
  }

  override fun addMod(value: UInt32, modulus: UInt32): UInt32 {
    if (modulus.isZero()) {
      throw ArithmeticException("addMod with zero modulus")
    }
    return create(toBigInteger().add(value.toBigInteger()).mod(modulus.toBigInteger()).toInt())
  }

  override fun addMod(value: Long, modulus: UInt32): UInt32 {
    if (modulus.isZero()) {
      throw ArithmeticException("addMod with zero modulus")
    }
    return create(
      toBigInteger().add(BigInteger.valueOf(value)).mod(modulus.toBigInteger()).toInt(),
    )
  }

  override fun addMod(value: Long, modulus: Long): UInt32 {
    if (modulus == 0L) {
      throw ArithmeticException("addMod with zero modulus")
    }
    if (modulus < 0) {
      throw ArithmeticException("addMod unsigned with negative modulus")
    }
    return create(
      toBigInteger().add(BigInteger.valueOf(value)).mod(BigInteger.valueOf(modulus)).toInt(),
    )
  }

  override fun subtract(value: UInt32): UInt32 {
    if (value.isZero()) {
      return this
    }
    val result = ByteArray(4)
    var borrow = 0
    for (i in 3 downTo 0) {
      val i1 = this.value.get(i).toInt() and 0xff
      val i2 = value.value.get(i).toInt() and 0xff
      val col = i1 - i2 + borrow
      borrow = col shr 8
      result[i] = (col and 0xff).toByte()
    }
    return create(result)
  }

  override fun subtract(value: Int): UInt32 = subtract(create(value))

  override fun multiply(value: UInt32): UInt32 = create(this.value.toInt() * value.value.toInt())

  override fun multiply(value: Int): UInt32 {
    if (value < 0) {
      throw ArithmeticException("multiply unsigned by negative")
    }
    if (value == 0 || isZero()) {
      return ZERO
    }
    if (value == 1) {
      return this
    }
    return multiply(valueOf(value))
  }

  override fun multiplyMod(value: UInt32, modulus: UInt32): UInt32 {
    if (modulus.isZero()) {
      throw ArithmeticException("multiplyMod with zero modulus")
    }
    if (isZero() || value.isZero()) {
      return ZERO
    }
    if (ONE == value) {
      return mod(modulus)
    }
    return create(
      toBigInteger().multiply(value.toBigInteger()).mod(modulus.toBigInteger()).toInt(),
    )
  }

  override fun multiplyMod(value: Int, modulus: UInt32): UInt32 {
    if (modulus.isZero()) {
      throw ArithmeticException("multiplyMod with zero modulus")
    }
    if (value == 0 || this.isZero()) {
      return ZERO
    }
    if (value == 1) {
      return mod(modulus)
    }
    if (value < 0) {
      throw ArithmeticException("multiplyMod unsigned by negative")
    }
    return create(
      toBigInteger().multiply(BigInteger.valueOf(value.toLong())).mod(modulus.toBigInteger()).toInt(),
    )
  }

  override fun multiplyMod(value: Int, modulus: Int): UInt32 {
    if (modulus == 0) {
      throw ArithmeticException("multiplyMod with zero modulus")
    }
    if (modulus < 0) {
      throw ArithmeticException("multiplyMod unsigned with negative modulus")
    }
    if (value == 0 || this.isZero()) {
      return ZERO
    }
    if (value == 1) {
      return mod(modulus)
    }
    if (value < 0) {
      throw ArithmeticException("multiplyMod unsigned by negative")
    }
    return create(
      toBigInteger()
        .multiply(BigInteger.valueOf(value.toLong()))
        .mod(BigInteger.valueOf(modulus.toLong()))
        .toInt(),
    )
  }

  override fun divide(value: UInt32): UInt32 {
    if (value.isZero()) {
      throw ArithmeticException("divide by zero")
    }
    if (value == ONE) {
      return this
    }
    return create(toBigInteger().divide(value.toBigInteger()).toInt())
  }

  override fun divide(value: Int): UInt32 {
    if (value == 0) {
      throw ArithmeticException("divide by zero")
    }
    if (value < 0) {
      throw ArithmeticException("divide unsigned by negative")
    }
    if (value == 1) {
      return this
    }
    if (isPowerOf2(value.toLong())) {
      return shiftRight(log2(value))
    }
    return create(toBigInteger().divide(BigInteger.valueOf(value.toLong())).toInt())
  }

  override fun pow(exponent: UInt32): UInt32 =
    create(toBigInteger().modPow(exponent.toBigInteger(), P_2_32).toInt())

  override fun pow(exponent: Long): UInt32 =
    create(toBigInteger().modPow(BigInteger.valueOf(exponent), P_2_32).toInt())

  override fun mod(modulus: UInt32): UInt32 {
    if (modulus.isZero()) {
      throw ArithmeticException("mod by zero")
    }
    return create(java.lang.Integer.remainderUnsigned(this.value.toInt(), modulus.value.toInt()))
  }

  override fun mod(modulus: Int): UInt32 {
    if (modulus == 0) {
      throw ArithmeticException("mod by zero")
    }
    if (modulus < 0) {
      throw ArithmeticException("mod by negative")
    }
    return create(java.lang.Integer.remainderUnsigned(this.value.toInt(), modulus))
  }

  /** Return a bit-wise AND of this value and the supplied value. */
  fun and(value: UInt32): UInt32 {
    if (this.isZero() || value.isZero()) {
      return ZERO
    }
    return create(this.value.toInt() and value.value.toInt())
  }

  /** Return a bit-wise AND of this value and the supplied bytes. */
  fun and(bytes: Bytes): UInt32 {
    require(bytes.size() <= 4) { "and with more than 4 bytes" }
    if (this.isZero()) {
      return ZERO
    }
    val v = bytes.toInt()
    if (v == 0) {
      return ZERO
    }
    return create(this.value.toInt() and v)
  }

  /** Return a bit-wise OR of this value and the supplied value. */
  fun or(value: UInt32): UInt32 = create(this.value.or(value.value))

  /** Return a bit-wise OR of this value and the supplied bytes. */
  fun or(bytes: Bytes): UInt32 {
    require(bytes.size() <= 4) { "or with more than 4 bytes" }
    return create(this.value.or(bytes))
  }

  /** Return a bit-wise XOR of this value and the supplied value. */
  fun xor(value: UInt32): UInt32 = create(this.value.xor(value.value))

  /** Return a bit-wise XOR of this value and the supplied value. */
  fun xor(value: Int): UInt32 = create(this.value.toInt() xor value)

  /** Return a bit-wise XOR of this value and the supplied bytes. */
  fun xor(bytes: Bytes): UInt32 {
    require(bytes.size() <= 4) { "xor with more than 4 bytes" }
    return create(this.value.xor(bytes).toArrayUnsafe())
  }

  /** Return a bit-wise NOT of this value. */
  fun not(): UInt32 = create(this.value.not())

  /** Shift all bits in this value to the right. */
  fun shiftRight(distance: Int): UInt32 {
    if (distance == 0) {
      return this
    }
    if (distance >= 32) {
      return ZERO
    }
    return create(this.value.shiftRight(distance))
  }

  /** Shift all bits in this value to the left. */
  fun shiftLeft(distance: Int): UInt32 {
    if (distance == 0) {
      return this
    }
    if (distance >= 32) {
      return ZERO
    }
    return create(this.value.shiftLeft(distance))
  }

  override fun equals(other: Any?): Boolean {
    if (other === this) {
      return true
    }
    if (other !is UInt32) {
      return false
    }
    return this.value == other.value
  }

  override fun hashCode(): Int = java.lang.Long.hashCode(this.value.toInt().toLong())

  override fun compareTo(other: UInt32): Int =
    java.lang.Long.compareUnsigned(this.value.toInt().toLong(), other.value.toInt().toLong())

  override fun toString(): String = toHexString()

  override fun toBigInteger(): BigInteger = value.toUnsignedBigInteger()

  override fun toUInt32(): UInt32 = this

  override fun toBytes(): Bytes = value

  override fun toMinimalBytes(): Bytes = value.slice(value.numberOfLeadingZeroBytes())

  override fun numberOfLeadingZeros(): Int = value.numberOfLeadingZeros()

  override fun bitLength(): Int = 32 - value.numberOfLeadingZeros()
}
