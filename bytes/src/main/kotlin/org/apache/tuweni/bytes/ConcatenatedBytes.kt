// Copyright The Tuweni Authors
// SPDX-License-Identifier: Apache-2.0
package org.apache.tuweni.bytes

import java.security.MessageDigest

internal class ConcatenatedBytes private constructor(
  private val values: Array<Bytes>,
  private val size: Int,
) : AbstractBytes() {

  override fun size(): Int = size

  override fun get(i: Int): Byte {
    Checks.checkElementIndex(i, size)
    var idx = i
    for (value in values) {
      val vSize = value.size()
      if (idx < vSize) {
        return value.get(idx)
      }
      idx -= vSize
    }
    throw IllegalStateException("element sizes do not match total size")
  }

  override fun slice(i: Int, length: Int): Bytes {
    if (i == 0 && length == size) {
      return this
    }
    if (length == 0) {
      return Bytes.EMPTY
    }
    Checks.checkElementIndex(i, size)
    Checks.checkArgument(
      (i + length) <= size,
      "Provided length %s is too large: the value has size %s and has only %s bytes from %s",
      length,
      size,
      size - i,
      i,
    )

    var idx = i
    var j = 0
    var vSize: Int
    while (true) {
      vSize = values[j].size()
      if (idx < vSize) {
        break
      }
      idx -= vSize
      ++j
    }

    if ((idx + length) < vSize) {
      return values[j].slice(idx, length)
    }

    var remaining = length - (vSize - idx)
    val firstValue = this.values[j].slice(idx)
    val firstOffset = j

    while (remaining > 0) {
      if (++j >= this.values.size) {
        throw IllegalStateException("element sizes do not match total size")
      }
      vSize = this.values[j].size()
      if (length < vSize + firstValue.size()) {
        break
      }
      remaining -= vSize
    }

    val combined = arrayOfNulls<Bytes>(j - firstOffset + 1)
    combined[0] = firstValue
    if (remaining > 0) {
      if (combined.size > 2) {
        System.arraycopy(this.values, firstOffset + 1, combined, 1, combined.size - 2)
      }
      combined[combined.size - 1] = this.values[j].slice(0, remaining)
    } else if (combined.size > 1) {
      System.arraycopy(this.values, firstOffset + 1, combined, 1, combined.size - 1)
    }
    @Suppress("UNCHECKED_CAST")
    return ConcatenatedBytes(combined as Array<Bytes>, length)
  }

  override fun copy(): Bytes = mutableCopy()

  override fun mutableCopy(): MutableBytes {
    if (size == 0) {
      return MutableBytes.EMPTY
    }
    val result = MutableBytes.create(size)
    copyToUnchecked(result, 0)
    return result
  }

  override fun copyTo(destination: MutableBytes, destinationOffset: Int) {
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
    copyToUnchecked(destination, destinationOffset)
  }

  override fun update(digest: MessageDigest) {
    for (value in values) {
      value.update(digest)
    }
  }

  override fun toArray(): ByteArray {
    if (size == 0) {
      return ByteArray(0)
    }
    val result = MutableBytes.create(size)
    copyToUnchecked(result, 0)
    return result.toArrayUnsafe()
  }

  private fun copyToUnchecked(destination: MutableBytes, initialDestinationOffset: Int) {
    var offset = 0
    var destinationOffset = initialDestinationOffset
    for (value in values) {
      val vSize = value.size()
      if ((offset + vSize) > size) {
        throw IllegalStateException("element sizes do not match total size")
      }
      value.copyTo(destination, destinationOffset)
      offset += vSize
      destinationOffset += vSize
    }
  }

  override fun hashCode(): Int = computeHashcode()

  companion object {
    fun wrap(vararg values: Bytes): Bytes {
      if (values.isEmpty()) {
        return Bytes.EMPTY
      }
      if (values.size == 1) {
        return values[0]
      }
      var count = 0
      var totalSize = 0
      for (value in values) {
        val size = value.size()
        try {
          totalSize = Math.addExact(totalSize, size)
        } catch (e: ArithmeticException) {
          throw IllegalArgumentException("Combined length of values is too long (> Integer.MAX_VALUE)")
        }
        if (value is ConcatenatedBytes) {
          count += value.values.size
        } else if (size != 0) {
          count += 1
        }
      }

      if (count == 0) {
        return Bytes.EMPTY
      }
      if (count == values.size) {
        @Suppress("UNCHECKED_CAST")
        return ConcatenatedBytes(values.copyOf() as Array<Bytes>, totalSize)
      }

      val concatenated = arrayOfNulls<Bytes>(count)
      var i = 0
      for (value in values) {
        if (value is ConcatenatedBytes) {
          val subvalues = value.values
          System.arraycopy(subvalues, 0, concatenated, i, subvalues.size)
          i += subvalues.size
        } else if (value.size() != 0) {
          concatenated[i++] = value
        }
      }
      @Suppress("UNCHECKED_CAST")
      return ConcatenatedBytes(concatenated as Array<Bytes>, totalSize)
    }

    fun wrap(values: List<Bytes>): Bytes {
      if (values.isEmpty()) {
        return Bytes.EMPTY
      }
      if (values.size == 1) {
        return values[0]
      }

      var count = 0
      var totalSize = 0

      for (value in values) {
        val size = value.size()
        try {
          totalSize = Math.addExact(totalSize, size)
        } catch (e: ArithmeticException) {
          throw IllegalArgumentException("Combined length of values is too long (> Integer.MAX_VALUE)")
        }
        if (value is ConcatenatedBytes) {
          count += value.values.size
        } else if (size != 0) {
          count += 1
        }
      }

      if (count == 0) {
        return Bytes.EMPTY
      }
      if (count == values.size) {
        return ConcatenatedBytes(values.toTypedArray(), totalSize)
      }

      val concatenated = arrayOfNulls<Bytes>(count)
      var i = 0
      for (value in values) {
        if (value is ConcatenatedBytes) {
          val subvalues = value.values
          System.arraycopy(subvalues, 0, concatenated, i, subvalues.size)
          i += subvalues.size
        } else if (value.size() != 0) {
          concatenated[i++] = value
        }
      }
      @Suppress("UNCHECKED_CAST")
      return ConcatenatedBytes(concatenated as Array<Bytes>, totalSize)
    }
  }
}
