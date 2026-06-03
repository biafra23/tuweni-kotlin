// Copyright The Tuweni Authors
// SPDX-License-Identifier: Apache-2.0
package org.apache.tuweni.rlp

/** Base type for all RLP encoding and decoding exceptions. */
open class RLPException : RuntimeException {
  constructor(message: String?) : super(message)
  constructor(cause: Throwable?) : super(cause)
  constructor(message: String?, cause: Throwable?) : super(message, cause)
}
