// Copyright The Tuweni Authors
// SPDX-License-Identifier: Apache-2.0
package org.apache.tuweni.rlp

import org.apache.tuweni.bytes.Bytes
import java.math.BigInteger
import java.nio.BufferOverflowException
import java.nio.ByteBuffer
import java.nio.ReadOnlyBufferException
import java.nio.charset.StandardCharsets
import java.util.function.BiConsumer
import java.util.function.Consumer
import java.util.function.Function

/** Recursive Length Prefix (RLP) encoding and decoding. */
class RLP private constructor() {
  companion object {
    private val EMPTY_VALUE: ByteArray = byteArrayOf(0x80.toByte())

    /**
     * Encode values to a [Bytes] value.
     *
     * Important: this method does not write any list prefix to the result. If you are writing a RLP
     * encoded list of values, you usually want to use [encodeList].
     *
     * @param fn A consumer that will be provided with a [RLPWriter] that can consume values.
     * @return The RLP encoding in a [Bytes] value.
     */
    @JvmStatic
    fun encode(fn: Consumer<RLPWriter>): Bytes {
      val writer = BytesRLPWriter()
      fn.accept(writer)
      return writer.toBytes()
    }

    /**
     * Encode values to a [ByteBuffer].
     *
     * Important: this method does not write any list prefix to the result. If you are writing a RLP
     * encoded list of values, you usually want to use [encodeList].
     *
     * @param buffer The buffer to write into, starting from its current position.
     * @param fn A consumer that will be provided with a [RLPWriter] that can consume values.
     * @param T The type of the buffer.
     * @return The buffer.
     * @throws BufferOverflowException If the writer attempts to write more than the provided buffer
     *   can hold.
     * @throws ReadOnlyBufferException If the provided buffer is read-only.
     */
    @JvmStatic
    fun <T : ByteBuffer> encodeTo(buffer: T, fn: Consumer<RLPWriter>): T {
      val writer = ByteBufferRLPWriter(buffer)
      fn.accept(writer)
      return buffer
    }

    /**
     * Encode a list of values to a [Bytes] value.
     *
     * @param fn A consumer that will be provided with a [RLPWriter] that can consume values.
     * @return The RLP encoding in a [Bytes] value.
     */
    @JvmStatic
    fun encodeList(fn: Consumer<RLPWriter>): Bytes {
      val writer = BytesRLPWriter()
      writer.writeList(fn)
      return writer.toBytes()
    }

    /**
     * Encode a list of values to a [Bytes] value.
     *
     * @param elements A list of values to be encoded.
     * @param fn A consumer that will be provided with a [RLPWriter] and an element of the list.
     * @param T The type of the list elements.
     * @return The RLP encoding in a [Bytes] value.
     */
    @JvmStatic
    fun <T> encodeList(elements: List<T>, fn: BiConsumer<RLPWriter, T>): Bytes {
      val writer = BytesRLPWriter()
      writer.writeList(elements, fn)
      return writer.toBytes()
    }

    /**
     * Encode a list of values to a [ByteBuffer].
     *
     * @param buffer The buffer to write into, starting from its current position.
     * @param fn A consumer that will be provided with a [RLPWriter] that can consume values.
     * @param T The type of the buffer.
     * @return The buffer.
     * @throws BufferOverflowException If the writer attempts to write more than the provided buffer
     *   can hold.
     * @throws ReadOnlyBufferException If the provided buffer is read-only.
     */
    @JvmStatic
    fun <T : ByteBuffer> encodeListTo(buffer: T, fn: Consumer<RLPWriter>): T {
      val writer = ByteBufferRLPWriter(buffer)
      writer.writeList(fn)
      return buffer
    }

    /**
     * Encode a value to a [Bytes] value.
     *
     * @param value The value to encode.
     * @return The RLP encoding in a [Bytes] value.
     */
    @JvmStatic
    fun encodeValue(value: Bytes): Bytes = encodeValue(value.toArrayUnsafe())

    /**
     * Encode a value to a [Bytes] value.
     *
     * @param value The value to encode.
     * @return The RLP encoding in a [Bytes] value.
     */
    @JvmStatic
    fun encodeByteArray(value: ByteArray): Bytes = encodeValue(value)

    private fun encodeValue(value: ByteArray): Bytes {
      val maxSize = value.size + 5
      val buffer = ByteBuffer.allocate(maxSize)
      encodeByteArray(value, Consumer { bytes -> buffer.put(bytes) })
      return Bytes.wrap(buffer.array(), 0, buffer.position())
    }

    @JvmStatic
    internal fun encodeByteArray(value: ByteArray, appender: Consumer<ByteArray>) {
      val size = value.size
      if (size == 0) {
        appender.accept(EMPTY_VALUE)
        return
      }
      if (size == 1) {
        val b = value[0]
        if ((b.toInt() and 0xFF) <= 0x7f) {
          appender.accept(value)
          return
        }
      }
      appender.accept(encodeLength(size, 0x80))
      appender.accept(value)
    }

    /**
     * Encode a integer to a [Bytes] value.
     *
     * @param value The integer to encode.
     * @return The RLP encoding in a [Bytes] value.
     */
    @JvmStatic
    fun encodeInt(value: Int): Bytes = encodeLong(value.toLong())

    /**
     * Encode a long to a [Bytes] value.
     *
     * @param value The long to encode.
     * @return The RLP encoding in a [Bytes] value.
     */
    @JvmStatic
    fun encodeLong(value: Long): Bytes = Bytes.wrap(encodeNumber(value))

    @JvmStatic
    internal fun encodeNumber(value: Long): ByteArray {
      if (value == 0x00L) {
        return EMPTY_VALUE
      }
      if (value <= 0x7fL) {
        return byteArrayOf((value and 0xFFL).toByte())
      }
      return encodeLongBytes(value, 0x80)
    }

    private fun encodeLongBytes(value: Long, offset: Int): ByteArray {
      val zeros = java.lang.Long.numberOfLeadingZeros(value)
      val resultBytes = 8 - (zeros / 8)

      val encoded = ByteArray(resultBytes + 1)
      encoded[0] = ((offset + resultBytes) and 0xFF).toByte()

      var shift = 0
      for (i in 0 until resultBytes) {
        encoded[resultBytes - i] = ((value shr shift) and 0xFFL).toByte()
        shift += 8
      }
      return encoded
    }

    /**
     * Encode a big integer to a [Bytes] value.
     *
     * @param value The big integer to encode.
     * @return The RLP encoding in a [Bytes] value.
     */
    @JvmStatic
    fun encodeBigInteger(value: BigInteger): Bytes =
      encode(Consumer { writer -> writer.writeBigInteger(value) })

    /**
     * Encode a string to a [Bytes] value.
     *
     * @param str The string to encode.
     * @return The RLP encoding in a [Bytes] value.
     */
    @JvmStatic
    fun encodeString(str: String): Bytes = encodeByteArray(str.toByteArray(StandardCharsets.UTF_8))

    @JvmStatic
    internal fun encodeLength(length: Int, offset: Int): ByteArray {
      if (length <= 55) {
        return byteArrayOf(((offset + length) and 0xFF).toByte())
      }
      return encodeLongBytes(length.toLong(), offset + 55)
    }

    /**
     * Read and decode RLP from a [Bytes] value.
     *
     * Important: this method does not consume any list prefix from the source data. If you are
     * reading a RLP encoded list of values, you usually want to use [decodeList].
     *
     * @param source The RLP encoded bytes.
     * @param fn A function that will be provided a [RLPReader].
     * @param T The result type of the reading function.
     * @return The result from the reading function.
     */
    @JvmStatic
    fun <T> decode(source: Bytes, fn: Function<RLPReader, T>): T = decode(source, false, fn)

    /**
     * Read and decode RLP from a [Bytes] value.
     *
     * Important: this method does not consume any list prefix from the source data. If you are
     * reading a RLP encoded list of values, you usually want to use [decodeList].
     *
     * @param source The RLP encoded bytes.
     * @param lenient If `false`, an exception will be thrown if the value is not minimally encoded.
     * @param fn A function that will be provided a [RLPReader].
     * @param T The result type of the reading function.
     * @return The result from the reading function.
     */
    @JvmStatic
    fun <T> decode(source: Bytes, lenient: Boolean, fn: Function<RLPReader, T>): T =
      fn.apply(BytesRLPReader(source, lenient))

    /**
     * Read an RLP encoded list of values from a [Bytes] value.
     *
     * @param source The RLP encoded bytes.
     * @param fn A function that will be provided a [RLPReader].
     * @param T The result type of the reading function.
     * @return The result from the reading function.
     * @throws InvalidRLPEncodingException If there is an error decoding the RLP source.
     * @throws InvalidRLPTypeException If the first RLP value is not a list.
     */
    @JvmStatic
    fun <T> decodeList(source: Bytes, fn: Function<RLPReader, T>): T = decodeList(source, false, fn)

    /**
     * Read an RLP encoded list of values from a [Bytes] value.
     *
     * @param source The RLP encoded bytes.
     * @param lenient If `false`, an exception will be thrown if the value is not minimally encoded.
     * @param fn A function that will be provided a [RLPReader].
     * @param T The result type of the reading function.
     * @return The result from the reading function.
     * @throws InvalidRLPEncodingException If there is an error decoding the RLP source.
     * @throws InvalidRLPTypeException If the first RLP value is not a list.
     */
    @JvmStatic
    fun <T> decodeList(source: Bytes, lenient: Boolean, fn: Function<RLPReader, T>): T {
      require(!source.isEmpty()) { "source is empty" }
      return decode(source, lenient, Function { reader -> reader.readList(fn) })
    }

    /**
     * Read an RLP encoded list of values from a [Bytes] value, populating a mutable output list.
     *
     * @param source The RLP encoded bytes.
     * @param fn A function that will be provided a [RLPReader].
     * @return The list supplied to `fn`.
     * @throws InvalidRLPEncodingException If there is an error decoding the RLP source.
     * @throws InvalidRLPTypeException If the first RLP value is not a list.
     */
    @JvmStatic
    fun decodeToList(
      source: Bytes,
      fn: BiConsumer<RLPReader, MutableList<Any>>,
    ): MutableList<Any> = decodeToList(source, false, fn)

    /**
     * Read an RLP encoded list of values from a [Bytes] value, populating a mutable output list.
     *
     * @param source The RLP encoded bytes.
     * @param lenient If `false`, an exception will be thrown if the value is not minimally encoded.
     * @param fn A function that will be provided a [RLPReader].
     * @return The list supplied to `fn`.
     * @throws InvalidRLPEncodingException If there is an error decoding the RLP source.
     * @throws InvalidRLPTypeException If the first RLP value is not a list.
     */
    @JvmStatic
    fun decodeToList(
      source: Bytes,
      lenient: Boolean,
      fn: BiConsumer<RLPReader, MutableList<Any>>,
    ): MutableList<Any> {
      require(!source.isEmpty()) { "source is empty" }
      return decode(source, lenient, Function { reader -> reader.readList(fn) })
    }

    /**
     * Read a list of values from the RLP source, populating a list using a function interpreting
     * each value.
     *
     * @param source The RLP encoded bytes.
     * @param fn A function creating a new element of the list for each value in the RLP list.
     * @return The list supplied to `fn`.
     * @param T The type of the list elements.
     * @throws InvalidRLPEncodingException If there is an error decoding the RLP source.
     * @throws InvalidRLPTypeException If the first RLP value is not a list.
     */
    @JvmStatic
    fun <T> decodeToList(source: Bytes, fn: Function<RLPReader, T>): MutableList<T> =
      decodeToList(source, false, fn)

    /**
     * Read an RLP encoded list of values from a [Bytes] value, populating a mutable output list.
     *
     * @param source The RLP encoded bytes.
     * @param lenient If `false`, an exception will be thrown if the value is not minimally encoded.
     * @param fn A function creating a new element of the list for each value in the RLP list.
     * @param T The type of the list elements.
     * @return The list supplied to `fn`.
     * @throws InvalidRLPEncodingException If there is an error decoding the RLP source.
     * @throws InvalidRLPTypeException If the first RLP value is not a list.
     */
    @JvmStatic
    fun <T> decodeToList(
      source: Bytes,
      lenient: Boolean,
      fn: Function<RLPReader, T>,
    ): MutableList<T> {
      require(!source.isEmpty()) { "source is empty" }
      return decode(source, lenient, Function { reader -> reader.readListContents(fn) })
    }

    /**
     * Read an RLP encoded value from a [Bytes] value.
     *
     * @param source The RLP encoded bytes.
     * @return The bytes for the value.
     * @throws InvalidRLPEncodingException If there is an error decoding the RLP source.
     * @throws EndOfRLPException If there are no RLP values to read.
     */
    @JvmStatic
    fun decodeValue(source: Bytes): Bytes = decodeValue(source, false)

    /**
     * Read an RLP encoded value from a [Bytes] value.
     *
     * @param source The RLP encoded bytes.
     * @param lenient If `false`, an exception will be thrown if the value is not minimally encoded.
     * @return The bytes for the value.
     * @throws InvalidRLPEncodingException If there is an error decoding the RLP source.
     * @throws EndOfRLPException If there are no RLP values to read.
     */
    @JvmStatic
    fun decodeValue(source: Bytes, lenient: Boolean): Bytes =
      decode(source, lenient, Function { reader -> reader.readValue() })

    /**
     * Read an RLP encoded integer from a [Bytes] value.
     *
     * @param source The RLP encoded bytes.
     * @return An integer.
     * @throws InvalidRLPEncodingException If there is an error decoding the RLP source.
     */
    @JvmStatic
    fun decodeInt(source: Bytes): Int = decodeInt(source, false)

    /**
     * Read an RLP encoded integer from a [Bytes] value.
     *
     * @param source The RLP encoded bytes.
     * @param lenient If `false`, an exception will be thrown if the value is not minimally encoded.
     * @return An integer.
     * @throws InvalidRLPEncodingException If there is an error decoding the RLP source.
     */
    @JvmStatic
    fun decodeInt(source: Bytes, lenient: Boolean): Int {
      require(!source.isEmpty()) { "source is empty" }
      return decode(source, lenient, Function { reader -> reader.readInt() })
    }

    /**
     * Read an RLP encoded long from a [Bytes] value.
     *
     * @param source The RLP encoded bytes.
     * @return A long.
     * @throws InvalidRLPEncodingException If there is an error decoding the RLP source.
     */
    @JvmStatic
    fun decodeLong(source: Bytes): Long = decodeLong(source, false)

    /**
     * Read an RLP encoded long from a [Bytes] value.
     *
     * @param source The RLP encoded bytes.
     * @param lenient If `false`, an exception will be thrown if the value is not minimally encoded.
     * @return A long.
     * @throws InvalidRLPEncodingException If there is an error decoding the RLP source.
     */
    @JvmStatic
    fun decodeLong(source: Bytes, lenient: Boolean): Long {
      require(!source.isEmpty()) { "source is empty" }
      return decode(source, lenient, Function { reader -> reader.readLong() })
    }

    /**
     * Read an RLP encoded big integer from a [Bytes] value.
     *
     * @param source The RLP encoded bytes.
     * @return A [BigInteger].
     * @throws InvalidRLPEncodingException If there is an error decoding the RLP source.
     */
    @JvmStatic
    fun decodeBigInteger(source: Bytes): BigInteger = decodeBigInteger(source, false)

    /**
     * Read an RLP encoded big integer from a [Bytes] value.
     *
     * @param source The RLP encoded bytes.
     * @param lenient If `false`, an exception will be thrown if the value is not minimally encoded.
     * @return A [BigInteger].
     * @throws InvalidRLPEncodingException If there is an error decoding the RLP source.
     */
    @JvmStatic
    fun decodeBigInteger(source: Bytes, lenient: Boolean): BigInteger {
      require(!source.isEmpty()) { "source is empty" }
      return decode(source, lenient, Function { reader -> reader.readBigInteger() })
    }

    /**
     * Read an RLP encoded string from a [Bytes] value.
     *
     * @param source The RLP encoded bytes.
     * @return A string.
     * @throws InvalidRLPEncodingException If there is an error decoding the RLP source.
     */
    @JvmStatic
    fun decodeString(source: Bytes): String = decodeString(source, false)

    /**
     * Read an RLP encoded string from a [Bytes] value.
     *
     * @param source The RLP encoded bytes.
     * @param lenient If `false`, an exception will be thrown if the value is not minimally encoded.
     * @return A string.
     * @throws InvalidRLPEncodingException If there is an error decoding the RLP source.
     */
    @JvmStatic
    fun decodeString(source: Bytes, lenient: Boolean): String {
      require(!source.isEmpty()) { "source is empty" }
      return decode(source, lenient, Function { reader -> reader.readString() })
    }

    /**
     * Check if the [Bytes] value contains an RLP encoded list.
     *
     * @param value The value to check.
     * @return `true` if the value contains a list.
     */
    @JvmStatic
    fun isList(value: Bytes): Boolean {
      require(!value.isEmpty()) { "value is empty" }
      return decode(value, Function { reader -> reader.nextIsList() })
    }
  }
}
