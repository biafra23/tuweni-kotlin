// Copyright The Tuweni Authors
// SPDX-License-Identifier: Apache-2.0
package org.apache.tuweni.config

/** Factory methods for collections of [ConfigurationError]. */
object ConfigurationErrors {
  /**
   * Provides an empty list of errors.
   *
   * @return An empty list of errors.
   */
  @JvmStatic
  fun noErrors(): List<ConfigurationError> = emptyList()

  /**
   * Create a single error.
   *
   * @param message The error message.
   * @return A list containing a single error.
   */
  @JvmStatic
  fun singleError(message: String): List<ConfigurationError> =
    listOf(ConfigurationError(message))

  /**
   * Create a single error.
   *
   * @param message The error message.
   * @param cause The cause of the error.
   * @return A list containing a single error.
   */
  @JvmStatic
  fun singleError(message: String, cause: Throwable?): List<ConfigurationError> =
    listOf(ConfigurationError(message, cause))

  /**
   * Create a single error.
   *
   * @param position The location of the error in the configuration document.
   * @param message The error message.
   * @return A list containing a single error.
   */
  @JvmStatic
  fun singleError(
    position: DocumentPosition?,
    message: String,
  ): List<ConfigurationError> = listOf(ConfigurationError(position, message))

  /**
   * Create a single error.
   *
   * @param position The location of the error in the configuration document.
   * @param message The error message.
   * @param cause The cause of the error.
   * @return A list containing a single error.
   */
  @JvmStatic
  fun singleError(
    position: DocumentPosition?,
    message: String,
    cause: Throwable?,
  ): List<ConfigurationError> = listOf(ConfigurationError(position, message, cause))
}
