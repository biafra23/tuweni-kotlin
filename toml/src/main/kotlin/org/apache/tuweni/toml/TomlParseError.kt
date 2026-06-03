// Copyright The Tuweni Authors
// SPDX-License-Identifier: Apache-2.0
package org.apache.tuweni.toml

/** An error that occurred while parsing. */
class TomlParseError : RuntimeException {

  private val position: TomlPosition

  internal constructor(message: String, position: TomlPosition) : super(message) {
    this.position = position
  }

  internal constructor(message: String, position: TomlPosition, cause: Throwable) : super(message, cause) {
    this.position = position
  }

  /**
   * Provides the position in the input where the error occurred.
   *
   * @return The position in the input where the error occurred.
   */
  fun position(): TomlPosition = position

  fun getMessageWithoutPosition(): String? = super.message

  override val message: String
    get() = super.message + " (" + position + ")"
}
