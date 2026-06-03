// Copyright The Tuweni Authors
// SPDX-License-Identifier: Apache-2.0
package org.apache.tuweni.toml

internal interface ErrorReporter {
  fun reportError(error: TomlParseError)
}
