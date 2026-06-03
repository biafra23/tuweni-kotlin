// Copyright The Tuweni Authors
// SPDX-License-Identifier: Apache-2.0
package org.apache.tuweni.rlp

import org.apache.tuweni.bytes.Bytes

internal class BytesRLPWriter : DelegatingRLPWriter<AccumulatingRLPWriter>(AccumulatingRLPWriter()) {

  fun toBytes(): Bytes {
    val values = delegate.values()
    if (values.isEmpty()) {
      return Bytes.EMPTY
    }
    return Bytes.wrap(*values.map { Bytes.wrap(it) }.toTypedArray())
  }
}
