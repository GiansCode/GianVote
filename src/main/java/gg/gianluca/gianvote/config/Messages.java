package gg.gianluca.gianvote.config;

import gg.gianluca.gianvote.util.Text;
import java.util.List;
import java.util.Map;
import net.kyori.adventure.text.Component;
import org.bukkit.OfflinePlayer;
import org.bukkit.configuration.file.FileConfiguration;

/** Loads and renders the messages defined in {@code messages.yml}. */
public final class Messages {

  private final FileConfiguration config;
  private final String prefix;

  public Messages(FileConfiguration config) {
    this.config = config;
    this.prefix = config.getString("prefix", "");
  }

  /** Renders a single-line message by path with no player context. */
  public Component get(String path, Map<String, String> placeholders) {
    return get(path, null, placeholders);
  }

  /** Renders a single-line message by path. */
  public Component get(String path, OfflinePlayer player, Map<String, String> placeholders) {
    String raw = config.getString(path, path);
    return Text.parse(withPrefix(raw), player, placeholders);
  }

  /** Renders a multi-line message (a YAML list) by path. */
  public List<Component> getList(String path, OfflinePlayer player, Map<String, String> placeholders) {
    return config.getStringList(path).stream()
        .map(line -> Text.parse(withPrefix(line), player, placeholders))
        .toList();
  }

  /** Returns the raw prefix string. */
  public String prefix() {
    return prefix;
  }

  private String withPrefix(String raw) {
    return raw.replace("%prefix%", prefix);
  }
}
