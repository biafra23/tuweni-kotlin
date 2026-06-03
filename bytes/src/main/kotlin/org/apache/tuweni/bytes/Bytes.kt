// Copyright The Tuweni Authors
// SPDX-License-Identifier: Apache-2.0
package org.apache.tuweni.bytes

import io.netty.buffer.ByteBuf
import io.vertx.core.buffer.Buffer
import java.io.IOException
import java.io.UncheckedIOException
import java.math.BigInteger
import java.nio.BufferOverflowException
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.ReadOnlyBufferException
import java.security.MessageDigest
import java.security.SecureRandom
import java.util.Base64
import java.util.Random

/**
 * A value made of bytes.
 *
 * This interface makes no thread-safety guarantee, and a [Bytes] value is generally not
 * thread safe. However, specific implementations may be thread-safe. For instance, the value
 * returned by [copy] is guaranteed to be thread-safe as it is immutable.
 */
interface Bytes : Comparable<Bytes> {

  companion object {

    /** The empty value (with 0 bytes). */
    @JvmField
    val EMPTY: Bytes = wrap(ByteArray(0))

    /**
     * Wrap the provided byte array as a [Bytes] value.
     *
     * Note that value is not copied and thus any future update to `value` will be reflected
     * in the returned value.
     */
    @JvmStatic
    fun wrap(value: ByteArray): Bytes = wrap(value, 0, value.size)

    /**
     * Wrap a slice of a byte array as a [Bytes] value.
     */
    @JvmStatic
    fun wrap(value: ByteArray, offset: Int, length: Int): Bytes {
      Checks.checkNotNull(value)
      if (length == 32) {
        return ArrayWrappingBytes32(value, offset)
      }
      return ArrayWrappingBytes(value, offset, length)
    }

    /** Wrap the provided byte array as a [Bytes] value, encrypted in memory. */
    @JvmStatic
    fun secure(value: ByteArray): Bytes = secure(value, 0, value.size)

    /** Wrap a slice of a byte array as a [Bytes] value, encrypted in memory. */
    @JvmStatic
    fun secure(value: ByteArray, offset: Int, length: Int): Bytes {
      Checks.checkNotNull(value)
      return GuardedByteArrayBytes(value, offset, length)
    }

    /** Wrap a list of other values into a concatenated view. */
    @JvmStatic
    fun wrap(vararg values: Bytes): Bytes = ConcatenatedBytes.wrap(*values)

    /** Wrap a list of other values into a concatenated view. */
    @JvmStatic
    fun wrap(values: List<Bytes>): Bytes = ConcatenatedBytes.wrap(values)

    /** Create a value containing the concatenation of the values provided. */
    @JvmStatic
    fun concatenate(values: List<Bytes>): Bytes {
      if (values.size == 0) {
        return EMPTY
      }
      val size: Int =
        try {
          var s = 0
          for (v in values) {
            s = Math.addExact(s, v.size())
          }
          s
        } catch (e: ArithmeticException) {
          throw IllegalArgumentException("Combined length of values is too long (> Integer.MAX_VALUE)")
        }
      val result = MutableBytes.create(size)
      var offset = 0
      for (value in values) {
        value.copyTo(result, offset)
        offset += value.size()
      }
      return result
    }

    /** Create a value containing the concatenation of the values provided. */
    @JvmStatic
    fun concatenate(vararg values: Bytes): Bytes {
      if (values.isEmpty()) {
        return EMPTY
      }
      val size: Int =
        try {
          var s = 0
          for (v in values) {
            s = Math.addExact(s, v.size())
          }
          s
        } catch (e: ArithmeticException) {
          throw IllegalArgumentException("Combined length of values is too long (> Integer.MAX_VALUE)")
        }
      val result = MutableBytes.create(size)
      var offset = 0
      for (value in values) {
        value.copyTo(result, offset)
        offset += value.size()
      }
      return result
    }

    /** Wrap a full Vert.x [Buffer] as a [Bytes] value. */
    @JvmStatic
    fun wrapBuffer(buffer: Buffer): Bytes {
      Checks.checkNotNull(buffer)
      if (buffer.length() == 0) {
        return EMPTY
      }
      return BufferWrappingBytes(buffer)
    }

    /** Wrap a slice of a Vert.x [Buffer] as a [Bytes] value. */
    @JvmStatic
    fun wrapBuffer(buffer: Buffer, offset: Int, size: Int): Bytes {
      Checks.checkNotNull(buffer)
      if (size == 0) {
        return EMPTY
      }
      return BufferWrappingBytes(buffer, offset, size)
    }

    /** Wrap a full Netty [ByteBuf] as a [Bytes] value. */
    @JvmStatic
    fun wrapByteBuf(byteBuf: ByteBuf): Bytes {
      Checks.checkNotNull(byteBuf)
      if (byteBuf.capacity() == 0) {
        return EMPTY
      }
      return ByteBufWrappingBytes(byteBuf)
    }

    /** Wrap a slice of a Netty [ByteBuf] as a [Bytes] value. */
    @JvmStatic
    fun wrapByteBuf(byteBuf: ByteBuf, offset: Int, size: Int): Bytes {
      Checks.checkNotNull(byteBuf)
      if (size == 0) {
        return EMPTY
      }
      return ByteBufWrappingBytes(byteBuf, offset, size)
    }

    /** Wrap a full Java NIO [ByteBuffer] as a [Bytes] value. */
    @JvmStatic
    fun wrapByteBuffer(byteBuffer: ByteBuffer): Bytes {
      Checks.checkNotNull(byteBuffer)
      if (byteBuffer.limit() == 0) {
        return EMPTY
      }
      return ByteBufferWrappingBytes(byteBuffer)
    }

    /** Wrap a slice of a Java NIO [ByteBuffer] as a [Bytes] value. */
    @JvmStatic
    fun wrapByteBuffer(byteBuffer: ByteBuffer, offset: Int, size: Int): Bytes {
      Checks.checkNotNull(byteBuffer)
      if (size == 0) {
        return EMPTY
      }
      return ByteBufferWrappingBytes(byteBuffer, offset, size)
    }

    /** Create a value that contains the specified bytes in their specified order. */
    @JvmStatic
    fun of(vararg bytes: Byte): Bytes = wrap(bytes)

    /** Create a value that contains the specified bytes in their specified order. */
    @JvmStatic
    fun of(vararg bytes: Int): Bytes {
      val result = ByteArray(bytes.size)
      for (i in bytes.indices) {
        val b = bytes[i]
        Checks.checkArgument(
          b == (b.toByte().toInt() and 0xff),
          "%sth value %s does not fit a byte",
          i + 1,
          b,
        )
        result[i] = b.toByte()
      }
      return wrap(result)
    }

    /** Return a 2-byte value corresponding to the provided value interpreted as an unsigned short. */
    @JvmStatic
    fun ofUnsignedShort(value: Int): Bytes = ofUnsignedShort(value, ByteOrder.BIG_ENDIAN)

    /** Return a 2-byte value corresponding to the provided value interpreted as an unsigned short. */
    @JvmStatic
    fun ofUnsignedShort(value: Int, order: ByteOrder): Bytes {
      Checks.checkArgument(
        value >= 0 && value <= BytesValues.MAX_UNSIGNED_SHORT,
        "Value %s cannot be represented as an unsigned short (it is negative or too big)",
        value,
      )
      val res = ByteArray(2)
      if (order == ByteOrder.BIG_ENDIAN) {
        res[0] = ((value shr 8) and 0xFF).toByte()
        res[1] = (value and 0xFF).toByte()
      } else {
        res[0] = (value and 0xFF).toByte()
        res[1] = ((value shr 8) and 0xFF).toByte()
      }
      return wrap(res)
    }

    /** Return a 4-byte value corresponding to the provided value interpreted as an unsigned int. */
    @JvmStatic
    fun ofUnsignedInt(value: Long): Bytes = ofUnsignedInt(value, ByteOrder.BIG_ENDIAN)

    /** Return a 4-byte value corresponding to the provided value interpreted as an unsigned int. */
    @JvmStatic
    fun ofUnsignedInt(value: Long, order: ByteOrder): Bytes {
      Checks.checkArgument(
        value >= 0 && value <= BytesValues.MAX_UNSIGNED_INT,
        "Value %s cannot be represented as an unsigned int (it is negative or too big)",
        value,
      )
      val res = ByteArray(4)
      if (order == ByteOrder.BIG_ENDIAN) {
        res[0] = ((value shr 24) and 0xFFL).toByte()
        res[1] = ((value shr 16) and 0xFFL).toByte()
        res[2] = ((value shr 8) and 0xFFL).toByte()
        res[3] = (value and 0xFFL).toByte()
      } else {
        res[0] = (value and 0xFFL).toByte()
        res[1] = ((value shr 8) and 0xFFL).toByte()
        res[2] = ((value shr 16) and 0xFFL).toByte()
        res[3] = ((value shr 24) and 0xFFL).toByte()
      }
      return wrap(res)
    }

    /** Return an 8-byte value corresponding to the provided value interpreted as an unsigned long. */
    @JvmStatic
    fun ofUnsignedLong(value: Long): Bytes = ofUnsignedLong(value, ByteOrder.BIG_ENDIAN)

    /** Return an 8-byte value corresponding to the provided value interpreted as an unsigned long. */
    @JvmStatic
    fun ofUnsignedLong(value: Long, order: ByteOrder): Bytes {
      val res = ByteArray(8)
      if (order == ByteOrder.BIG_ENDIAN) {
        res[0] = ((value shr 56) and 0xFFL).toByte()
        res[1] = ((value shr 48) and 0xFFL).toByte()
        res[2] = ((value shr 40) and 0xFFL).toByte()
        res[3] = ((value shr 32) and 0xFFL).toByte()
        res[4] = ((value shr 24) and 0xFFL).toByte()
        res[5] = ((value shr 16) and 0xFFL).toByte()
        res[6] = ((value shr 8) and 0xFFL).toByte()
        res[7] = (value and 0xFFL).toByte()
      } else {
        res[0] = (value and 0xFFL).toByte()
        res[1] = ((value shr 8) and 0xFFL).toByte()
        res[2] = ((value shr 16) and 0xFFL).toByte()
        res[3] = ((value shr 24) and 0xFFL).toByte()
        res[4] = ((value shr 32) and 0xFFL).toByte()
        res[5] = ((value shr 40) and 0xFFL).toByte()
        res[6] = ((value shr 48) and 0xFFL).toByte()
        res[7] = ((value shr 56) and 0xFFL).toByte()
      }
      return wrap(res)
    }

    /**
     * Return the smallest bytes value whose bytes correspond to the provided long. That is, the
     * returned value may be of size less than 8 if the provided long has leading zero bytes.
     */
    @JvmStatic
    fun minimalBytes(value: Long): Bytes {
      if (value == 0L) {
        return EMPTY
      }

      val zeros = java.lang.Long.numberOfLeadingZeros(value)
      val resultBytes = 8 - (zeros / 8)

      val result = ByteArray(resultBytes)
      var shift = 0
      for (i in 0 until resultBytes) {
        result[resultBytes - i - 1] = ((value shr shift) and 0xFFL).toByte()
        shift += 8
      }
      return wrap(result)
    }

    /** Parse a hexadecimal string into a [Bytes] value. */
    @JvmStatic
    fun fromHexStringLenient(str: CharSequence): Bytes {
      Checks.checkNotNull(str)
      return BytesValues.fromHexString(str, -1, true)
    }

    /** Parse a hexadecimal string into a [Bytes] value of the provided size. */
    @JvmStatic
    fun fromHexStringLenient(str: CharSequence, destinationSize: Int): Bytes {
      Checks.checkNotNull(str)
      Checks.checkArgument(destinationSize >= 0, "Invalid negative destination size %s", destinationSize)
      return BytesValues.fromHexString(str, destinationSize, true)
    }

    /** Parse a hexadecimal string into a [Bytes] value. */
    @JvmStatic
    fun fromHexString(str: CharSequence): Bytes {
      Checks.checkNotNull(str)
      return BytesValues.fromHexString(str, -1, false)
    }

    /** Parse a hexadecimal string into a [Bytes] value. */
    @JvmStatic
    fun fromHexString(str: CharSequence, destinationSize: Int): Bytes {
      Checks.checkNotNull(str)
      Checks.checkArgument(destinationSize >= 0, "Invalid negative destination size %s", destinationSize)
      return BytesValues.fromHexString(str, destinationSize, false)
    }

    /** Parse a base 64 string into a [Bytes] value. */
    @JvmStatic
    fun fromBase64String(str: CharSequence): Bytes =
      wrap(Base64.getDecoder().decode(str.toString()))

    /** Generate random bytes. */
    @JvmStatic
    fun random(size: Int): Bytes = random(size, SecureRandom())

    /** Generate random bytes. */
    @JvmStatic
    fun random(size: Int, generator: Random): Bytes {
      val array = ByteArray(size)
      generator.nextBytes(array)
      return wrap(array)
    }

    /** Generate a bytes object filled with the same byte. */
    @JvmStatic
    fun repeat(b: Byte, size: Int): Bytes = ConstantBytesValue(b, size)

    /**
     * Splits a Bytes object into Bytes32 objects. If the last element is not exactly 32 bytes, it is
     * right padded with zeros.
     */
    @JvmStatic
    fun segment(bytes: Bytes): Array<Bytes32> {
      val segments = Math.ceil(bytes.size() / 32.0).toInt()
      val result = arrayOfNulls<Bytes32>(segments)
      for (i in 0 until segments) {
        result[i] = Bytes32.rightPad(bytes.slice(i * 32, Math.min(32, bytes.size() - i * 32)))
      }
      @Suppress("UNCHECKED_CAST")
      return result as Array<Bytes32>
    }
  }

  /** Provides the number of bytes this value represents. */
  fun size(): Int

  /** Retrieve a byte in this value. */
  fun get(i: Int): Byte

  /** Retrieve the 4 bytes starting at the provided index in this value as an integer. */
  fun getInt(i: Int): Int = getInt(i, ByteOrder.BIG_ENDIAN)

  /** Retrieve the 4 bytes starting at the provided index in this value as an integer. */
  fun getInt(i: Int, order: ByteOrder): Int {
    val size = size()
    Checks.checkElementIndex(i, size)
    if (i > (size - 4)) {
      throw IndexOutOfBoundsException(
        String.format(
          "Value of size %s has not enough bytes to read a 4 bytes int from index %s",
          size,
          i,
        ),
      )
    }

    var value = 0
    if (order == ByteOrder.BIG_ENDIAN) {
      value = value or ((get(i).toInt() and 0xFF) shl 24)
      value = value or ((get(i + 1).toInt() and 0xFF) shl 16)
      value = value or ((get(i + 2).toInt() and 0xFF) shl 8)
      value = value or (get(i + 3).toInt() and 0xFF)
    } else {
      value = value or ((get(i + 3).toInt() and 0xFF) shl 24)
      value = value or ((get(i + 2).toInt() and 0xFF) shl 16)
      value = value or ((get(i + 1).toInt() and 0xFF) shl 8)
      value = value or (get(i).toInt() and 0xFF)
    }
    return value
  }

  /** The value corresponding to interpreting these bytes as an integer. */
  fun toInt(): Int = toInt(ByteOrder.BIG_ENDIAN)

  /** The value corresponding to interpreting these bytes as an integer. */
  fun toInt(order: ByteOrder): Int {
    val numberZeros =
      if (order == ByteOrder.BIG_ENDIAN) numberOfLeadingZeroBytes() else numberOfTrailingZeroBytes()
    val size = size()
    val trmSize = size - numberZeros
    Checks.checkArgument(trmSize <= 4, "Value of size %s has more than 4 bytes", trmSize)
    if (trmSize == 0) {
      return 0
    }
    if (order == ByteOrder.BIG_ENDIAN) {
      var i = size
      i--
      var value = (get(i).toInt() and 0xFF)
      if (i - numberZeros == 0) {
        return value
      }
      i--
      value = value or ((get(i).toInt() and 0xFF) shl 8)
      if (i - numberZeros == 0) {
        return value
      }
      i--
      value = value or ((get(i).toInt() and 0xFF) shl 16)
      if (i - numberZeros == 0) {
        return value
      }
      i--
      return value or ((get(i).toInt() and 0xFF) shl 24)
    } else {
      var i = 0
      var value = (get(i).toInt() and 0xFF)
      i++
      if (i == trmSize) {
        return value
      }
      value = value or ((get(i).toInt() and 0xFF) shl 8)
      i++
      if (i == trmSize) {
        return value
      }
      value = value or ((get(i).toInt() and 0xFF) shl 16)
      i++
      if (i == trmSize) {
        return value
      }
      return value or ((get(i).toInt() and 0xFF) shl 24)
    }
  }

  /** Whether this value contains no bytes. */
  fun isEmpty(): Boolean = size() == 0

  /** Retrieves the 8 bytes starting at the provided index in this value as a long. */
  fun getLong(i: Int): Long = getLong(i, ByteOrder.BIG_ENDIAN)

  /** Retrieves the 8 bytes starting at the provided index in this value as a long. */
  fun getLong(i: Int, order: ByteOrder): Long {
    val size = size()
    Checks.checkElementIndex(i, size)
    if (i > (size - 8)) {
      throw IndexOutOfBoundsException(
        String.format(
          "Value of size %s has not enough bytes to read a 8 bytes long from index %s",
          size,
          i,
        ),
      )
    }

    var value: Long = 0
    if (order == ByteOrder.BIG_ENDIAN) {
      value = value or ((get(i).toLong() and 0xFF) shl 56)
      value = value or ((get(i + 1).toLong() and 0xFF) shl 48)
      value = value or ((get(i + 2).toLong() and 0xFF) shl 40)
      value = value or ((get(i + 3).toLong() and 0xFF) shl 32)
      value = value or ((get(i + 4).toLong() and 0xFF) shl 24)
      value = value or ((get(i + 5).toLong() and 0xFF) shl 16)
      value = value or ((get(i + 6).toLong() and 0xFF) shl 8)
      value = value or (get(i + 7).toLong() and 0xFF)
    } else {
      value = value or ((get(i + 7).toLong() and 0xFF) shl 56)
      value = value or ((get(i + 6).toLong() and 0xFF) shl 48)
      value = value or ((get(i + 5).toLong() and 0xFF) shl 40)
      value = value or ((get(i + 4).toLong() and 0xFF) shl 32)
      value = value or ((get(i + 3).toLong() and 0xFF) shl 24)
      value = value or ((get(i + 2).toLong() and 0xFF) shl 16)
      value = value or ((get(i + 1).toLong() and 0xFF) shl 8)
      value = value or (get(i).toLong() and 0xFF)
    }
    return value
  }

  /** The value corresponding to interpreting these bytes as a long. */
  fun toLong(): Long = toLong(ByteOrder.BIG_ENDIAN)

  /** The value corresponding to interpreting these bytes as a long. */
  fun toLong(order: ByteOrder): Long {
    val numberZeros =
      if (order == ByteOrder.BIG_ENDIAN) numberOfLeadingZeroBytes() else numberOfTrailingZeroBytes()
    val size = size()
    val trmSize = size - numberZeros
    Checks.checkArgument(trmSize <= 8, "Value of size %s has more than 8 bytes", trmSize)
    if (trmSize == 0) {
      return 0L
    }
    if (order == ByteOrder.BIG_ENDIAN) {
      var i = size
      i--
      var value: Long = (get(i).toLong() and 0xFF)
      if (i - numberZeros == 0) {
        return value
      }
      i--
      value = value or ((get(i).toLong() and 0xFF) shl 8)
      if (i - numberZeros == 0) {
        return value
      }
      i--
      value = value or ((get(i).toLong() and 0xFF) shl 16)
      if (i - numberZeros == 0) {
        return value
      }
      i--
      value = value or ((get(i).toLong() and 0xFF) shl 24)
      if (i - numberZeros == 0) {
        return value
      }
      i--
      value = value or ((get(i).toLong() and 0xFF) shl 32)
      if (i - numberZeros == 0) {
        return value
      }
      i--
      value = value or ((get(i).toLong() and 0xFF) shl 40)
      if (i - numberZeros == 0) {
        return value
      }
      i--
      value = value or ((get(i).toLong() and 0xFF) shl 48)
      if (i == 0) {
        return value
      }
      i--
      return value or ((get(i).toLong() and 0xFF) shl 56)
    } else {
      var i = 0
      var value: Long = (get(i).toLong() and 0xFF)
      i++
      if (i == trmSize) {
        return value
      }
      value = value or ((get(i).toLong() and 0xFF) shl 8)
      i++
      if (i == trmSize) {
        return value
      }
      value = value or ((get(i).toLong() and 0xFF) shl 16)
      i++
      if (i == trmSize) {
        return value
      }
      value = value or ((get(i).toLong() and 0xFF) shl 24)
      i++
      if (i == trmSize) {
        return value
      }
      value = value or ((get(i).toLong() and 0xFF) shl 32)
      i++
      if (i == trmSize) {
        return value
      }
      value = value or ((get(i).toLong() and 0xFF) shl 40)
      i++
      if (i == trmSize) {
        return value
      }
      value = value or ((get(i).toLong() and 0xFF) shl 48)
      i++
      if (i == trmSize) {
        return value
      }
      return value or ((get(i).toLong() and 0xFF) shl 56)
    }
  }

  /** The BigInteger corresponding to interpreting these bytes as a two's-complement signed integer. */
  fun toBigInteger(): BigInteger = toBigInteger(ByteOrder.BIG_ENDIAN)

  /** The BigInteger corresponding to interpreting these bytes as a two's-complement signed integer. */
  fun toBigInteger(order: ByteOrder): BigInteger {
    if (size() == 0) {
      return BigInteger.ZERO
    }
    return BigInteger(if (order == ByteOrder.BIG_ENDIAN) toArrayUnsafe() else reverse().toArrayUnsafe())
  }

  /** The BigInteger corresponding to interpreting these bytes as an unsigned integer. */
  fun toUnsignedBigInteger(): BigInteger = toUnsignedBigInteger(ByteOrder.BIG_ENDIAN)

  /** The BigInteger corresponding to interpreting these bytes as an unsigned integer. */
  fun toUnsignedBigInteger(order: ByteOrder): BigInteger =
    BigInteger(1, if (order == ByteOrder.BIG_ENDIAN) toArrayUnsafe() else reverse().toArrayUnsafe())

  /** Whether this value has only zero bytes. */
  fun isZero(): Boolean {
    for (i in size() - 1 downTo 0) {
      if (get(i) != 0.toByte()) return false
    }
    return true
  }

  /** Whether the bytes start with a zero bit value. */
  fun hasLeadingZero(): Boolean = size() > 0 && (get(0).toInt() and 0x80) == 0

  /**
   * Provides the number of zero bits preceding the highest-order ("leftmost") one-bit, or
   * `size() * 8` if all bits are zero.
   */
  fun numberOfLeadingZeros(): Int {
    val size = size()
    for (i in 0 until size) {
      val b = get(i)
      if (b == 0.toByte()) {
        continue
      }
      return (i * 8) + Integer.numberOfLeadingZeros(b.toInt() and 0xFF) - 3 * 8
    }
    return size * 8
  }

  /** Whether the bytes start with a zero byte value. */
  fun hasLeadingZeroByte(): Boolean = size() > 0 && get(0) == 0.toByte()

  /** Provides the number of leading zero bytes of the value. */
  fun numberOfLeadingZeroBytes(): Int {
    val size = size()
    for (i in 0 until size) {
      if (get(i) != 0.toByte()) {
        return i
      }
    }
    return size
  }

  /** Provides the number of trailing zero bytes of the value. */
  fun numberOfTrailingZeroBytes(): Int {
    val size = size()
    for (i in size downTo 1) {
      if (get(i - 1) != 0.toByte()) {
        return size - i
      }
    }
    return size
  }

  fun trimmedSize(): Int = trimmedSize(ByteOrder.BIG_ENDIAN)

  /** Provides the size of the trimmed value. */
  fun trimmedSize(order: ByteOrder): Int =
    size() - (if (order == ByteOrder.BIG_ENDIAN) numberOfLeadingZeroBytes() else numberOfTrailingZeroBytes())

  /**
   * Provides the number of bits following and including the highest-order ("leftmost") one-bit, or
   * zero if all bits are zero.
   */
  fun bitLength(): Int {
    val size = size()
    for (i in 0 until size) {
      val b = get(i)
      if (b == 0.toByte()) continue
      return (size * 8) - (i * 8) - (Integer.numberOfLeadingZeros(b.toInt() and 0xFF) - 3 * 8)
    }
    return 0
  }

  /** Return a bit-wise AND of these bytes and the supplied bytes. */
  fun and(other: Bytes): Bytes = and(other, MutableBytes.create(Math.max(size(), other.size())))

  /** Calculate a bit-wise AND of these bytes and the supplied bytes. */
  fun <T : MutableBytes> and(other: Bytes, result: T): T {
    Checks.checkNotNull(other)
    Checks.checkNotNull(result)
    val rSize = result.size()
    val offsetSelf = rSize - size()
    val offsetOther = rSize - other.size()
    for (i in 0 until rSize) {
      val b1: Byte = if (i < offsetSelf) 0x00 else get(i - offsetSelf)
      val b2: Byte = if (i < offsetOther) 0x00 else other.get(i - offsetOther)
      result.set(i, (b1.toInt() and b2.toInt()).toByte())
    }
    return result
  }

  /** Return a bit-wise OR of these bytes and the supplied bytes. */
  fun or(other: Bytes): Bytes = or(other, MutableBytes.create(Math.max(size(), other.size())))

  /** Calculate a bit-wise OR of these bytes and the supplied bytes. */
  fun <T : MutableBytes> or(other: Bytes, result: T): T {
    Checks.checkNotNull(other)
    Checks.checkNotNull(result)
    val rSize = result.size()
    val offsetSelf = rSize - size()
    val offsetOther = rSize - other.size()
    for (i in 0 until rSize) {
      val b1: Byte = if (i < offsetSelf) 0x00 else get(i - offsetSelf)
      val b2: Byte = if (i < offsetOther) 0x00 else other.get(i - offsetOther)
      result.set(i, (b1.toInt() or b2.toInt()).toByte())
    }
    return result
  }

  /** Return a bit-wise XOR of these bytes and the supplied bytes. */
  fun xor(other: Bytes): Bytes = xor(other, MutableBytes.create(Math.max(size(), other.size())))

  /** Calculate a bit-wise XOR of these bytes and the supplied bytes. */
  fun <T : MutableBytes> xor(other: Bytes, result: T): T {
    Checks.checkNotNull(other)
    Checks.checkNotNull(result)
    val rSize = result.size()
    val offsetSelf = rSize - size()
    val offsetOther = rSize - other.size()
    for (i in 0 until rSize) {
      val b1: Byte = if (i < offsetSelf) 0x00 else get(i - offsetSelf)
      val b2: Byte = if (i < offsetOther) 0x00 else other.get(i - offsetOther)
      result.set(i, (b1.toInt() xor b2.toInt()).toByte())
    }
    return result
  }

  /** Return a bit-wise NOT of these bytes. */
  fun not(): Bytes = not(MutableBytes.create(size()))

  /** Calculate a bit-wise NOT of these bytes. */
  fun <T : MutableBytes> not(result: T): T {
    Checks.checkNotNull(result)
    val rSize = result.size()
    val offsetSelf = rSize - size()
    for (i in 0 until rSize) {
      val b1: Byte = if (i < offsetSelf) 0x00 else get(i - offsetSelf)
      result.set(i, b1.toInt().inv().toByte())
    }
    return result
  }

  /** Shift all bits in this value to the right. */
  fun shiftRight(distance: Int): Bytes = shiftRight(distance, MutableBytes.create(size()))

  /** Shift all bits in this value to the right. */
  fun <T : MutableBytes> shiftRight(distance: Int, result: T): T {
    Checks.checkNotNull(result)
    val rSize = result.size()
    val offsetSelf = rSize - size()

    val d = distance / 8
    val s = distance % 8
    var resIdx = rSize - 1
    for (i in rSize - 1 - d downTo 0) {
      val res: Byte
      if (i < offsetSelf) {
        res = 0
      } else {
        val selfIdx = i - offsetSelf
        val leftSide = (get(selfIdx).toInt() and 0xFF) ushr s
        val rightSide = if (selfIdx == 0) 0 else (get(selfIdx - 1).toInt() shl (8 - s))
        res = (leftSide or rightSide).toByte()
      }
      result.set(resIdx, res)
      resIdx--
    }
    while (resIdx >= 0) {
      result.set(resIdx, 0.toByte())
      resIdx--
    }
    return result
  }

  /** Shift all bits in this value to the left. */
  fun shiftLeft(distance: Int): Bytes = shiftLeft(distance, MutableBytes.create(size()))

  /** Shift all bits in this value to the left. */
  fun <T : MutableBytes> shiftLeft(distance: Int, result: T): T {
    Checks.checkNotNull(result)
    val size = size()
    val rSize = result.size()
    val offsetSelf = rSize - size

    val d = distance / 8
    val s = distance % 8
    var resIdx = 0
    for (i in d until rSize) {
      val res: Byte
      if (i < offsetSelf) {
        res = 0
      } else {
        val selfIdx = i - offsetSelf
        val leftSide = get(selfIdx).toInt() shl s
        val rightSide = if (selfIdx == size - 1) 0 else ((get(selfIdx + 1).toInt() and 0xFF) ushr (8 - s))
        res = (leftSide or rightSide).toByte()
      }
      result.set(resIdx, res)
      resIdx++
    }
    while (resIdx < rSize) {
      result.set(resIdx, 0.toByte())
      resIdx++
    }
    return result
  }

  /** Create a new value representing (a view of) a slice of the bytes of this value. */
  fun slice(i: Int): Bytes {
    if (i == 0) {
      return this
    }
    val size = size()
    if (i >= size) {
      return EMPTY
    }
    return slice(i, size - i)
  }

  /** Create a new value representing (a view of) a slice of the bytes of this value. */
  fun slice(i: Int, length: Int): Bytes

  /**
   * Return a value equivalent to this one but guaranteed to 1) be deeply immutable (i.e. the
   * underlying value will be immutable) and 2) to not retain more bytes than exposed by the value.
   */
  fun copy(): Bytes

  /** Return a new mutable value initialized with the content of this value. */
  fun mutableCopy(): MutableBytes

  /** Copy the bytes of this value to the provided mutable one, which must have the same size. */
  fun copyTo(destination: MutableBytes) {
    Checks.checkNotNull(destination)
    Checks.checkArgument(
      destination.size() == size(),
      "Cannot copy %s bytes to destination of non-equal size %s",
      size(),
      destination.size(),
    )
    copyTo(destination, 0)
  }

  /** Copy the bytes of this value to the provided mutable one from a particular offset. */
  fun copyTo(destination: MutableBytes, destinationOffset: Int) {
    Checks.checkNotNull(destination)
    val size = size()
    if (size == 0) {
      return
    }
    Checks.checkElementIndex(destinationOffset, destination.size())
    Checks.checkArgument(
      destination.size() - destinationOffset >= size,
      "Cannot copy %s bytes, destination has only %s bytes from index %s",
      size,
      destination.size() - destinationOffset,
      destinationOffset,
    )
    destination.set(destinationOffset, this)
  }

  /** Append the bytes of this value to the [ByteBuffer]. */
  @Throws(BufferOverflowException::class, ReadOnlyBufferException::class)
  fun appendTo(byteBuffer: ByteBuffer) {
    Checks.checkNotNull(byteBuffer)
    for (i in 0 until size()) {
      byteBuffer.put(get(i))
    }
  }

  /** Append the bytes of this value to the provided Vert.x [Buffer]. */
  fun appendTo(buffer: Buffer) {
    Checks.checkNotNull(buffer)
    for (i in 0 until size()) {
      buffer.appendByte(get(i))
    }
  }

  /** Append this value as a sequence of hexadecimal characters. */
  fun <T : Appendable> appendHexTo(appendable: T): T {
    try {
      appendable.append(toFastHex(false))
      return appendable
    } catch (e: IOException) {
      throw UncheckedIOException(e)
    }
  }

  fun toFastHex(prefix: Boolean): String {
    val offset = if (prefix) 2 else 0
    val resultSize = (size() * 2) + offset
    val result = CharArray(resultSize)
    if (prefix) {
      result[0] = '0'
      result[1] = 'x'
    }
    for (i in 0 until size()) {
      val b = get(i)
      val pos = i * 2
      result[pos + offset] = AbstractBytes.HEX_CODE_AS_STRING[(b.toInt() shr 4) and 15]
      result[pos + offset + 1] = AbstractBytes.HEX_CODE_AS_STRING[b.toInt() and 15]
    }
    return String(result)
  }

  /** Return the number of bytes in common between this set of bytes and another. */
  fun commonPrefixLength(other: Bytes): Int {
    Checks.checkNotNull(other)
    val ourSize = size()
    val otherSize = other.size()
    var i = 0
    while (i < ourSize && i < otherSize && get(i) == other.get(i)) {
      i++
    }
    return i
  }

  /** Return a slice over the common prefix between this set of bytes and another. */
  fun commonPrefix(other: Bytes): Bytes = slice(0, commonPrefixLength(other))

  /** Return a slice of representing the same value but without any leading zero bytes. */
  fun trimLeadingZeros(): Bytes {
    val size = size()
    for (i in 0 until size) {
      if (get(i) != 0.toByte()) {
        return slice(i)
      }
    }
    return EMPTY
  }

  /** Return a slice of representing the same value but without any trailing zero bytes. */
  fun trimTrailingZeros(): Bytes {
    val size = size()
    for (i in size - 1 downTo 0) {
      if (get(i) != 0.toByte()) {
        return slice(0, i + 1)
      }
    }
    return EMPTY
  }

  /** Update the provided message digest with the bytes of this value. */
  fun update(digest: MessageDigest) {
    Checks.checkNotNull(digest)
    digest.update(toArrayUnsafe())
  }

  /** Computes the reverse array of bytes of the current bytes. */
  fun reverse(): Bytes {
    val reverse = ByteArray(size())
    for (i in 0 until size()) {
      reverse[size() - i - 1] = get(i)
    }
    return wrap(reverse)
  }

  /** Extract the bytes of this value into a byte array. */
  fun toArray(): ByteArray = toArray(ByteOrder.BIG_ENDIAN)

  /** Extract the bytes of this value into a byte array. */
  fun toArray(byteOrder: ByteOrder): ByteArray {
    val size = size()
    val array = ByteArray(size)
    if (byteOrder == ByteOrder.BIG_ENDIAN) {
      for (i in 0 until size) {
        array[i] = get(i)
      }
    } else {
      for (i in 0 until size()) {
        array[size() - i - 1] = get(i)
      }
    }
    return array
  }

  /** Get the bytes represented by this value as byte array. */
  fun toArrayUnsafe(): ByteArray = toArray()

  /** Provides this value represented as hexadecimal, starting with "0x". */
  fun toHexString(): String = toFastHex(true)

  /** Provides this value represented as hexadecimal, with no prefix. */
  fun toUnprefixedHexString(): String = toFastHex(false)

  fun toEllipsisHexString(): String {
    val size = size()
    if (size < 6) {
      return toHexString()
    }
    val result = CharArray(12)
    result[0] = '0'
    result[1] = 'x'
    for (i in 0 until 2) {
      val b = get(i)
      val pos = (i * 2) + 2
      result[pos] = AbstractBytes.HEX_CODE_AS_STRING[(b.toInt() shr 4) and 15]
      result[pos + 1] = AbstractBytes.HEX_CODE_AS_STRING[b.toInt() and 15]
    }
    result[6] = '.'
    result[7] = '.'
    for (i in 0 until 2) {
      val b = get(i + size - 2)
      val pos = (i * 2) + 8
      result[pos] = AbstractBytes.HEX_CODE_AS_STRING[(b.toInt() shr 4) and 15]
      result[pos + 1] = AbstractBytes.HEX_CODE_AS_STRING[b.toInt() and 15]
    }
    return String(result)
  }

  /** Provides this value represented as a minimal hexadecimal string (without any leading zero). */
  fun toShortHexString(): String {
    val hex = toFastHex(false)
    var i = 0
    while (i < hex.length && hex[i] == '0') {
      i++
    }
    return "0x" + hex.substring(i)
  }

  /**
   * Provides this value represented as a minimal hexadecimal string (without any leading zero,
   * except if it's valued zero or empty, in which case it returns 0x0).
   */
  fun toQuantityHexString(): String {
    if (EMPTY == this) {
      return "0x0"
    }
    val hex = toFastHex(false)
    var i = 0
    while (i < hex.length - 1 && hex[i] == '0') {
      i++
    }
    return "0x" + hex.substring(i)
  }

  /** Provides this value represented as base 64. */
  fun toBase64String(): String = Base64.getEncoder().encodeToString(toArrayUnsafe())

  override fun compareTo(other: Bytes): Int {
    Checks.checkNotNull(other)

    val bitLength = bitLength()
    val sizeCmp = bitLength.compareTo(other.bitLength())
    if (sizeCmp != 0) {
      return sizeCmp
    }
    if (bitLength == 0) {
      return 0
    }
    for (i in 0 until size()) {
      val cmp = (get(i).toInt() and 0xff).compareTo(other.get(i).toInt() and 0xff)
      if (cmp != 0) {
        return cmp
      }
    }
    return 0
  }
}
