package com.axonivy.utils.dmn.rule.engine.project;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.Assertions.tuple;

import java.io.IOException;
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
class TestProjectDmnFiles {

  @TempDir
  private Path directory;

  @Test
  void listAndFind_readTheFilesOfTheCurrentProject() {
    var project = Project.current().model();
    var files = ProjectDmnFiles.list(project);

    assertThat(files).extracting(DmnFile::model, DmnFile::content)
        .containsExactly(tuple("discount", DmnModels.discount()));
    assertThat(ProjectDmnFiles.find(project, "discount")).contains(files.get(0));
    assertThat(ProjectDmnFiles.find(project, "missing")).isEmpty();
  }

  @Test
  void list_takesOnlyDmnFilesOfTheDmnFolder() throws IOException {
    var project = project("shop", write("shop", "dmn/price.dmn", "dmn/a.discount.dmn", "dmn/notes.txt",
        "dmn/archive.dmn/old.dmn", "other.dmn"));

    assertThat(ProjectDmnFiles.list(project)).extracting(DmnFile::model)
        .containsExactlyInAnyOrder("a.discount", "price");
  }

  @Test
  void list_prefersTheFileOfTheProjectToOneOfARequiredProject() throws IOException {
    var base = project("base", write("base", "dmn/discount.dmn", "dmn/tax.dmn"));
    var shop = project("shop", write("shop", "dmn/discount.dmn"), base);

    assertThat(ProjectDmnFiles.list(shop)).extracting(DmnFile::model, DmnFile::project)
        .containsExactlyInAnyOrder(tuple("discount", "shop"), tuple("tax", "base"));
  }

  @Test
  void list_readsAPackedProject() throws IOException {
    var iar = directory.resolve("shop.iar");
    try (var zip = FileSystems.newFileSystem(iar, Map.of("create", "true"))) {
      write(zip.getPath("META-INF/ivy"), "dmn/discount.dmn");
    }

    assertThat(ProjectDmnFiles.list(project("shop", iar)))
        .containsExactly(new DmnFile("discount", "shop", "dmn/discount.dmn"));
  }

  @Test
  void listAndFind_readUtf8WithoutAByteOrderMark() throws IOException {
    var root = write("shop", "dmn/discount.dmn", "dmn/legacy.dmn");
    Files.writeString(root.resolve("dmn/discount.dmn"), "\uFEFF<definitions/>");
    Files.write(root.resolve("dmn/legacy.dmn"), new byte[] {(byte) 0xFC});
    var project = project("shop", root);

    assertThat(ProjectDmnFiles.find(project, "discount")).map(DmnFile::content).contains("<definitions/>");
    assertThatThrownBy(() -> ProjectDmnFiles.list(project))
        .isInstanceOf(RuleEngineException.class).hasMessageContaining("legacy.dmn");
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
