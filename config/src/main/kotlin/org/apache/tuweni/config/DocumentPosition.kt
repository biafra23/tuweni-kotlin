// Copyright The Tuweni Authors
// SPDX-License-Identifier: Apache-2.0
package org.apache.tuweni.config

/** A position in an input document. */
class DocumentPosition private constructor(private val line: Int, private val column: Int) {

  /**
   * The line number.
   *
   * The first line of the document is line 1.
   *
   * @return The line number (1..).
   */
  fun line(): Int = line

  /**
   * The column number.
   *
   * The first column of the document is column 1.
   *
   * @return The column number (1..).
   */
  fun column(): Int = column

  override fun equals(other: Any?): Boolean {
    if (other === this) {
      return true
    }
    if (other !is DocumentPosition) {
      return false
    }
    return this.line == other.line && this.column == other.column
  }

  override fun hashCode(): Int = 31 * line + column

  override fun toString(): String = "line $line, column $column"

  companion object {
    /**
     * Create a position.
     *
     * @param line The line.
     * @param column The column.
     * @return A position.
     */
    @JvmStatic
    fun positionAt(line: Int, column: Int): DocumentPosition {
      require(line >= 1) { "line must be >= 1" }
      require(column >= 1) { "column must be >= 1" }
      return DocumentPosition(line, column)
    }
  }
}
