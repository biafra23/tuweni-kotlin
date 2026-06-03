// Copyright The Tuweni Authors
// SPDX-License-Identifier: Apache-2.0
package org.apache.tuweni.io

import org.apache.tuweni.bytes.Bytes
import java.nio.charset.StandardCharsets.UTF_8
import java.util.Objects.requireNonNull

/** Utility methods for encoding and decoding base64 strings. */
object Base64 {

  /**
   * Encode a byte array to a base64 encoded string.
   *
   * @param bytes The bytes to encode.
   * @return A base64 encoded string.
   */
  @JvmStatic
  fun encodeBytes(bytes: ByteArray): String {
    requireNonNull(bytes)
    return String(java.util.Base64.getEncoder().encode(bytes), UTF_8)
  }

  /**
   * Encode bytes to a base64 encoded string.
   *
   * @param bytes The bytes to encode.
   * @return A base64 encoded string.
   */
  @JvmStatic
  fun encode(bytes: Bytes): String {
    requireNonNull(bytes)
    return encodeBytes(bytes.toArrayUnsafe())
  }

  /**
   * Decode a base64 encoded string to a byte array.
   *
   * @param b64 The base64 encoded string.
   * @return A byte array.
   */
  @JvmStatic
  fun decodeBytes(b64: String): ByteArray {
    requireNonNull(b64)
    return java.util.Base64.getDecoder().decode(b64.toByteArray(UTF_8))
  }

  /**
   * Decode a base64 encoded string to bytes.
   *
   * @param b64 The base64 encoded string.
   * @return The decoded bytes.
   */
  @JvmStatic
  fun decode(b64: String): Bytes = Bytes.wrap(decodeBytes(b64))
}
