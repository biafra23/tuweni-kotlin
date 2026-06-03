// Copyright The Tuweni Authors
// SPDX-License-Identifier: Apache-2.0
package org.apache.tuweni.rlp

import org.apache.tuweni.bytes.Bytes
import java.util.ArrayDeque
import java.util.Deque
import java.util.function.Consumer

internal open class AccumulatingRLPWriter : RLPWriter {

  private val values: ArrayDeque<ByteArray> = ArrayDeque()

  fun values(): Deque<ByteArray> = values

  override fun writeRLP(value: Bytes) {
    appendBytes(value.toArrayUnsafe())
  }

  override fun writeValue(value: Bytes) {
    writeByteArray(value.toArrayUnsafe())
  }

  override fun writeByteArray(value: ByteArray) {
    RLP.encodeByteArray(value, Consumer { bytes -> appendBytes(bytes) })
  }

  override fun writeByte(value: Byte) {
    RLP.encodeByteArray(byteArrayOf(value), Consumer { bytes -> appendBytes(bytes) })
  }

  override fun writeLong(value: Long) {
    appendBytes(RLP.encodeNumber(value))
  }

  override fun writeList(fn: Consumer<RLPWriter>) {
    val listWriter = AccumulatingRLPWriter()
    fn.accept(listWriter)
    var totalSize = 0
    for (value in listWriter.values) {
      try {
        totalSize = Math.addExact(totalSize, value.size)
      } catch (e: ArithmeticException) {
        throw IllegalArgumentException(
          "Combined length of values is too long (> Integer.MAX_VALUE)",
        )
      }
    }
    appendBytes(RLP.encodeLength(totalSize, 0xc0))
    this.values.addAll(listWriter.values)
  }

  private fun appendBytes(bytes: ByteArray) {
    if (bytes.size < COMBINE_THRESHOLD) {
      if (!values.isEmpty()) {
        val last = values.last
        if (last.size <= (COMBINE_THRESHOLD - bytes.size)) {
          val combined = ByteArray(last.size + bytes.size)
          System.arraycopy(last, 0, combined, 0, last.size)
          System.arraycopy(bytes, 0, combined, last.size, bytes.size)
          values.pollLast()
          values.add(combined)
          return
        }
      }
    }
    values.add(bytes)
  }

  companion object {
    private const val COMBINE_THRESHOLD = 32
  }
}
