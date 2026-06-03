// Copyright The Tuweni Authors
// SPDX-License-Identifier: Apache-2.0
package org.apache.tuweni.units.bigints

import org.apache.tuweni.bytes.Bytes
import org.apache.tuweni.bytes.Bytes48
import org.apache.tuweni.bytes.MutableBytes
import org.apache.tuweni.bytes.MutableBytes48
import java.math.BigInteger
import java.util.Arrays

/**
 * An unsigned 384-bit precision number.
 *
 * This is a raw [UInt384Value] - a 384-bit precision unsigned number of no particular unit.
 */
class UInt384 : UInt384Value<UInt384> {

  // The unsigned int components of the value
  private val ints: IntArray

  private constructor(bytes: Bytes48) {
    this.ints = IntArray(INTS_SIZE)
    var i = 0
    var j = 0
    while (i < INTS_SIZE) {
      ints[i] = bytes.getInt(j)
      ++i
      j += 4
    }
  }

  private constructor(value: Long) {
    this.ints = IntArray(INTS_SIZE)
    this.ints[INTS_SIZE - 2] = ((value ushr 32) and LONG_MASK).toInt()
    this.ints[INTS_SIZE - 1] = (value and LONG_MASK).toInt()
  }

  private constructor(ints: IntArray) {
    this.ints = ints
  }

  companion object {
    private const val MAX_CONSTANT: Int = 64
    private val BI_MAX_CONSTANT: BigInteger = BigInteger.valueOf(MAX_CONSTANT.toLong())
    private val CONSTANTS: Array<UInt384?> = arrayOfNulls(MAX_CONSTANT + 1)

    init {
      CONSTANTS[0] = UInt384(Bytes48.ZERO)
      for (i in 1..MAX_CONSTANT) {
        CONSTANTS[i] = UInt384(i.toLong())
      }
    }

    /** The minimum value of a UInt384 */
    @JvmField
    val MIN_VALUE: UInt384 = valueOf(0)

    /** The maximum value of a UInt384 */
    @JvmField
    val MAX_VALUE: UInt384 = UInt384(Bytes48.ZERO.not())

    /** The value 0 */
    @JvmField
    val ZERO: UInt384 = valueOf(0)

    /** The value 1 */
    @JvmField
    val ONE: UInt384 = valueOf(1)

    private const val INTS_SIZE: Int = 48 / 4

    // The mask is used to obtain the value of an int as if it were unsigned.
    private const val LONG_MASK: Long = 0xFFFFFFFFL
    private val P_2_384: BigInteger = BigInteger.valueOf(2).pow(384)

    @JvmStatic
    fun valueOf(value: Long): UInt384 {
      require(value >= 0) { "Argument must be positive" }
      if (value <= MAX_CONSTANT) {
        return CONSTANTS[value.toInt()]!!
      }
      return UInt384(value)
    }

    @JvmStatic
    fun valueOf(value: BigInteger): UInt384 {
      require(value.signum() >= 0) { "Argument must be positive" }
      require(value.bitLength() <= 384) { "Argument is too large to represent a UInt384" }
      if (value.compareTo(BI_MAX_CONSTANT) <= 0) {
        return CONSTANTS[value.toInt()]!!
      }
      var v = value
      val ints = IntArray(INTS_SIZE)
      for (i in INTS_SIZE - 1 downTo 0) {
        ints[i] = v.toInt()
        v = v.shiftRight(32)
      }
      return UInt384(ints)
    }

    @JvmStatic
    fun fromBytes(bytes: Bytes): UInt384 = UInt384(Bytes48.leftPad(bytes))

    @JvmStatic
    fun fromHexString(str: String): UInt384 = UInt384(Bytes48.fromHexStringLenient(str))

    private fun multiply(x: IntArray, y: IntArray): UInt384 {
      val result = IntArray(INTS_SIZE + INTS_SIZE)

      var carry: Long = 0
      var j = INTS_SIZE - 1
      var k = INTS_SIZE + INTS_SIZE - 1
      while (j >= 0) {
        val product = (y[j].toLong() and LONG_MASK) *
          (x[INTS_SIZE - 1].toLong() and LONG_MASK) + carry
        result[k] = product.toInt()
        carry = product ushr 32
        j--
        k--
      }
      result[INTS_SIZE - 1] = carry.toInt()

      for (i in INTS_SIZE - 2 downTo 0) {
        carry = 0
        var jj = INTS_SIZE - 1
        var kk = INTS_SIZE + i
        while (jj >= 0) {
          val product =
            (y[jj].toLong() and LONG_MASK) * (x[i].toLong() and LONG_MASK) +
              (result[kk].toLong() and LONG_MASK) + carry
          result[kk] = product.toInt()
          carry = product ushr 32
          jj--
          kk--
        }
        result[i] = carry.toInt()
      }

      var constant = true
      for (i in INTS_SIZE until (INTS_SIZE + INTS_SIZE) - 2) {
        constant = constant and (result[i] == 0)
      }
      if (constant &&
        result[INTS_SIZE + INTS_SIZE - 1] >= 0 &&
        result[INTS_SIZE + INTS_SIZE - 1] <= MAX_CONSTANT
      ) {
        return CONSTANTS[result[INTS_SIZE + INTS_SIZE - 1]]!!
      }
      return UInt384(Arrays.copyOfRange(result, INTS_SIZE, INTS_SIZE + INTS_SIZE))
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

  override fun isZero(): Boolean {
    if (this === ZERO) {
      return true
    }
    for (i in INTS_SIZE - 1 downTo 0) {
      if (this.ints[i] != 0) {
        return false
      }
    }
    return true
  }

  override fun add(value: UInt384): UInt384 {
    if (value.isZero()) {
      return this
    }
    if (isZero()) {
      return value
    }
    val result = IntArray(INTS_SIZE)
    var constant = true
    var sum = (this.ints[INTS_SIZE - 1].toLong() and LONG_MASK) +
      (value.ints[INTS_SIZE - 1].toLong() and LONG_MASK)
    result[INTS_SIZE - 1] = (sum and LONG_MASK).toInt()
    if (result[INTS_SIZE - 1] < 0 || result[INTS_SIZE - 1] > MAX_CONSTANT) {
      constant = false
    }
    for (i in INTS_SIZE - 2 downTo 0) {
      sum = (this.ints[i].toLong() and LONG_MASK) +
        (value.ints[i].toLong() and LONG_MASK) + (sum ushr 32)
      result[i] = (sum and LONG_MASK).toInt()
      constant = constant and (result[i] == 0)
    }
    if (constant) {
      return CONSTANTS[result[INTS_SIZE - 1]]!!
    }
    return UInt384(result)
  }

  override fun add(value: Long): UInt384 {
    if (value == 0L) {
      return this
    }
    if (value > 0 && isZero()) {
      return valueOf(value)
    }
    val result = IntArray(INTS_SIZE)
    var constant = true
    var sum = (this.ints[INTS_SIZE - 1].toLong() and LONG_MASK) + (value and LONG_MASK)
    result[INTS_SIZE - 1] = (sum and LONG_MASK).toInt()
    if (result[INTS_SIZE - 1] < 0 || result[INTS_SIZE - 1] > MAX_CONSTANT) {
      constant = false
    }
    sum = (this.ints[INTS_SIZE - 2].toLong() and LONG_MASK) + (value ushr 32) + (sum ushr 32)
    result[INTS_SIZE - 2] = (sum and LONG_MASK).toInt()
    constant = constant and (result[INTS_SIZE - 2] == 0)
    val signExtent = (value shr 63) and LONG_MASK
    for (i in INTS_SIZE - 3 downTo 0) {
      sum = (this.ints[i].toLong() and LONG_MASK) + signExtent + (sum ushr 32)
      result[i] = (sum and LONG_MASK).toInt()
      constant = constant and (result[i] == 0)
    }
    if (constant) {
      return CONSTANTS[result[INTS_SIZE - 1]]!!
    }
    return UInt384(result)
  }

  override fun addMod(value: UInt384, modulus: UInt384): UInt384 {
    if (modulus.isZero()) {
      throw ArithmeticException("addMod with zero modulus")
    }
    return valueOf(toBigInteger().add(value.toBigInteger()).mod(modulus.toBigInteger()))
  }

  override fun addMod(value: Long, modulus: UInt384): UInt384 {
    if (modulus.isZero()) {
      throw ArithmeticException("addMod with zero modulus")
    }
    return valueOf(
      toBigInteger().add(BigInteger.valueOf(value)).mod(modulus.toBigInteger()),
    )
  }

  override fun addMod(value: Long, modulus: Long): UInt384 {
    if (modulus == 0L) {
      throw ArithmeticException("addMod with zero modulus")
    }
    if (modulus < 0) {
      throw ArithmeticException("addMod unsigned with negative modulus")
    }
    return valueOf(
      toBigInteger().add(BigInteger.valueOf(value)).mod(BigInteger.valueOf(modulus)),
    )
  }

  override fun subtract(value: UInt384): UInt384 {
    if (value.isZero()) {
      return this
    }
    val result = IntArray(INTS_SIZE)
    var constant = true
    var sum = (this.ints[INTS_SIZE - 1].toLong() and LONG_MASK) +
      (value.ints[INTS_SIZE - 1].inv().toLong() and LONG_MASK) + 1
    result[INTS_SIZE - 1] = (sum and LONG_MASK).toInt()
    if (result[INTS_SIZE - 1] < 0 || result[INTS_SIZE - 1] > MAX_CONSTANT) {
      constant = false
    }
    for (i in INTS_SIZE - 2 downTo 0) {
      sum = (this.ints[i].toLong() and LONG_MASK) +
        (value.ints[i].inv().toLong() and LONG_MASK) + (sum ushr 32)
      result[i] = (sum and LONG_MASK).toInt()
      constant = constant and (result[i] == 0)
    }
    if (constant) {
      return CONSTANTS[result[INTS_SIZE - 1]]!!
    }
    return UInt384(result)
  }

  override fun subtract(value: Long): UInt384 = add(-value)

  override fun multiply(value: UInt384): UInt384 {
    if (isZero() || value.isZero()) {
      return ZERO
    }
    if (value == ONE) {
      return this
    }
    return multiply(this.ints, value.ints)
  }

  override fun multiply(value: Long): UInt384 {
    if (value == 0L || isZero()) {
      return ZERO
    }
    if (value == 1L) {
      return this
    }
    if (value < 0) {
      throw ArithmeticException("multiply unsigned by negative")
    }
    val other = UInt384(value)
    return multiply(this.ints, other.ints)
  }

  override fun multiplyMod(value: UInt384, modulus: UInt384): UInt384 {
    if (modulus.isZero()) {
      throw ArithmeticException("multiplyMod with zero modulus")
    }
    if (isZero() || value.isZero()) {
      return ZERO
    }
    if (value == ONE) {
      return mod(modulus)
    }
    return valueOf(
      toBigInteger().multiply(value.toBigInteger()).mod(modulus.toBigInteger()),
    )
  }

  override fun multiplyMod(value: Long, modulus: UInt384): UInt384 {
    if (modulus.isZero()) {
      throw ArithmeticException("multiplyMod with zero modulus")
    }
    if (value == 0L || isZero()) {
      return ZERO
    }
    if (value == 1L) {
      return mod(modulus)
    }
    if (value < 0) {
      throw ArithmeticException("multiplyMod unsigned by negative")
    }
    return valueOf(
      toBigInteger().multiply(BigInteger.valueOf(value)).mod(modulus.toBigInteger()),
    )
  }

  override fun multiplyMod(value: Long, modulus: Long): UInt384 {
    if (modulus == 0L) {
      throw ArithmeticException("multiplyMod with zero modulus")
    }
    if (modulus < 0) {
      throw ArithmeticException("multiplyMod unsigned with negative modulus")
    }
    if (value == 0L || isZero()) {
      return ZERO
    }
    if (value == 1L) {
      return mod(modulus)
    }
    if (value < 0) {
      throw ArithmeticException("multiplyMod unsigned by negative")
    }
    return valueOf(
      toBigInteger().multiply(BigInteger.valueOf(value)).mod(BigInteger.valueOf(modulus)),
    )
  }

  override fun divide(value: UInt384): UInt384 {
    if (value.isZero()) {
      throw ArithmeticException("divide by zero")
    }
    if (value == ONE) {
      return this
    }
    return valueOf(toBigInteger().divide(value.toBigInteger()))
  }

  override fun divide(value: Long): UInt384 {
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
    return valueOf(toBigInteger().divide(BigInteger.valueOf(value)))
  }

  override fun pow(exponent: UInt384): UInt384 =
    valueOf(toBigInteger().modPow(exponent.toBigInteger(), P_2_384))

  override fun pow(exponent: Long): UInt384 =
    valueOf(toBigInteger().modPow(BigInteger.valueOf(exponent), P_2_384))

  override fun mod(modulus: UInt384): UInt384 {
    if (modulus.isZero()) {
      throw ArithmeticException("mod by zero")
    }
    return valueOf(toBigInteger().mod(modulus.toBigInteger()))
  }

  override fun mod(modulus: Long): UInt384 {
    if (modulus == 0L) {
      throw ArithmeticException("mod by zero")
    }
    if (modulus < 0) {
      throw ArithmeticException("mod by negative")
    }
    if (isPowerOf2(modulus)) {
      val log2 = log2(modulus)
      val d = log2 / 32
      val s = log2 % 32
      assert(d == 0 || d == 1)

      val result = IntArray(INTS_SIZE)
      result[INTS_SIZE - 1 - d] = this.ints[INTS_SIZE - 1 - d] and (-0x1 shl s).inv()
      if (d != 0) {
        result[INTS_SIZE - 1] = this.ints[INTS_SIZE - 1]
      }
      return UInt384(result)
    }
    return valueOf(toBigInteger().mod(BigInteger.valueOf(modulus)))
  }

  /** Return a bit-wise AND of this value and the supplied value. */
  fun and(value: UInt384): UInt384 {
    val result = IntArray(INTS_SIZE)
    for (i in INTS_SIZE - 1 downTo 0) {
      result[i] = this.ints[i] and value.ints[i]
    }
    return UInt384(result)
  }

  /** Return a bit-wise AND of this value and the supplied bytes. */
  fun and(bytes: Bytes48): UInt384 {
    val result = IntArray(INTS_SIZE)
    var i = INTS_SIZE - 1
    var j = 28
    while (i >= 0) {
      var o = (bytes.get(j).toInt() and 0xFF) shl 24
      o = o or ((bytes.get(j + 1).toInt() and 0xFF) shl 16)
      o = o or ((bytes.get(i + 2).toInt() and 0xFF) shl 8)
      o = o or (bytes.get(i + 3).toInt() and 0xFF)
      result[i] = this.ints[i] and o
      --i
      j -= 4
    }
    return UInt384(result)
  }

  /** Return a bit-wise OR of this value and the supplied value. */
  fun or(value: UInt384): UInt384 {
    val result = IntArray(INTS_SIZE)
    for (i in INTS_SIZE - 1 downTo 0) {
      result[i] = this.ints[i] or value.ints[i]
    }
    return UInt384(result)
  }

  /** Return a bit-wise OR of this value and the supplied bytes. */
  fun or(bytes: Bytes48): UInt384 {
    val result = IntArray(INTS_SIZE)
    var i = INTS_SIZE - 1
    var j = 28
    while (i >= 0) {
      result[i] = this.ints[i] or ((bytes.get(j).toInt() and 0xFF) shl 24)
      result[i] = result[i] or ((bytes.get(j + 1).toInt() and 0xFF) shl 16)
      result[i] = result[i] or ((bytes.get(j + 2).toInt() and 0xFF) shl 8)
      result[i] = result[i] or (bytes.get(j + 3).toInt() and 0xFF)
      --i
      j -= 4
    }
    return UInt384(result)
  }

  /** Return a bit-wise XOR of this value and the supplied value. */
  fun xor(value: UInt384): UInt384 {
    val result = IntArray(INTS_SIZE)
    for (i in INTS_SIZE - 1 downTo 0) {
      result[i] = this.ints[i] xor value.ints[i]
    }
    return UInt384(result)
  }

  /** Return a bit-wise XOR of this value and the supplied bytes. */
  fun xor(bytes: Bytes48): UInt384 {
    val result = IntArray(INTS_SIZE)
    var i = INTS_SIZE - 1
    var j = 28
    while (i >= 0) {
      result[i] = this.ints[i] xor ((bytes.get(j).toInt() and 0xFF) shl 24)
      result[i] = result[i] xor ((bytes.get(j + 1).toInt() and 0xFF) shl 16)
      result[i] = result[i] xor ((bytes.get(j + 2).toInt() and 0xFF) shl 8)
      result[i] = result[i] xor (bytes.get(j + 3).toInt() and 0xFF)
      --i
      j -= 4
    }
    return UInt384(result)
  }

  /** Return a bit-wise NOT of this value. */
  fun not(): UInt384 {
    val result = IntArray(INTS_SIZE)
    for (i in INTS_SIZE - 1 downTo 0) {
      result[i] = this.ints[i].inv()
    }
    return UInt384(result)
  }

  /** Shift all bits in this value to the right. */
  fun shiftRight(distance: Int): UInt384 {
    if (distance == 0) {
      return this
    }
    if (distance >= 384) {
      return ZERO
    }
    val result = IntArray(INTS_SIZE)
    val d = distance / 32
    val s = distance % 32

    var resIdx = INTS_SIZE
    if (s == 0) {
      var i = INTS_SIZE - d
      while (i > 0) {
        result[--resIdx] = this.ints[--i]
      }
    } else {
      for (i in INTS_SIZE - 1 - d downTo 0) {
        val leftSide = this.ints[i] ushr s
        val rightSide = if (i == 0) 0 else this.ints[i - 1] shl (32 - s)
        result[--resIdx] = leftSide or rightSide
      }
    }
    return UInt384(result)
  }

  /** Shift all bits in this value to the left. */
  fun shiftLeft(distance: Int): UInt384 {
    if (distance == 0) {
      return this
    }
    if (distance >= 384) {
      return ZERO
    }
    val result = IntArray(INTS_SIZE)
    val d = distance / 32
    val s = distance % 32

    var resIdx = 0
    if (s == 0) {
      var i = d
      while (i < INTS_SIZE) {
        result[resIdx++] = this.ints[i++]
      }
    } else {
      for (i in d until INTS_SIZE) {
        val leftSide = this.ints[i] shl s
        val rightSide = if (i == INTS_SIZE - 1) 0 else (this.ints[i + 1] ushr (32 - s))
        result[resIdx++] = leftSide or rightSide
      }
    }
    return UInt384(result)
  }

  override fun equals(other: Any?): Boolean {
    if (other === this) {
      return true
    }
    if (other !is UInt384) {
      return false
    }
    for (i in 0 until INTS_SIZE) {
      if (this.ints[i] != other.ints[i]) {
        return false
      }
    }
    return true
  }

  override fun hashCode(): Int {
    var result = 1
    for (i in 0 until INTS_SIZE) {
      result = 31 * result + this.ints[i]
    }
    return result
  }

  override fun compareTo(other: UInt384): Int {
    for (i in 0 until INTS_SIZE) {
      val cmp = (this.ints[i].toLong() and LONG_MASK).compareTo(other.ints[i].toLong() and LONG_MASK)
      if (cmp != 0) {
        return cmp
      }
    }
    return 0
  }

  override fun fitsInt(): Boolean {
    for (i in 0 until INTS_SIZE - 1) {
      if (this.ints[i] != 0) {
        return false
      }
    }
    return this.ints[INTS_SIZE - 1] >= 0
  }

  override fun intValue(): Int {
    if (!fitsInt()) {
      throw ArithmeticException("Value does not fit a 4 byte int")
    }
    return this.ints[INTS_SIZE - 1]
  }

  override fun fitsLong(): Boolean {
    for (i in 0 until INTS_SIZE - 2) {
      if (this.ints[i] != 0) {
        return false
      }
    }
    return this.ints[INTS_SIZE - 2] >= 0
  }

  override fun toLong(): Long {
    if (!fitsLong()) {
      throw ArithmeticException("Value does not fit a 8 byte long")
    }
    return ((this.ints[INTS_SIZE - 2].toLong()) shl 32) or
      ((this.ints[INTS_SIZE - 1].toLong()) and LONG_MASK)
  }

  override fun toString(): String = toBigInteger().toString()

  override fun toBigInteger(): BigInteger {
    val mag = ByteArray(48)
    var i = 0
    var j = 0
    while (i < INTS_SIZE) {
      mag[j++] = (this.ints[i] ushr 24).toByte()
      mag[j++] = ((this.ints[i] ushr 16) and 0xFF).toByte()
      mag[j++] = ((this.ints[i] ushr 8) and 0xFF).toByte()
      mag[j++] = (this.ints[i] and 0xFF).toByte()
      ++i
    }
    return BigInteger(1, mag)
  }

  override fun toUInt384(): UInt384 = this

  override fun toBytes(): Bytes48 {
    val bytes = MutableBytes48.create()
    var i = 0
    var j = 0
    while (i < INTS_SIZE) {
      bytes.setInt(j, this.ints[i])
      ++i
      j += 4
    }
    return bytes
  }

  override fun toMinimalBytes(): Bytes {
    var i = 0
    while (i < INTS_SIZE && this.ints[i] == 0) {
      ++i
    }
    if (i == INTS_SIZE) {
      return Bytes.EMPTY
    }
    val firstIntBytes = 4 - (Integer.numberOfLeadingZeros(this.ints[i]) / 8)
    val totalBytes = firstIntBytes + ((INTS_SIZE - (i + 1)) * 4)
    val bytes = MutableBytes.create(totalBytes)
    var j = 0
    when (firstIntBytes) {
      4 -> {
        bytes.set(j++, (this.ints[i] ushr 24).toByte())
        bytes.set(j++, ((this.ints[i] ushr 16) and 0xFF).toByte())
        bytes.set(j++, ((this.ints[i] ushr 8) and 0xFF).toByte())
        bytes.set(j++, (this.ints[i] and 0xFF).toByte())
      }
      3 -> {
        bytes.set(j++, ((this.ints[i] ushr 16) and 0xFF).toByte())
        bytes.set(j++, ((this.ints[i] ushr 8) and 0xFF).toByte())
        bytes.set(j++, (this.ints[i] and 0xFF).toByte())
      }
      2 -> {
        bytes.set(j++, ((this.ints[i] ushr 8) and 0xFF).toByte())
        bytes.set(j++, (this.ints[i] and 0xFF).toByte())
      }
      1 -> bytes.set(j++, (this.ints[i] and 0xFF).toByte())
    }
    ++i
    while (i < INTS_SIZE) {
      bytes.setInt(j, this.ints[i])
      ++i
      j += 4
    }
    return bytes
  }

  override fun numberOfLeadingZeros(): Int {
    for (i in 0 until INTS_SIZE) {
      if (this.ints[i] == 0) {
        continue
      }
      return (i * 32) + Integer.numberOfLeadingZeros(this.ints[i])
    }
    return 384
  }

  override fun bitLength(): Int {
    for (i in 0 until INTS_SIZE) {
      if (this.ints[i] == 0) {
        continue
      }
      return (INTS_SIZE * 32) - (i * 32) - Integer.numberOfLeadingZeros(this.ints[i])
    }
    return 0
  }
}
