package com.axonivy.utils.dmn.rule.engine.project;

import java.io.IOException;
import java.nio.file.FileSystem;
import java.nio.file.FileSystems;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Predicate;
import java.util.stream.Stream;

import org.apache.commons.io.FilenameUtils;
import org.apache.commons.io.IOUtils;
import org.apache.commons.lang3.Strings;

import com.axonivy.utils.dmn.rule.engine.engine.exception.RuleEngineException;

import ch.ivyteam.ivy.project.model.ProjectModel;

public final class DmnFileLoader implements AutoCloseable {

  private interface Errors {
    String UNREADABLE = "Cannot read %s: %s";
    String UNCLOSABLE = "Cannot close %s: %s";
  }

  private static final String FOLDER = "dmn";
  private static final String EXTENSION = "dmn";
  private static final String IAR_ROOT = "META-INF/ivy";
  private static final String BYTE_ORDER_MARK = "\uFEFF";

  private final ProjectModel project;
  private final Map<Path, FileSystem> iars = new HashMap<>();

  public DmnFileLoader(ProjectModel project) {
    this.project = project;
  }

  /** Of the project and the projects it requires; its own file wins over one with the same name. */
  public List<DmnFile> list() {
    var filesByModel = new HashMap<String, DmnFile>();
    files(model -> true).forEach(file -> filesByModel.putIfAbsent(file.model(), file));
    return List.copyOf(filesByModel.values());
  }

  public Optional<DmnFile> find(String model) {
    return files(Predicate.isEqual(model)).findFirst();
  }

  @Override
  public void close() {
    try {
      IOUtils.close(iars.values().toArray(FileSystem[]::new));
    } catch (IOException ex) {
      throw new RuleEngineException(Errors.UNCLOSABLE.formatted(iars.keySet(), ex), ex);
    }
  }

  private Stream<DmnFile> files(Predicate<String> models) {
    return Stream.concat(Stream.of(project), project.debs().allRequired())
        .flatMap(each -> read(each.name(), root(each), models).stream());
  }

  private Path root(ProjectModel each) {
    var root = each.fs().rootPath();
    if (!each.fs().isIar()) {
      return root;
    }
    return iars.computeIfAbsent(root, DmnFileLoader::open).getPath(IAR_ROOT);
  }

  private static FileSystem open(Path iar) {
    try {
      return FileSystems.newFileSystem(iar);
    } catch (IOException ex) {
      throw unreadable(iar, ex);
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
          .filter(file -> !model(file).isEmpty())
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
