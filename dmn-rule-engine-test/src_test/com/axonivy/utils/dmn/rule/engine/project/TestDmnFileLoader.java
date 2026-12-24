package com.axonivy.utils.dmn.rule.engine.project;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.Assertions.tuple;

import java.io.IOException;
import java.nio.file.ClosedFileSystemException;
import java.nio.file.FileSystems;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import com.axonivy.utils.dmn.rule.engine.DmnModels;
import com.axonivy.utils.dmn.rule.engine.engine.exception.RuleEngineException;

import ch.ivyteam.ivy.application.project.Project;
import ch.ivyteam.ivy.environment.IvyTest;
import ch.ivyteam.ivy.project.model.ProjectModel;
import ch.ivyteam.ivy.project.model.basic.BasicProject;

@IvyTest
class TestDmnFileLoader {

  @TempDir
  private Path directory;

  @Test
  void listAndFind_readTheFilesOfTheCurrentProject() {
    try (var loader = new DmnFileLoader(Project.current().model())) {
      var files = loader.list();

      assertThat(files).extracting(DmnFile::model, DmnFile::content)
          .containsExactly(tuple("discount", DmnModels.discount()));
      assertThat(loader.find("discount")).contains(files.get(0));
      assertThat(loader.find("missing")).isEmpty();
      assertThat(loader.find(null)).isEmpty();
    }
  }

  @Test
  void listAndFind_takeOnlyNamedDmnFilesOfTheDmnFolder() throws IOException {
    var project = project("shop", write("shop", "dmn/price.dmn", "dmn/a.discount.dmn", "dmn/.dmn", "dmn/notes.txt",
        "dmn/archive.dmn/old.dmn", "other.dmn"));

    try (var loader = new DmnFileLoader(project)) {
      assertThat(loader.list()).extracting(DmnFile::model).containsExactlyInAnyOrder("a.discount", "price");
      assertThat(loader.find("")).isEmpty();
    }
  }

  @Test
  void list_prefersTheFileOfTheProjectToOneOfAPackedRequiredProject() throws IOException {
    var iar = directory.resolve("base.iar");
    try (var zip = FileSystems.newFileSystem(iar, Map.of("create", "true"))) {
      write(zip.getPath("META-INF/ivy"), "dmn/discount.dmn", "dmn/tax.dmn");
    }
    var loader = new DmnFileLoader(project("shop", write("shop", "dmn/discount.dmn"), project("base", iar)));

    try (loader) {
      assertThat(loader.list()).containsExactlyInAnyOrder(
          new DmnFile("discount", "shop", "dmn/discount.dmn"), new DmnFile("tax", "base", "dmn/tax.dmn"));
    }
    assertThatThrownBy(loader::list).isInstanceOf(ClosedFileSystemException.class);
  }

  @Test
  void listAndFind_readUtf8WithoutAByteOrderMark() throws IOException {
    var root = write("shop", "dmn/discount.dmn", "dmn/legacy.dmn");
    Files.writeString(root.resolve("dmn/discount.dmn"), "\uFEFF<definitions/>");
    Files.write(root.resolve("dmn/legacy.dmn"), new byte[] {(byte) 0xFC});

    try (var loader = new DmnFileLoader(project("shop", root))) {
      assertThat(loader.find("discount")).map(DmnFile::content).contains("<definitions/>");
      assertThatThrownBy(loader::list).isInstanceOf(RuleEngineException.class).hasMessageContaining("legacy.dmn");
    }
  }

  private Path write(String project, String... files) throws IOException {
    return write(directory.resolve(project), files);
  }

  private static Path write(Path root, String... files) throws IOException {
    for (String name : files) {
      var file = root.resolve(name);
      Files.createDirectories(file.getParent());
      Files.writeString(file, name);
    }
    return root;
  }

  private static ProjectModel project(String name, Path path, ProjectModel... required) {
    return BasicProject.create().id(name).name(name).path(path).required(List.of(required)).build();
  }
}
