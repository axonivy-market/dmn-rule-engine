package com.axonivy.utils.dmn.rule.engine.project;

import java.io.IOException;
import java.nio.file.FileSystems;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import org.apache.commons.io.FilenameUtils;

import com.axonivy.utils.dmn.rule.engine.engine.exception.RuleEngineException;

import ch.ivyteam.ivy.project.model.ProjectModel;

public final class ProjectDmnFiles {

  private interface Errors {
    String UNREADABLE = "Cannot read %s: %s";
  }

  private static final String FOLDER = "dmn";
  private static final String EXTENSION = "dmn";
  private static final String IAR_ROOT = "META-INF/ivy";

  private ProjectDmnFiles() {}

  /** Of the project and the projects it requires; its own file wins over one with the same name. */
  public static List<DmnFile> list(ProjectModel project) {
    var files = files(project)
        .collect(Collectors.toMap(DmnFile::model, file -> file, (own, required) -> own, LinkedHashMap::new));
    return List.copyOf(files.values());
  }

  public static Optional<DmnFile> find(ProjectModel project, String model) {
    return files(project).filter(file -> file.model().equals(model)).findFirst();
  }

  private static Stream<DmnFile> files(ProjectModel project) {
    return Stream.concat(Stream.of(project), project.debs().allRequired())
        .flatMap(each -> read(each).stream());
  }

  private static List<DmnFile> read(ProjectModel project) {
    var root = project.fs().rootPath();
    if (!project.fs().isIar()) {
      return read(project.name(), root);
    }
    try (var iar = FileSystems.newFileSystem(root)) {
      return read(project.name(), iar.getPath(IAR_ROOT));
    } catch (IOException ex) {
      throw unreadable(root, ex);
    }
  }

  private static List<DmnFile> read(String project, Path root) {
    var folder = root.resolve(FOLDER);
    if (!Files.isDirectory(folder)) {
      return List.of();
    }
    try (var files = Files.list(folder)) {
      return files.filter(file -> FilenameUtils.isExtension(file.toString(), EXTENSION))
          .sorted()
          .map(file -> new DmnFile(FilenameUtils.getBaseName(file.toString()), project, content(file)))
          .toList();
    } catch (IOException ex) {
      throw unreadable(folder, ex);
    }
  }

  private static String content(Path file) {
    try {
      return Files.readString(file);
    } catch (IOException ex) {
      throw unreadable(file, ex);
    }
  }

  private static RuleEngineException unreadable(Path path, IOException cause) {
    return new RuleEngineException(Errors.UNREADABLE.formatted(path, cause), cause);
  }
}
