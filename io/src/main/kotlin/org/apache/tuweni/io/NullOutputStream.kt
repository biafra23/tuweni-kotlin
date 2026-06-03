// Copyright The Tuweni Authors
// SPDX-License-Identifier: Apache-2.0
package org.apache.tuweni.io

import java.io.OutputStream

internal class NullOutputStream private constructor() : OutputStream() {

  override fun write(b: Int) {
    // do nothing
  }

  companion object {
    @JvmField
    val INSTANCE: NullOutputStream = NullOutputStream()
  }
}
