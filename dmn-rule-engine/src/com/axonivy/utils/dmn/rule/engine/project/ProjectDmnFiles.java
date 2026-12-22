package com.axonivy.utils.dmn.rule.engine.project;

import static java.util.function.Predicate.not;

import java.io.IOException;
import java.nio.file.FileSystems;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.List;
import java.util.Optional;
import java.util.function.Predicate;
import java.util.stream.Stream;

import org.apache.commons.io.FilenameUtils;
import org.apache.commons.lang3.Strings;

import com.axonivy.utils.dmn.rule.engine.engine.exception.RuleEngineException;

import ch.ivyteam.ivy.project.model.ProjectModel;

public final class ProjectDmnFiles {

  private interface Errors {
    String UNREADABLE = "Cannot read %s: %s";
  }

  private static final String FOLDER = "dmn";
  private static final String EXTENSION = "dmn";
  private static final String IAR_ROOT = "META-INF/ivy";
  private static final String BYTE_ORDER_MARK = "\uFEFF";

  private ProjectDmnFiles() {}

  /** Of the project and the projects it requires; its own file wins over one with the same name. */
  public static List<DmnFile> list(ProjectModel project) {
    var byModel = new HashMap<String, DmnFile>();
    files(project, not(String::isEmpty)).forEach(file -> byModel.putIfAbsent(file.model(), file));
    return List.copyOf(byModel.values());
  }

  public static Optional<DmnFile> find(ProjectModel project, String model) {
    return files(project, model::equals).findFirst();
  }

  private static Stream<DmnFile> files(ProjectModel project, Predicate<String> models) {
    return Stream.concat(Stream.of(project), project.debs().allRequired())
        .flatMap(each -> read(each, models).stream());
  }

  private static List<DmnFile> read(ProjectModel project, Predicate<String> models) {
    var root = project.fs().rootPath();
    if (!project.fs().isIar()) {
      return read(project.name(), root, models);
    }
    try (var iar = FileSystems.newFileSystem(root)) {
      return read(project.name(), iar.getPath(IAR_ROOT), models);
    } catch (IOException ex) {
      throw unreadable(root, ex);
    }
  }

  private static List<DmnFile> read(String project, Path root, Predicate<String> models) {
    var folder = root.resolve(FOLDER);
    if (!Files.isDirectory(folder)) {
      return List.of();
    }
    try (var files = Files.list(folder)) {
      return files.filter(Files::isRegularFile)
          .filter(file -> FilenameUtils.isExtension(file.toString(), EXTENSION))
          .filter(file -> models.test(model(file)))
          .map(file -> new DmnFile(model(file), project, content(file)))
          .toList();
    } catch (IOException ex) {
      throw unreadable(folder, ex);
    }
  }

  private static String model(Path file) {
    return FilenameUtils.getBaseName(file.toString());
  }

  private static String content(Path file) {
    try {
      return Strings.CS.removeStart(Files.readString(file), BYTE_ORDER_MARK);
    } catch (IOException ex) {
      throw unreadable(file, ex);
    }
  }

  private static RuleEngineException unreadable(Path path, IOException cause) {
    return new RuleEngineException(Errors.UNREADABLE.formatted(path, cause), cause);
  }
}
