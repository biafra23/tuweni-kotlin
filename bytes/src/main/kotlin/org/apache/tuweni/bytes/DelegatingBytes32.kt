// Copyright The Tuweni Authors
// SPDX-License-Identifier: Apache-2.0
package org.apache.tuweni.bytes

/**
 * A class that holds and delegates all operations to its inner bytes field.
 *
 * This class may be used to create more types that represent 32 bytes, but need a different name
 * for business logic.
 */
open class DelegatingBytes32(delegate: Bytes) :
  DelegatingBytes(delegate),
  Bytes32 {

  override fun size(): Int = Bytes32.SIZE

  override fun copy(): Bytes32 = Bytes32.wrap(toArray())

  override fun mutableCopy(): MutableBytes32 = MutableBytes32.wrap(toArray())
}
