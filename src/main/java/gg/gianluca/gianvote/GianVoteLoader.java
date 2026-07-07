package gg.gianluca.gianvote;

import io.papermc.paper.plugin.loader.PluginClasspathBuilder;
import io.papermc.paper.plugin.loader.PluginLoader;
import io.papermc.paper.plugin.loader.library.impl.MavenLibraryResolver;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import org.eclipse.aether.artifact.DefaultArtifact;
import org.eclipse.aether.graph.Dependency;
import org.eclipse.aether.repository.RemoteRepository;

/**
 * Plugin loader that downloads the SQL libraries (HikariCP + MySQL driver) at runtime, and only when
 * the server owner has selected SQL storage in {@code config.yml}. Flat-file servers never download
 * them, and nothing is shaded into the jar, keeping it as small as possible.
 */
@SuppressWarnings("UnstableApiUsage")
public final class GianVoteLoader implements PluginLoader {

  private static final List<String> SQL_LIBRARIES =
      List.of("com.zaxxer:HikariCP:5.1.0", "com.mysql:mysql-connector-j:8.4.0");

  @Override
  public void classloader(PluginClasspathBuilder classpathBuilder) {
    Path dataDirectory = classpathBuilder.getContext().getDataDirectory();
    if (!usesSqlStorage(dataDirectory)) {
      return;
    }
    MavenLibraryResolver resolver = new MavenLibraryResolver();
    resolver.addRepository(
        new RemoteRepository.Builder("central", "default", "https://repo.maven.apache.org/maven2/")
            .build());
    for (String library : SQL_LIBRARIES) {
      resolver.addDependency(new Dependency(new DefaultArtifact(library), null));
    }
    classpathBuilder.addLibrary(resolver);
  }

  private boolean usesSqlStorage(Path dataDirectory) {
    Path config = dataDirectory.resolve("config.yml");
    if (!Files.exists(config)) {
      return false;
    }
    try {
      for (String line : Files.readAllLines(config)) {
        String trimmed = line.trim();
        if (trimmed.startsWith("type:") && trimmed.toUpperCase().contains("SQL")) {
          return true;
        }
      }
    } catch (IOException ignored) {
      // Fall back to not loading SQL libraries.
    }
    return false;
  }
}
