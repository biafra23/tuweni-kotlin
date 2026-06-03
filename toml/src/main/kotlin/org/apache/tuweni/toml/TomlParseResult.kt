// Copyright The Tuweni Authors
// SPDX-License-Identifier: Apache-2.0
package org.apache.tuweni.toml

/** The result from parsing a TOML document. */
interface TomlParseResult : TomlTable {

  /**
   * Returns true if the TOML document contained errors.
   *
   * @return `true` if the TOML document contained errors.
   */
  fun hasErrors(): Boolean = !(errors().isEmpty())

  /**
   * The errors that occurred during parsing.
   *
   * @return A list of errors.
   */
  fun errors(): List<TomlParseError>
}
