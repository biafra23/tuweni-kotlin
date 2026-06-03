// Copyright The Tuweni Authors
// SPDX-License-Identifier: Apache-2.0
package org.apache.tuweni.config

/** Provides details regarding an error in the configuration. */
class ConfigurationError : RuntimeException {

  private val pos: DocumentPosition?

  /**
   * Construct an error.
   *
   * @param message The error message.
   */
  constructor(message: String) : this(null, message)

  /**
   * Construct an error.
   *
   * @param message The error message.
   * @param cause The cause of the error.
   */
  constructor(message: String, cause: Throwable?) : this(null, message, cause)

  /**
   * Construct an error.
   *
   * @param position The location of the error in the configuration document.
   * @param message The error message.
   */
  constructor(position: DocumentPosition?, message: String) : super(message) {
    this.pos = position
  }

  /**
   * Construct an error.
   *
   * @param position The location of the error in the configuration document.
   * @param message The error message.
   * @param cause The cause of the error.
   */
  constructor(
    position: DocumentPosition?,
    message: String,
    cause: Throwable?,
  ) : super(message, cause) {
    this.pos = position
  }

  /**
   * Provides the position in the input where the error occurred.
   *
   * @return The position in the input where the error occurred, or `null` if no position
   *     information is available.
   */
  fun position(): DocumentPosition? = pos

  fun getMessageWithoutPosition(): String? = super.message

  override val message: String?
    get() = if (pos == null) super.message else super.message + " (" + pos + ")"
}
