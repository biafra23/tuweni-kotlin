// Copyright The Tuweni Authors
// SPDX-License-Identifier: Apache-2.0
package org.apache.tuweni.config

/** An exception thrown when an invalid type is encountered. */
class InvalidConfigurationPropertyTypeException : RuntimeException {

  private val pos: DocumentPosition?

  internal constructor(position: DocumentPosition?, message: String) : super(message) {
    this.pos = position
  }

  internal constructor(
    position: DocumentPosition?,
    message: String,
    cause: Throwable?,
  ) : super(message, cause) {
    this.pos = position
  }

  /**
   * Provides the position of the property in the configuration document.
   *
   * @return The position of the property in the configuration document, or `null` if there is
   *     no position available.
   */
  fun position(): DocumentPosition? = pos

  fun getMessageWithoutPosition(): String? = super.message

  override val message: String?
    get() = if (pos == null) super.message else super.message + " (" + pos + ")"
}
