// Copyright The Tuweni Authors
// SPDX-License-Identifier: Apache-2.0
package org.apache.tuweni.toml

/** Supported TOML specification versions. */
enum class TomlVersion private constructor(canonical: TomlVersion?) {
  /**
   * The 0.4.0 version of TOML.
   *
   * This specification can be found at
   * https://github.com/toml-lang/toml/blob/master/versions/en/toml-v0.4.0.md
   */
  V0_4_0(null),

  /**
   * The 0.5.0 version of TOML.
   *
   * This specification can be found at
   * https://github.com/toml-lang/toml/blob/master/versions/en/toml-v0.5.0.md
   */
  V0_5_0(null),

  /** The latest stable specification of TOML. */
  LATEST(V0_5_0),

  /**
   * The head (development) specification of TOML.
   *
   * The latest specification can be found at
   * https://github.com/toml-lang/toml/blob/master/README.md
   *
   * Note: As the specification is under active development, this implementation may not match the
   * latest changes.
   */
  HEAD(null),
  ;

  @JvmField
  internal val canonical: TomlVersion = canonical ?: this

  internal fun after(other: TomlVersion): Boolean = this.ordinal > other.ordinal
}
