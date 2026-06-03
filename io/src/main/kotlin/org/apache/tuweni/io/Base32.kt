// Copyright The Tuweni Authors
// SPDX-License-Identifier: Apache-2.0
package org.apache.tuweni.io

import org.apache.tuweni.bytes.Bytes
import java.nio.charset.StandardCharsets.UTF_8
import java.util.Objects.requireNonNull

/** Utility methods for encoding and decoding base32 strings. */
object Base32 {
  private val codec = org.apache.commons.codec.binary.Base32()

  /**
   * Encode a byte array to a base32 encoded string.
   *
   * @param bytes The bytes to encode.
   * @return A base32 encoded string.
   */
  @JvmStatic
  fun encodeBytes(bytes: ByteArray): String {
    requireNonNull(bytes)
    return String(codec.encode(bytes), UTF_8)
  }

  /**
   * Encode bytes to a base32 encoded string.
   *
   * @param bytes The bytes to encode.
   * @return A base32 encoded string.
   */
  @JvmStatic
  fun encode(bytes: Bytes): String {
    requireNonNull(bytes)
    return encodeBytes(bytes.toArrayUnsafe())
  }

  /**
   * Decode a base32 encoded string to a byte array.
   *
   * @param b32 The base32 encoded string.
   * @return A byte array.
   */
  @JvmStatic
  fun decodeBytes(b32: String): ByteArray {
    requireNonNull(b32)
    return codec.decode(b32.toByteArray(UTF_8))
  }

  /**
   * Decode a base32 encoded string to bytes.
   *
   * @param b32 The base32 encoded string.
   * @return The decoded bytes.
   */
  @JvmStatic
  fun decode(b32: String): Bytes = Bytes.wrap(decodeBytes(b32))
}
