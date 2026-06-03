// Copyright The Tuweni Authors
// SPDX-License-Identifier: Apache-2.0
package org.apache.tuweni.config

import org.apache.tuweni.config.ConfigurationErrors.noErrors
import org.apache.tuweni.config.ConfigurationErrors.singleError

internal object PropertyValidators {
  val IS_PRESENT: PropertyValidator<Any> =
    PropertyValidator { key, position, value ->
      if (value == null) {
        singleError(position, "Required property '$key' is missing")
      } else {
        noErrors()
      }
    }
}
