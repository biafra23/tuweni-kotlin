// Copyright The Tuweni Authors
// SPDX-License-Identifier: Apache-2.0
package org.apache.tuweni.io

import org.apache.tuweni.bytes.Bytes
import java.nio.charset.StandardCharsets.UTF_8
import java.util.Objects.requireNonNull

/** Utility methods for encoding and decoding base58 strings. */
object Base58 {

  /**
   * Encode a byte array to a base58 encoded string.
   *
   * @param bytes The bytes to encode.
   * @return A base58 encoded string.
   */
  @JvmStatic
  fun encodeBytes(bytes: ByteArray): String {
    requireNonNull(bytes)
    return String(Base58Codec.encode(bytes), UTF_8)
  }

  /**
   * Encode bytes to a base58 encoded string.
   *
   * @param bytes The bytes to encode.
   * @return A base58 encoded string.
   */
  @JvmStatic
  fun encode(bytes: Bytes): String {
    requireNonNull(bytes)
    return encodeBytes(bytes.toArrayUnsafe())
  }

  /**
   * Decode a base58 encoded string to a byte array.
   *
   * @param b58 The base58 encoded string.
   * @return A byte array.
   */
  @JvmStatic
  fun decodeBytes(b58: String): ByteArray {
    requireNonNull(b58)
    return Base58Codec.decode(b58)
  }

  /**
   * Decode a base58 encoded string to bytes.
   *
   * @param b58 The base58 encoded string.
   * @return The decoded bytes.
   */
  @JvmStatic
  fun decode(b58: String): Bytes = Bytes.wrap(decodeBytes(b58))
}
