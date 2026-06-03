// Copyright The Tuweni Authors
// SPDX-License-Identifier: Apache-2.0
package org.apache.tuweni.io.file

import com.google.common.base.Preconditions.checkNotNull
import org.apache.tuweni.io.IOConsumer
import java.io.IOException
import java.io.OutputStream
import java.io.Writer
import java.nio.charset.Charset
import java.nio.charset.StandardCharsets.UTF_8
import java.nio.file.FileAlreadyExistsException
import java.nio.file.FileVisitResult
import java.nio.file.OpenOption
import java.nio.file.Path
import java.nio.file.SimpleFileVisitor
import java.nio.file.StandardCopyOption.ATOMIC_MOVE
import java.nio.file.StandardCopyOption.REPLACE_EXISTING
import java.nio.file.attribute.BasicFileAttributes
import java.nio.file.attribute.FileAttribute
import java.util.Objects.requireNonNull

/** Utility methods for working with files. */
object Files {

  /**
   * Create a file, if it does not already exist.
   *
   * @param path The path to the file to create.
   * @param attrs An optional list of file attributes to set atomically when creating the file.
   * @return `true` if the file was created.
   * @throws IOException If an I/O error occurs or the parent directory does not exist.
   */
  @JvmStatic
  @Throws(IOException::class)
  fun createFileIfMissing(path: Path, vararg attrs: FileAttribute<*>): Boolean {
    requireNonNull(path)
    return try {
      java.nio.file.Files.createFile(path, *attrs)
      true
    } catch (e: FileAlreadyExistsException) {
      false
    }
  }

  /**
   * Delete a directory and all files contained within it.
   *
   * @param directory The directory to delete.
   * @throws IOException If an I/O error occurs.
   */
  @JvmStatic
  @Throws(IOException::class)
  fun deleteRecursively(directory: Path) {
    checkNotNull(directory)

    java.nio.file.Files.walkFileTree(
      directory,
      object : SimpleFileVisitor<Path>() {
        @Throws(IOException::class)
        override fun visitFile(file: Path, attrs: BasicFileAttributes): FileVisitResult {
          try {
            java.nio.file.Files.delete(file)
          } catch (ioe: IOException) {
            file.toFile().deleteOnExit()
          }
          return FileVisitResult.CONTINUE
        }

        @Throws(IOException::class)
        override fun postVisitDirectory(dir: Path, exc: IOException?): FileVisitResult {
          try {
            java.nio.file.Files.delete(dir)
          } catch (ioe: IOException) {
            dir.toFile().deleteOnExit()
          }
          return FileVisitResult.CONTINUE
        }
      },
    )
  }

  /**
   * Copies the content of a resource to a file.
   *
   * @param resourceName The resource name.
   * @param destination The destination file.
   * @param options Options specifying how the destination file should be opened.
   * @return The destination file.
   * @throws IOException If an I/O error occurs.
   */
  @JvmStatic
  @Throws(IOException::class)
  fun copyResource(resourceName: String, destination: Path, vararg options: OpenOption): Path =
    copyResource(Files::class.java.classLoader, resourceName, destination, *options)

  /**
   * Copies the content of a resource to a file.
   *
   * @param classloader The class loader of the resource.
   * @param resourceName The resource name.
   * @param destination The destination file.
   * @param options Options specifying how the destination file should be opened.
   * @return The destination file.
   * @throws IOException If an I/O error occurs.
   */
  @JvmStatic
  @Throws(IOException::class)
  fun copyResource(
    classloader: ClassLoader,
    resourceName: String,
    destination: Path,
    vararg options: OpenOption,
  ): Path {
    requireNonNull(resourceName)
    requireNonNull(destination)

    java.nio.file.Files.newOutputStream(destination, *options).use { out ->
      copyResource(classloader, resourceName, out)
    }
    return destination
  }

  /**
   * Copies the content of a resource to an output stream.
   *
   * @param resourceName The resource name.
   * @param out The output stream.
   * @return The total bytes written.
   * @throws IOException If an I/O error occurs.
   */
  @JvmStatic
  @Throws(IOException::class)
  fun copyResource(resourceName: String, out: OutputStream): Long =
    copyResource(Files::class.java.classLoader, resourceName, out)

  /**
   * Copies the content of a resource to an output stream.
   *
   * @param classloader The class loader.
   * @param resourceName The resource name.
   * @param out The output stream.
   * @return The total bytes written.
   * @throws IOException If an I/O error occurs.
   */
  @JvmStatic
  @Throws(IOException::class)
  fun copyResource(classloader: ClassLoader, resourceName: String, out: OutputStream): Long {
    classloader.getResourceAsStream(resourceName).use { input ->
      if (input == null) {
        throw IllegalArgumentException("$resourceName could not be accessed")
      }
      var total = 0L
      val buf = ByteArray(4096)
      var n: Int
      while (input.read(buf).also { n = it } > 0) {
        out.write(buf, 0, n)
        total += n
      }
      return total
    }
  }

  /**
   * Write a temporary file and then replace target.
   *
   * @param path The target file to be replaced (if it exists).
   * @param bytes The bytes to be written.
   * @throws IOException If an I/O error occurs.
   */
  @JvmStatic
  @Throws(IOException::class)
  fun atomicReplace(path: Path, bytes: ByteArray) {
    requireNonNull(bytes)
    val directory = path.parent
    java.nio.file.Files.createDirectories(directory)
    val tempFile = java.nio.file.Files.createTempFile(directory, "." + path.getName(0), ".tmp")
    try {
      java.nio.file.Files.write(tempFile, bytes)
      java.nio.file.Files.move(tempFile, path, REPLACE_EXISTING, ATOMIC_MOVE)
    } catch (e: Throwable) {
      try {
        java.nio.file.Files.delete(tempFile)
      } catch (e2: IOException) {
        e.addSuppressed(e2)
      }
      throw e
    }
  }

  /**
   * Write a temporary file and then replace target.
   *
   * @param path The target file to be replaced (if it exists).
   * @param fn A consumer that will be provided a buffered [Writer] instance that will write to
   *     the file.
   * @throws IOException If an I/O error occurs.
   */
  @JvmStatic
  @Throws(IOException::class)
  fun atomicReplace(path: Path, fn: IOConsumer<Writer>) {
    atomicReplace(path, UTF_8, fn)
  }

  /**
   * Write a temporary file and then replace target.
   *
   * @param path The target file to be replaced (if it exists).
   * @param charset The charset of the file.
   * @param fn A consumer that will be provided a buffered [Writer] instance that will write to
   *     the file.
   * @throws IOException If an I/O error occurs.
   */
  @JvmStatic
  @Throws(IOException::class)
  fun atomicReplace(path: Path, charset: Charset, fn: IOConsumer<Writer>) {
    requireNonNull(charset)
    requireNonNull(fn)
    val directory = path.parent
    java.nio.file.Files.createDirectories(directory)
    val tempFile = java.nio.file.Files.createTempFile(directory, "." + path.getName(0), ".tmp")
    var writer: Writer? = null
    try {
      writer = java.nio.file.Files.newBufferedWriter(tempFile, charset)
      fn.accept(writer)
      writer.flush()
      writer.close()
      java.nio.file.Files.move(tempFile, path, REPLACE_EXISTING, ATOMIC_MOVE)
    } catch (e: Throwable) {
      if (writer != null) {
        try {
          writer.close()
        } catch (e2: IOException) {
          e.addSuppressed(e2)
        }
      }
      try {
        java.nio.file.Files.delete(tempFile)
      } catch (e2: IOException) {
        e.addSuppressed(e2)
      }
      throw e
    }
  }
}
