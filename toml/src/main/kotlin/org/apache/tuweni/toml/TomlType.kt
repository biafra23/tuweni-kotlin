// Copyright The Tuweni Authors
// SPDX-License-Identifier: Apache-2.0
package org.apache.tuweni.toml

import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.OffsetDateTime
import java.util.Optional

internal enum class TomlType(private val typeName: String, val clazz: Class<*>) {
  STRING("string", String::class.java),
  INTEGER("integer", java.lang.Long::class.java),
  FLOAT("float", java.lang.Double::class.java),
  BOOLEAN("boolean", java.lang.Boolean::class.java),
  OFFSET_DATE_TIME("offset date-time", OffsetDateTime::class.java),
  LOCAL_DATE_TIME("local date-time", LocalDateTime::class.java),
  LOCAL_DATE("local date", LocalDate::class.java),
  LOCAL_TIME("local time", LocalTime::class.java),
  ARRAY("array", TomlArray::class.java),
  TABLE("table", TomlTable::class.java),
  ;

  fun typeName(): String = typeName

  companion object {
    @JvmStatic
    fun typeFor(obj: Any): Optional<TomlType> = typeForClass(obj.javaClass)

    @JvmStatic
    fun typeForClass(clazz: Class<*>): Optional<TomlType> {
      for (t in values()) {
        if (t.clazz.isAssignableFrom(clazz)) {
          return Optional.of(t)
        }
      }
      return Optional.empty()
    }

    @JvmStatic
    fun typeNameFor(obj: Any): String = typeNameForClass(obj.javaClass)

    @JvmStatic
    fun typeNameForClass(clazz: Class<*>): String {
      val t = typeForClass(clazz)
      return if (t.isPresent) t.get().typeName else clazz.simpleName
    }
  }
}
