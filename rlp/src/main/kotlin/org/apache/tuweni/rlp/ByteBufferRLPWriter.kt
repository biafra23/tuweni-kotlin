// Copyright The Tuweni Authors
// SPDX-License-Identifier: Apache-2.0
package org.apache.tuweni.rlp

import org.apache.tuweni.bytes.Bytes
import java.nio.BufferOverflowException
import java.nio.ByteBuffer
import java.util.Deque
import java.util.function.Consumer

internal class ByteBufferRLPWriter(private val buffer: ByteBuffer) : RLPWriter {

  override fun writeRLP(value: Bytes) {
    buffer.put(value.toArrayUnsafe())
  }

  override fun writeValue(value: Bytes) {
    RLP.encodeByteArray(value.toArrayUnsafe(), Consumer { bytes -> buffer.put(bytes) })
  }

  override fun writeByteArray(value: ByteArray) {
    RLP.encodeByteArray(value, Consumer { bytes -> buffer.put(bytes) })
  }

  override fun writeByte(value: Byte) {
    RLP.encodeByteArray(byteArrayOf(value), Consumer { bytes -> buffer.put(bytes) })
  }

  override fun writeLong(value: Long) {
    buffer.put(RLP.encodeNumber(value))
  }

  override fun writeList(fn: Consumer<RLPWriter>) {
    val listWriter = AccumulatingRLPWriter()
    fn.accept(listWriter)
    writeEncodedValuesAsList(listWriter.values())
  }

  private fun writeEncodedValuesAsList(values: Deque<ByteArray>) {
    var totalSize = 0
    for (value in values) {
      try {
        totalSize = Math.addExact(totalSize, value.size)
      } catch (e: ArithmeticException) {
        throw BufferOverflowException()
      }
    }
    buffer.put(RLP.encodeLength(totalSize, 0xc0))
    values.forEach { bytes -> buffer.put(bytes) }
  }
}
