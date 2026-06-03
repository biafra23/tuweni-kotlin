// Copyright The Tuweni Authors
// SPDX-License-Identifier: Apache-2.0
package org.apache.tuweni.units.bigints

import org.apache.tuweni.bytes.Bytes
import org.apache.tuweni.bytes.Bytes32
import org.apache.tuweni.bytes.MutableBytes
import org.apache.tuweni.bytes.MutableBytes32
import java.math.BigInteger
import java.util.Arrays

/**
 * An unsigned 256-bit precision number.
 *
 * This is a raw [UInt256Value] - a 256-bit precision unsigned number of no particular unit.
 */
class UInt256 : UInt256Value<UInt256> {

  // The unsigned int components of the value
  private val ints: IntArray
  private var hashCodeValue: Int? = null

  private constructor(bytes: Bytes32) {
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
    private val CONSTANTS: Array<UInt256?> = arrayOfNulls(MAX_CONSTANT + 1)

    init {
      CONSTANTS[0] = UInt256(Bytes32.ZERO)
      for (i in 1..MAX_CONSTANT) {
        CONSTANTS[i] = UInt256(i.toLong())
      }
    }

    /** The minimum value of a UInt256 */
    @JvmField
    val MIN_VALUE: UInt256 = valueOf(0)

    /** The maximum value of a UInt256 */
    @JvmField
    val MAX_VALUE: UInt256 = UInt256(Bytes32.ZERO.not())

    /** The value 0 */
    @JvmField
    val ZERO: UInt256 = valueOf(0)

    /** The value 1 */
    @JvmField
    val ONE: UInt256 = valueOf(1)

    private const val INTS_SIZE: Int = 32 / 4

    // The mask is used to obtain the value of an int as if it were unsigned.
    private const val LONG_MASK: Long = 0xFFFFFFFFL
    private val P_2_256: BigInteger = BigInteger.valueOf(2).pow(256)

    @JvmStatic
    fun valueOf(value: Long): UInt256 {
      require(value >= 0) { "Argument must be positive" }
      if (value <= MAX_CONSTANT) {
        return CONSTANTS[value.toInt()]!!
      }
      return UInt256(value)
    }

    @JvmStatic
    fun valueOf(value: BigInteger): UInt256 {
      require(value.signum() >= 0) { "Argument must be positive" }
      require(value.bitLength() <= 256) { "Argument is too large to represent a UInt256" }
      if (value.compareTo(BI_MAX_CONSTANT) <= 0) {
        return CONSTANTS[value.toInt()]!!
      }
      var v = value
      val ints = IntArray(INTS_SIZE)
      for (i in INTS_SIZE - 1 downTo 0) {
        ints[i] = v.toInt()
        v = v.shiftRight(32)
      }
      return UInt256(ints)
    }

    @JvmStatic
    fun fromBytes(bytes: Bytes): UInt256 {
      if (bytes is UInt256) {
        return bytes
      }
      if (bytes is Bytes32) {
        val array = bytes.toArrayUnsafe()
        return UInt256(
          intArrayOf(
            (java.lang.Byte.toUnsignedInt(array[0]) shl 24) or
              (java.lang.Byte.toUnsignedInt(array[1]) shl 16) or
              (java.lang.Byte.toUnsignedInt(array[2]) shl 8) or
              java.lang.Byte.toUnsignedInt(array[3]),
            (java.lang.Byte.toUnsignedInt(array[4]) shl 24) or
              (java.lang.Byte.toUnsignedInt(array[5]) shl 16) or
              (java.lang.Byte.toUnsignedInt(array[6]) shl 8) or
              java.lang.Byte.toUnsignedInt(array[7]),
            (java.lang.Byte.toUnsignedInt(array[8]) shl 24) or
              (java.lang.Byte.toUnsignedInt(array[9]) shl 16) or
              (java.lang.Byte.toUnsignedInt(array[10]) shl 8) or
              java.lang.Byte.toUnsignedInt(array[11]),
            (java.lang.Byte.toUnsignedInt(array[12]) shl 24) or
              (java.lang.Byte.toUnsignedInt(array[13]) shl 16) or
              (java.lang.Byte.toUnsignedInt(array[14]) shl 8) or
              java.lang.Byte.toUnsignedInt(array[15]),
            (java.lang.Byte.toUnsignedInt(array[16]) shl 24) or
              (java.lang.Byte.toUnsignedInt(array[17]) shl 16) or
              (java.lang.Byte.toUnsignedInt(array[18]) shl 8) or
              java.lang.Byte.toUnsignedInt(array[19]),
            (java.lang.Byte.toUnsignedInt(array[20]) shl 24) or
              (java.lang.Byte.toUnsignedInt(array[21]) shl 16) or
              (java.lang.Byte.toUnsignedInt(array[22]) shl 8) or
              java.lang.Byte.toUnsignedInt(array[23]),
            (java.lang.Byte.toUnsignedInt(array[24]) shl 24) or
              (java.lang.Byte.toUnsignedInt(array[25]) shl 16) or
              (java.lang.Byte.toUnsignedInt(array[26]) shl 8) or
              java.lang.Byte.toUnsignedInt(array[27]),
            (java.lang.Byte.toUnsignedInt(array[28]) shl 24) or
              (java.lang.Byte.toUnsignedInt(array[29]) shl 16) or
              (java.lang.Byte.toUnsignedInt(array[30]) shl 8) or
              java.lang.Byte.toUnsignedInt(array[31]),
          ),
        )
      } else {
        return UInt256(Bytes32.leftPad(bytes))
      }
    }

    @JvmStatic
    fun fromHexString(str: String): UInt256 = UInt256(Bytes32.fromHexStringLenient(str))

    private fun multiply(x: IntArray, y: IntArray): UInt256 {
      val result = IntArray(INTS_SIZE + INTS_SIZE)

      var carry: Long = 0
      var j = INTS_SIZE - 1
      var k = INTS_SIZE + INTS_SIZE - 1
      while (j >= 0) {
        val product = (y[j].toLong() and LONG_MASK) * (x[INTS_SIZE - 1].toLong() and LONG_MASK) + carry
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
      for (i in INTS_SIZE until (INTS_SIZE + INTS_SIZE) - 1) {
        constant = constant and (result[i] == 0)
      }
      if (constant &&
        result[INTS_SIZE + INTS_SIZE - 1] >= 0 &&
        result[INTS_SIZE + INTS_SIZE - 1] <= MAX_CONSTANT
      ) {
        return CONSTANTS[result[INTS_SIZE + INTS_SIZE - 1]]!!
      }
      return UInt256(Arrays.copyOfRange(result, INTS_SIZE, INTS_SIZE + INTS_SIZE))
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

  override fun add(value: UInt256): UInt256 {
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
    return UInt256(result)
  }

  override fun add(value: Long): UInt256 {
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
    return UInt256(result)
  }

  override fun addMod(value: UInt256, modulus: UInt256): UInt256 {
    if (modulus.isZero()) {
      throw ArithmeticException("addMod with zero modulus")
    }
    return valueOf(
      toUnsignedBigInteger()
        .add(value.toUnsignedBigInteger())
        .mod(modulus.toUnsignedBigInteger()),
    )
  }

  override fun addMod(value: Long, modulus: UInt256): UInt256 {
    if (modulus.isZero()) {
      throw ArithmeticException("addMod with zero modulus")
    }
    return valueOf(
      toUnsignedBigInteger().add(BigInteger.valueOf(value)).mod(modulus.toUnsignedBigInteger()),
    )
  }

  override fun addMod(value: Long, modulus: Long): UInt256 {
    if (modulus == 0L) {
      throw ArithmeticException("addMod with zero modulus")
    }
    if (modulus < 0) {
      throw ArithmeticException("addMod unsigned with negative modulus")
    }
    return valueOf(
      toUnsignedBigInteger().add(BigInteger.valueOf(value)).mod(BigInteger.valueOf(modulus)),
    )
  }

  override fun subtract(value: UInt256): UInt256 {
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
    return UInt256(result)
  }

  override fun subtract(value: Long): UInt256 = add(-value)

  override fun multiply(value: UInt256): UInt256 {
    if (isZero() || value.isZero()) {
      return ZERO
    }
    if (value == ONE) {
      return this
    }
    if (this == ONE) {
      return value
    }
    return multiply(this.ints, value.ints)
  }

  override fun multiply(value: Long): UInt256 {
    if (value == 0L || isZero()) {
      return ZERO
    }
    if (value == 1L) {
      return this
    }
    if (value < 0) {
      throw ArithmeticException("multiply unsigned by negative")
    }
    val other = UInt256(value)
    if (this == ONE) {
      return other
    }
    return multiply(this.ints, other.ints)
  }

  override fun multiplyMod(value: UInt256, modulus: UInt256): UInt256 {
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
      toUnsignedBigInteger()
        .multiply(value.toUnsignedBigInteger())
        .mod(modulus.toUnsignedBigInteger()),
    )
  }

  override fun multiplyMod(value: Long, modulus: UInt256): UInt256 {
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
      toUnsignedBigInteger()
        .multiply(BigInteger.valueOf(value))
        .mod(modulus.toUnsignedBigInteger()),
    )
  }

  override fun multiplyMod(value: Long, modulus: Long): UInt256 {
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
      toUnsignedBigInteger()
        .multiply(BigInteger.valueOf(value))
        .mod(BigInteger.valueOf(modulus)),
    )
  }

  override fun divide(value: UInt256): UInt256 {
    if (value.isZero()) {
      throw ArithmeticException("divide by zero")
    }
    if (value == ONE) {
      return this
    }
    return valueOf(toUnsignedBigInteger().divide(value.toUnsignedBigInteger()))
  }

  override fun divide(value: Long): UInt256 {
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
    return valueOf(toUnsignedBigInteger().divide(BigInteger.valueOf(value)))
  }

  fun sdiv0(divisor: UInt256): UInt256 {
    if (divisor.isZero()) {
      return ZERO
    } else {
      val result = this.toSignedBigInteger().divide(divisor.toSignedBigInteger())
      var resultBytes = Bytes.wrap(result.toByteArray())
      if (resultBytes.size() > 32) {
        resultBytes = resultBytes.slice(resultBytes.size() - 32, 32)
      }
      return fromBytes(
        Bytes32.leftPad(resultBytes, if (result.signum() < 0) 0xFF.toByte() else 0x00),
      )
    }
  }

  override fun divideCeil(value: UInt256): UInt256 =
    this.divide(value).add(if (this.mod(value).isZero()) 0 else 1)

  override fun divideCeil(value: Long): UInt256 =
    this.divide(value).add(if (this.mod(value).isZero()) 0 else 1)

  override fun pow(exponent: UInt256): UInt256 =
    valueOf(toUnsignedBigInteger().modPow(exponent.toUnsignedBigInteger(), P_2_256))

  override fun pow(exponent: Long): UInt256 =
    valueOf(toUnsignedBigInteger().modPow(BigInteger.valueOf(exponent), P_2_256))

  override fun mod(modulus: UInt256): UInt256 {
    if (modulus.isZero()) {
      throw ArithmeticException("mod by zero")
    }
    return valueOf(toUnsignedBigInteger().mod(modulus.toUnsignedBigInteger()))
  }

  override fun mod(modulus: Long): UInt256 {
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
      // Mask the byte at d to only include the s right-most bits
      result[INTS_SIZE - 1 - d] = this.ints[INTS_SIZE - 1 - d] and (-0x1 shl s).inv()
      if (d != 0) {
        result[INTS_SIZE - 1] = this.ints[INTS_SIZE - 1]
      }
      return UInt256(result)
    }
    return valueOf(toUnsignedBigInteger().mod(BigInteger.valueOf(modulus)))
  }

  override fun mod0(modulus: UInt256): UInt256 {
    if (modulus == ZERO) {
      return ZERO
    }
    return mod(modulus)
  }

  /**
   * Returns a value that is the `(this signed mod modulus)`, or 0 if modulus is 0.
   */
  fun smod0(modulus: UInt256): UInt256 {
    if (modulus == ZERO) {
      return ZERO
    }

    val bi = this.toSignedBigInteger()
    var result = bi.abs().mod(modulus.toSignedBigInteger().abs())

    if (bi.signum() < 0) {
      result = result.negate()
    }

    var resultBytes = Bytes.wrap(result.toByteArray())
    if (resultBytes.size() > 32) {
      resultBytes = resultBytes.slice(resultBytes.size() - 32, 32)
    }

    return fromBytes(
      Bytes32.leftPad(resultBytes, if (result.signum() < 0) 0xFF.toByte() else 0x00),
    )
  }

  override fun mod0(modulus: Long): UInt256 {
    if (modulus == 0L) {
      return ZERO
    }
    if (modulus < 0) {
      throw ArithmeticException("mod by negative")
    }
    return mod(modulus)
  }

  /** Return a bit-wise AND of this value and the supplied value. */
  fun and(value: UInt256): UInt256 {
    val result = IntArray(INTS_SIZE)
    for (i in INTS_SIZE - 1 downTo 0) {
      result[i] = this.ints[i] and value.ints[i]
    }
    return UInt256(result)
  }

  /** Return a bit-wise AND of this value and the supplied bytes. */
  override fun and(other: Bytes32): UInt256 {
    val result = IntArray(INTS_SIZE)
    var i = INTS_SIZE - 1
    var j = 28
    while (i >= 0) {
      var o = (other.get(j).toInt() and 0xFF) shl 24
      o = o or ((other.get(j + 1).toInt() and 0xFF) shl 16)
      o = o or ((other.get(i + 2).toInt() and 0xFF) shl 8)
      o = o or (other.get(i + 3).toInt() and 0xFF)
      result[i] = this.ints[i] and o
      --i
      j -= 4
    }
    return UInt256(result)
  }

  /** Return a bit-wise OR of this value and the supplied value. */
  fun or(value: UInt256): UInt256 {
    val result = IntArray(INTS_SIZE)
    for (i in INTS_SIZE - 1 downTo 0) {
      result[i] = this.ints[i] or value.ints[i]
    }
    return UInt256(result)
  }

  /** Return a bit-wise OR of this value and the supplied bytes. */
  override fun or(other: Bytes32): UInt256 {
    val result = IntArray(INTS_SIZE)
    var i = INTS_SIZE - 1
    var j = 28
    while (i >= 0) {
      result[i] = this.ints[i] or ((other.get(j).toInt() and 0xFF) shl 24)
      result[i] = result[i] or ((other.get(j + 1).toInt() and 0xFF) shl 16)
      result[i] = result[i] or ((other.get(j + 2).toInt() and 0xFF) shl 8)
      result[i] = result[i] or (other.get(j + 3).toInt() and 0xFF)
      --i
      j -= 4
    }
    return UInt256(result)
  }

  /** Return a bit-wise XOR of this value and the supplied value. */
  fun xor(value: UInt256): UInt256 {
    val result = IntArray(INTS_SIZE)
    for (i in INTS_SIZE - 1 downTo 0) {
      result[i] = this.ints[i] xor value.ints[i]
    }
    return UInt256(result)
  }

  /** Return a bit-wise XOR of this value and the supplied bytes. */
  override fun xor(other: Bytes32): UInt256 {
    val result = IntArray(INTS_SIZE)
    var i = INTS_SIZE - 1
    var j = 28
    while (i >= 0) {
      result[i] = this.ints[i] xor ((other.get(j).toInt() and 0xFF) shl 24)
      result[i] = result[i] xor ((other.get(j + 1).toInt() and 0xFF) shl 16)
      result[i] = result[i] xor ((other.get(j + 2).toInt() and 0xFF) shl 8)
      result[i] = result[i] xor (other.get(j + 3).toInt() and 0xFF)
      --i
      j -= 4
    }
    return UInt256(result)
  }

  /** Return a bit-wise NOT of this value. */
  override fun not(): UInt256 {
    val result = IntArray(INTS_SIZE)
    for (i in INTS_SIZE - 1 downTo 0) {
      result[i] = this.ints[i].inv()
    }
    return UInt256(result)
  }

  /** Shift all bits in this value to the right. */
  override fun shiftRight(distance: Int): UInt256 {
    if (distance == 0) {
      return this
    }
    if (distance >= 256) {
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
    return UInt256(result)
  }

  /** Shift all bits in this value to the left. */
  override fun shiftLeft(distance: Int): UInt256 {
    if (distance == 0) {
      return this
    }
    if (distance >= 256) {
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
    return UInt256(result)
  }

  override fun equals(other: Any?): Boolean {
    if (other === this) {
      return true
    }
    if (other is UInt256) {
      for (i in 0 until INTS_SIZE) {
        if (this.ints[i] != other.ints[i]) {
          return false
        }
      }
      return true
    }
    if (other is Bytes) {
      if (this.size() != other.size()) {
        return false
      }
      for (i in 0 until size()) {
        if (this.get(i) != other.get(i)) {
          return false
        }
      }
      return true
    }
    return false
  }

  internal fun computeHashcode(): Int {
    var result = 1
    for (i in 0 until size()) {
      result = 31 * result + get(i)
    }
    return result
  }

  override fun hashCode(): Int {
    if (this.hashCodeValue == null) {
      this.hashCodeValue = computeHashcode()
    }
    return this.hashCodeValue!!
  }

  override fun fitsInt(): Boolean {
    for (i in 0 until INTS_SIZE - 1) {
      if (this.ints[i] != 0) {
        return false
      }
    }
    // Lastly, the left-most byte of the int must not start with a 1.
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

  override fun get(i: Int): Byte {
    val whichInt = i / 4
    val whichIndex = 3 - i % 4
    return ((this.ints[whichInt] shr (8 * whichIndex)) and 0xFF).toByte()
  }

  override fun copy(): Bytes32 = toBytes()

  override fun toLong(): Long {
    if (!fitsLong()) {
      throw ArithmeticException("Value does not fit a 8 byte long")
    }
    return ((this.ints[INTS_SIZE - 2].toLong()) shl 32) or
      ((this.ints[INTS_SIZE - 1].toLong()) and LONG_MASK)
  }

  override fun toString(): String = toHexString()

  override fun toUInt256(): UInt256 = this

  private fun toByteArray(): ByteArray = byteArrayOf(
    (ints[0] shr 24).toByte(),
    (ints[0] shr 16).toByte(),
    (ints[0] shr 8).toByte(),
    (ints[0]).toByte(),
    (ints[1] shr 24).toByte(),
    (ints[1] shr 16).toByte(),
    (ints[1] shr 8).toByte(),
    (ints[1]).toByte(),
    (ints[2] shr 24).toByte(),
    (ints[2] shr 16).toByte(),
    (ints[2] shr 8).toByte(),
    (ints[2]).toByte(),
    (ints[3] shr 24).toByte(),
    (ints[3] shr 16).toByte(),
    (ints[3] shr 8).toByte(),
    (ints[3]).toByte(),
    (ints[4] shr 24).toByte(),
    (ints[4] shr 16).toByte(),
    (ints[4] shr 8).toByte(),
    (ints[4]).toByte(),
    (ints[5] shr 24).toByte(),
    (ints[5] shr 16).toByte(),
    (ints[5] shr 8).toByte(),
    (ints[5]).toByte(),
    (ints[6] shr 24).toByte(),
    (ints[6] shr 16).toByte(),
    (ints[6] shr 8).toByte(),
    (ints[6]).toByte(),
    (ints[7] shr 24).toByte(),
    (ints[7] shr 16).toByte(),
    (ints[7] shr 8).toByte(),
    (ints[7]).toByte(),
  )

  override fun slice(i: Int, length: Int): Bytes = toBytes().slice(i, length)

  override fun mutableCopy(): MutableBytes32 = MutableBytes32.wrap(toByteArray())

  override fun toBytes(): Bytes32 = Bytes32.wrap(toByteArray())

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
    return 256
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

  override fun max(): UInt256 = MAX_VALUE
}
