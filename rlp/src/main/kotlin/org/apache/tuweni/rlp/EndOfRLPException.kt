// Copyright The Tuweni Authors
// SPDX-License-Identifier: Apache-2.0
package org.apache.tuweni.rlp

/** Indicates the end of the RLP source has been reached unexpectedly. */
class EndOfRLPException : RLPException("End of RLP source reached")
