// Copyright The Tuweni Authors
// SPDX-License-Identifier: Apache-2.0
package org.apache.tuweni.config

import org.apache.tuweni.config.ConfigurationErrors.noErrors
import org.apache.tuweni.config.ConfigurationErrors.singleError
import java.net.MalformedURLException
import java.net.URL

/** A validator associated with a specific configuration property. */
fun interface PropertyValidator<T> {

  /**
   * Validate a configuration property.
   *
   * @param key The configuration property key.
   * @param position The position of the property in the input document, if supported. This should
   *     be used when constructing errors.
   * @param value The value associated with the configuration entry.
   * @return A list of errors. If no errors are found, an empty list should be returned.
   */
  fun validate(
    key: String,
    position: DocumentPosition?,
    value: T?,
  ): List<ConfigurationError>

  companion object {

    /**
     * Returns a single validator that combines the results of several validators.
     *
     * @param first The first validator.
     * @param second The second validator.
     * @param T The validator type.
     * @return A single validator that combines the results of evaluating the provided validators.
     */
    @JvmStatic
    fun <T> combine(
      first: PropertyValidator<in T>,
      second: PropertyValidator<in T>,
    ): PropertyValidator<T> = combine(listOf<PropertyValidator<in T>>(first, second))

    /**
     * Returns a single validator that combines the results of several validators.
     *
     * @param validators The validators to be evaluated.
     * @param T The validator type.
     * @return A single validator that combines the results of evaluating the provided validators.
     */
    @JvmStatic
    fun <T> combine(validators: List<PropertyValidator<in T>>): PropertyValidator<T> =
      PropertyValidator { key, position, value ->
        validators.flatMap { it.validate(key, position, value) }
      }

    /**
     * A validator that applies a validator to all elements of list, if the list is present.
     *
     * @param validator The validator to apply to elements of the list.
     * @param T The type of list elements.
     * @return A validator that applies a validator to all elements of list, if the list is present.
     */
    @JvmStatic
    fun <T> allInList(validator: PropertyValidator<in T>): PropertyValidator<List<T>> =
      PropertyValidator { key, position, value ->
        if (value != null) {
          value.flatMap { elem -> validator.validate(key, position, elem) }
        } else {
          noErrors()
        }
      }

    /**
     * A validator that ensures a property is present.
     *
     * @return A validator that ensures a property is present.
     */
    @JvmStatic
    fun isPresent(): PropertyValidator<Any> = PropertyValidators.IS_PRESENT

    /**
     * A validator that ensures a property, if present, is within a long integer range.
     *
     * @param from The lower bound of the range (inclusive).
     * @param to The upper bound of the range (exclusive).
     * @return A validator that ensures a property, if present, is within an integer range.
     */
    @JvmStatic
    fun inRange(from: Long, to: Long): PropertyValidator<Number> =
      PropertyValidator { key, position, value ->
        if (value != null && (value.toLong() < from || value.toLong() >= to)) {
          singleError(position, "Value of property '$key' is outside range [$from,$to)")
        } else {
          noErrors()
        }
      }

    /**
     * A validator that ensures a property, if present, is equal or greater than the value.
     *
     * @param value The lower bound (inclusive).
     * @return A validator that ensures a property, if present, is equal or greater than the value.
     */
    @JvmStatic
    fun isGreaterOrEqual(value: Long): PropertyValidator<Number> =
      PropertyValidator { key, position, currentValue ->
        if (currentValue != null && currentValue.toLong() < value) {
          singleError(position, "Value of property '$key' is less than '$value'")
        } else {
          noErrors()
        }
      }

    /**
     * A validator that ensures a property, if present, has a value within a given set.
     *
     * @param values The acceptable values.
     * @return A validator that ensures a property, if present, is within a given set.
     */
    @JvmStatic
    fun anyOf(vararg values: String): PropertyValidator<String> =
      anyOf(values.toList(), Comparator { a, b -> a.compareTo(b) })

    /**
     * A validator that ensures a property, if present, has a value within a given set.
     *
     * @param values The acceptable values.
     * @return A validator that ensures a property, if present, is within a given set.
     */
    @JvmStatic
    fun anyOf(values: Collection<String>): PropertyValidator<String> =
      anyOf(values, Comparator { a, b -> a.compareTo(b) })

    /**
     * A validator that ensures a property, if present, has a value within a given set.
     *
     * @param values The acceptable values.
     * @return A validator that ensures a property, if present, is within a given set.
     */
    @JvmStatic
    fun anyOfIgnoreCase(vararg values: String): PropertyValidator<String> =
      anyOf(values.toList(), Comparator { a, b -> a.compareTo(b, ignoreCase = true) })

    /**
     * A validator that ensures a property, if present, has a value within a given set.
     *
     * @param values The acceptable values.
     * @return A validator that ensures a property, if present, is within a given set.
     */
    @JvmStatic
    fun anyOfIgnoreCase(values: Collection<String>): PropertyValidator<String> =
      anyOf(values, Comparator { a, b -> a.compareTo(b, ignoreCase = true) })

    /**
     * A validator that ensures a property, if present, has a comparable value within a given set.
     *
     * @param values The acceptable values.
     * @param comparator A comparator between values.
     * @return A validator that ensures a property, if present, has a comparable value within a given
     *     set.
     */
    @JvmStatic
    fun anyOf(
      values: Collection<String>,
      comparator: Comparator<String>,
    ): PropertyValidator<String> {
      val builder = StringBuilder()
      val count = values.size
      var i = 0
      for (value in values) {
        builder.append('"')
        builder.append(value)
        builder.append('"')
        if (i < count - 2) {
          builder.append(", ")
        } else if (i == count - 2) {
          if (count >= 3) {
            builder.append(',')
          }
          builder.append(" or ")
        }
        ++i
      }
      val expected = builder.toString()
      return PropertyValidator { key, position, value ->
        if (value != null && values.none { p -> comparator.compare(p, value) == 0 }) {
          singleError(position, "Value of property '$key' should be $expected")
        } else {
          noErrors()
        }
      }
    }

    /**
     * A validator that ensures a property, if present, is a well-formed URL.
     *
     * @return A validator that ensures a property, if present, is a well-formed URL.
     */
    @JvmStatic
    fun isURL(): PropertyValidator<String> =
      PropertyValidator { key, position, value ->
        if (value != null) {
          try {
            @Suppress("DEPRECATION")
            URL(value)
            noErrors()
          } catch (e: MalformedURLException) {
            singleError(position, "Value of property '$key' is not a valid URL", e)
          }
        } else {
          noErrors()
        }
      }

    /**
     * A validator that ensures a property, if present, is a well-formed port number, or zero -
     * meaning it will be allocated at runtime.
     *
     * @return A validator that ensures a property, if present, is a well-formed number or zero.
     */
    @JvmStatic
    fun isValidPortOrZero(): PropertyValidator<Int> =
      PropertyValidator { key, position, value ->
        if (value != null && (value < 0 || value > 65535)) {
          singleError(position, "Value of property '$key' is not a valid port")
        } else {
          noErrors()
        }
      }

    /**
     * A validator that ensures a property, if present, is a valid port number.
     *
     * @return A validator that ensures a property, if present, is a valid port number.
     */
    @JvmStatic
    fun isValidPort(): PropertyValidator<Int> =
      PropertyValidator { key, position, value ->
        if (value != null && (value <= 0 || value > 65535)) {
          singleError(position, "Value of property '$key' is not a valid port")
        } else {
          noErrors()
        }
      }

    /**
     * A validator that ensures a property, if present, is not blank.
     *
     * @return A validator that ensures a property, if present, is not blank.
     */
    @JvmStatic
    fun isNotBlank(): PropertyValidator<String> =
      PropertyValidator { key, position, value ->
        if (value == null || value.isEmpty()) {
          singleError(position, "Value of property '$key' is blank")
        } else {
          noErrors()
        }
      }
  }
}
