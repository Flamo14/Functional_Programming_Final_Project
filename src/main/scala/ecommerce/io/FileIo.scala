package ecommerce.io

import java.nio.charset.StandardCharsets
import java.nio.file.{Files, Path, Paths}
import scala.io.Source
import scala.util.Using

/**
 * Algebraic Data Type representing I/O errors that may occur at the application boundary.
 */
enum IoError:
  case FileNotFound(path: String)
  case ReadFailure(path: String, reason: String)
  case WriteFailure(path: String, reason: String)

  def formattedMessage: String = this match
    case FileNotFound(p)        => s"I/O Error: Input file not found at '$p'"
    case ReadFailure(p, reason) => s"I/O Error: Failed to read file '$p': $reason"
    case WriteFailure(p, reason) => s"I/O Error: Failed to write file '$p': $reason"

/**
 * Impure I/O module located strictly at the edge of the application (Imperative Shell).
 *
 * All interactions with the local file system are encapsulated here and wrapped in
 * `scala.util.Using` to guarantee automatic resource closing, converting any OS/I/O
 * failure into a typed `Either[IoError, A]` value.
 */
object FileIo:

  /**
   * Safely reads all text lines from a local file into an immutable `List[String]`.
   */
  def readLines(filePath: String): Either[IoError, List[String]] =
    val path: Path = Paths.get(filePath)
    if !Files.exists(path) || !Files.isRegularFile(path) then
      Left(IoError.FileNotFound(filePath))
    else
      Using(Source.fromFile(path.toFile, StandardCharsets.UTF_8.name())) { source =>
        source.getLines().toList
      }.toEither.left.map { throwable =>
        IoError.ReadFailure(filePath, Option(throwable.getMessage).getOrElse("Unknown read error"))
      }

  /**
   * Safely writes string content to a local file, creating parent directories if needed.
   */
  def writeTextFile(filePath: String, content: String): Either[IoError, Path] =
    val path: Path = Paths.get(filePath)
    Using(Files.newBufferedWriter(ensureParentDirs(path), StandardCharsets.UTF_8)) { writer =>
      writer.write(content)
      path
    }.toEither.left.map { throwable =>
      IoError.WriteFailure(filePath, Option(throwable.getMessage).getOrElse("Unknown write error"))
    }

  /**
   * Helper that ensures the parent directory of the target path exists before writing.
   */
  private def ensureParentDirs(path: Path): Path =
    Option(path.getParent).foreach(parent => Files.createDirectories(parent))
    path
