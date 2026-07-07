package gg.gianluca.gianvote.party;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.jetbrains.annotations.Nullable;

/**
 * Tracks cumulative damage dealt to the vote boss per player. Accessed only from the main server
 * thread (damage and death events are synchronous).
 */
public final class DamageTracker {

  private final Map<UUID, Double> damage = new LinkedHashMap<>();

  /** Records additional damage dealt by a player. */
  public void add(UUID uuid, double amount) {
    damage.merge(uuid, amount, Double::sum);
  }

  /** Total damage dealt by a player. */
  public double get(UUID uuid) {
    return damage.getOrDefault(uuid, 0.0);
  }

  /** The highest single-player damage total, or {@code 0} when no damage was dealt. */
  public double max() {
    return damage.values().stream().mapToDouble(Double::doubleValue).max().orElse(0.0);
  }

  /** The player who dealt the most damage, or {@code null} when none was dealt. */
  @Nullable
  public UUID topDamager() {
    return damage.entrySet().stream()
        .max(Map.Entry.comparingByValue())
        .map(Map.Entry::getKey)
        .orElse(null);
  }

  /** Players ordered by damage dealt, highest first. */
  public List<UUID> ranking() {
    List<UUID> ordered = new ArrayList<>(damage.keySet());
    ordered.sort(Comparator.comparingDouble(this::get).reversed());
    return ordered;
  }

  /** An immutable snapshot of all recorded damage. */
  public Map<UUID, Double> snapshot() {
    return Map.copyOf(damage);
  }

  /** One-based rank of the player by damage, or {@code -1} if they dealt none. */
  public int rankOf(UUID uuid) {
    List<UUID> ranking = ranking();
    int index = ranking.indexOf(uuid);
    return index < 0 ? -1 : index + 1;
  }

  public void reset() {
    damage.clear();
  }
}
