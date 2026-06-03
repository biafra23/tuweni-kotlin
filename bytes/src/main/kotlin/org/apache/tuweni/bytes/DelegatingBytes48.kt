// Copyright The Tuweni Authors
// SPDX-License-Identifier: Apache-2.0
package org.apache.tuweni.bytes

/**
 * A class that holds and delegates all operations to its inner bytes field.
 *
 * This class may be used to create more types that represent 48 bytes, but need a different name
 * for business logic.
 */
open class DelegatingBytes48(delegate: Bytes) :
  DelegatingBytes(delegate),
  Bytes48 {

  override fun size(): Int = Bytes48.SIZE

  override fun copy(): Bytes48 = Bytes48.wrap(toArray())

  override fun mutableCopy(): MutableBytes48 = MutableBytes48.wrap(toArray())
}
