// Copyright The Tuweni Authors
// SPDX-License-Identifier: Apache-2.0
package org.apache.tuweni.bytes

import io.netty.buffer.ByteBuf
import io.vertx.core.buffer.Buffer
import java.nio.ByteBuffer

/** A mutable [Bytes] value. */
interface MutableBytes : Bytes {

  companion object {

    /** The empty value (with 0 bytes). */
    @JvmField
    val EMPTY: MutableBytes = wrap(ByteArray(0))

    /** Create a new mutable byte value. */
    @JvmStatic
    fun create(size: Int): MutableBytes {
      if (size == 32) {
        return MutableBytes32.create()
      }
      return MutableArrayWrappingBytes(ByteArray(size))
    }

    /** Wrap a byte array in a [MutableBytes] value. */
    @JvmStatic
    fun wrap(value: ByteArray): MutableBytes {
      Checks.checkNotNull(value)
      return MutableArrayWrappingBytes(value)
    }

    /** Wrap a slice of a byte array as a [MutableBytes] value. */
    @JvmStatic
    fun wrap(value: ByteArray, offset: Int, length: Int): MutableBytes {
      Checks.checkNotNull(value)
      if (length == 32) {
        return MutableArrayWrappingBytes32(value, offset)
      }
      return MutableArrayWrappingBytes(value, offset, length)
    }

    /** Wrap a full Vert.x [Buffer] as a [MutableBytes] value. */
    @JvmStatic
    fun wrapBuffer(buffer: Buffer): MutableBytes {
      Checks.checkNotNull(buffer)
      if (buffer.length() == 0) {
        return EMPTY
      }
      return MutableBufferWrappingBytes(buffer)
    }

    /** Wrap a slice of a Vert.x [Buffer] as a [MutableBytes] value. */
    @JvmStatic
    fun wrapBuffer(buffer: Buffer, offset: Int, size: Int): MutableBytes {
      Checks.checkNotNull(buffer)
      if (size == 0) {
        return EMPTY
      }
      return MutableBufferWrappingBytes(buffer, offset, size)
    }

    /** Wrap a full Netty [ByteBuf] as a [MutableBytes] value. */
    @JvmStatic
    fun wrapByteBuf(byteBuf: ByteBuf): MutableBytes {
      Checks.checkNotNull(byteBuf)
      if (byteBuf.capacity() == 0) {
        return EMPTY
      }
      return MutableByteBufWrappingBytes(byteBuf)
    }

    /** Wrap a slice of a Netty [ByteBuf] as a [MutableBytes] value. */
    @JvmStatic
    fun wrapByteBuf(byteBuf: ByteBuf, offset: Int, size: Int): MutableBytes {
      Checks.checkNotNull(byteBuf)
      if (size == 0) {
        return EMPTY
      }
      return MutableByteBufWrappingBytes(byteBuf, offset, size)
    }

    /** Wrap a full Java NIO [ByteBuffer] as a [MutableBytes] value. */
    @JvmStatic
    fun wrapByteBuffer(byteBuffer: ByteBuffer): MutableBytes {
      Checks.checkNotNull(byteBuffer)
      if (byteBuffer.limit() == 0) {
        return EMPTY
      }
      return MutableByteBufferWrappingBytes(byteBuffer)
    }

    /** Wrap a slice of a Java NIO [ByteBuffer] as a [MutableBytes] value. */
    @JvmStatic
    fun wrapByteBuffer(byteBuffer: ByteBuffer, offset: Int, size: Int): MutableBytes {
      Checks.checkNotNull(byteBuffer)
      if (size == 0) {
        return EMPTY
      }
      return MutableByteBufferWrappingBytes(byteBuffer, offset, size)
    }

    /** Create a value that contains the specified bytes in their specified order. */
    @JvmStatic
    fun of(vararg bytes: Byte): MutableBytes = wrap(bytes)

    /** Create a value that contains the specified bytes in their specified order. */
    @JvmStatic
    fun of(vararg bytes: Int): MutableBytes {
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
  }

  /** Set a byte in this value. */
  fun set(i: Int, b: Byte)

  /** Set bytes in this value. */
  fun set(offset: Int, bytes: Bytes) {
    for (i in 0 until bytes.size()) {
      set(offset + i, bytes.get(i))
    }
  }

  /** Set the 4 bytes starting at the specified index to the specified integer value. */
  fun setInt(i: Int, value: Int) {
    val size = size()
    Checks.checkElementIndex(i, size)
    if (i > (size - 4)) {
      throw IndexOutOfBoundsException(
        String.format(
          "Value of size %s has not enough bytes to write a 4 bytes int from index %s",
          size,
          i,
        ),
      )
    }

    var idx = i
    set(idx, (value ushr 24).toByte())
    idx++
    set(idx, ((value ushr 16) and 0xFF).toByte())
    idx++
    set(idx, ((value ushr 8) and 0xFF).toByte())
    idx++
    set(idx, (value and 0xFF).toByte())
  }

  /** Set the 8 bytes starting at the specified index to the specified long value. */
  fun setLong(i: Int, value: Long) {
    val size = size()
    Checks.checkElementIndex(i, size)
    if (i > (size - 8)) {
      throw IndexOutOfBoundsException(
        String.format(
          "Value of size %s has not enough bytes to write a 8 bytes long from index %s",
          size,
          i,
        ),
      )
    }

    var idx = i
    set(idx, (value ushr 56).toByte())
    idx++
    set(idx, ((value ushr 48) and 0xFFL).toByte())
    idx++
    set(idx, ((value ushr 40) and 0xFFL).toByte())
    idx++
    set(idx, ((value ushr 32) and 0xFFL).toByte())
    idx++
    set(idx, ((value ushr 24) and 0xFFL).toByte())
    idx++
    set(idx, ((value ushr 16) and 0xFFL).toByte())
    idx++
    set(idx, ((value ushr 8) and 0xFFL).toByte())
    idx++
    set(idx, (value and 0xFFL).toByte())
  }

  /** Increments the value of the bytes by 1, treating the value as big endian. */
  fun increment(): MutableBytes {
    for (i in size() - 1 downTo 0) {
      if (get(i) == 0xFF.toByte()) {
        set(i, 0x00.toByte())
      } else {
        var currentValue = get(i)
        currentValue++
        set(i, currentValue)
        break
      }
    }
    return this
  }

  /** Decrements the value of the bytes by 1, treating the value as big endian. */
  fun decrement(): MutableBytes {
    for (i in size() - 1 downTo 0) {
      if (get(i) == 0x00.toByte()) {
        set(i, 0xFF.toByte())
      } else {
        var currentValue = get(i)
        currentValue--
        set(i, currentValue)
        break
      }
    }
    return this
  }

  /** Create a mutable slice of the bytes of this value. */
  fun mutableSlice(i: Int, length: Int): MutableBytes

  /** Fill all the bytes of this value with the specified byte. */
  fun fill(b: Byte) {
    val size = size()
    for (i in 0 until size) {
      set(i, b)
    }
  }

  /** Set all bytes in this value to 0. */
  fun clear() {
    fill(0.toByte())
  }
}
