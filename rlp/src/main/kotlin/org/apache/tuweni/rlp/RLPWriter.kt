// Copyright The Tuweni Authors
// SPDX-License-Identifier: Apache-2.0
package org.apache.tuweni.rlp

import org.apache.tuweni.bytes.Bytes
import org.apache.tuweni.units.bigints.UInt256
import java.math.BigInteger
import java.nio.charset.StandardCharsets
import java.util.function.BiConsumer
import java.util.function.Consumer

/** A writer for encoding values to RLP. */
interface RLPWriter {

  /**
   * Append an already RLP encoded value.
   *
   * Note that this method **may not** validate that `value` is a valid RLP sequence. Appending an
   * invalid RLP sequence will cause the entire RLP encoding produced by this writer to also be
   * invalid.
   *
   * @param value The RLP encoded bytes to append.
   */
  fun writeRLP(value: Bytes)

  /**
   * Encode a [Bytes] value to RLP.
   *
   * @param value The byte array to encode.
   */
  fun writeValue(value: Bytes)

  /**
   * Encode a byte array to RLP.
   *
   * @param value The byte array to encode.
   */
  fun writeByteArray(value: ByteArray) {
    writeValue(Bytes.wrap(value))
  }

  /**
   * Encode a byte to RLP.
   *
   * @param value The byte value to encode.
   */
  fun writeByte(value: Byte) {
    writeValue(Bytes.of(value))
  }

  /**
   * Write an integer to the output.
   *
   * @param value The integer to write.
   */
  fun writeInt(value: Int) {
    writeLong(value.toLong())
  }

  /**
   * Write a long to the output.
   *
   * @param value The long value to write.
   */
  fun writeLong(value: Long)

  /**
   * Write a [UInt256] to the output.
   *
   * @param value The [UInt256] value to write.
   */
  fun writeUInt256(value: UInt256) {
    writeValue(value.toMinimalBytes())
  }

  /**
   * Write a big integer to the output.
   *
   * @param value The integer to write.
   */
  fun writeBigInteger(value: BigInteger) {
    if (value.signum() == 0) {
      writeInt(0)
      return
    }
    val byteArray = value.toByteArray()
    if (byteArray[0].toInt() == 0) {
      writeValue(Bytes.wrap(byteArray).slice(1))
    } else {
      writeByteArray(byteArray)
    }
  }

  /**
   * Write a string to the output.
   *
   * @param str The string to write.
   */
  fun writeString(str: String) {
    writeByteArray(str.toByteArray(StandardCharsets.UTF_8))
  }

  /**
   * Write a list of values.
   *
   * @param fn A consumer that will be provided with a [RLPWriter] that can consume values.
   */
  fun writeList(fn: Consumer<RLPWriter>)

  /**
   * Write a list of values, sending each value to a function to be interpreted.
   *
   * @param elements the list of elements to write
   * @param elementWriter the function called for each element in the list
   * @param T The type of the list elements.
   */
  fun <T> writeList(elements: List<T>, elementWriter: BiConsumer<RLPWriter, T>) {
    writeList(
      Consumer { writer ->
        for (element in elements) {
          elementWriter.accept(writer, element)
        }
      },
    )
  }
}
