package gg.gianluca.gianvote.party;

import gg.gianluca.gianvote.util.Text;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import org.bukkit.Color;
import org.bukkit.Location;
import org.bukkit.entity.Display;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.TextDisplay;

/**
 * A multi-line floating hologram rendered above the vote boss using {@link TextDisplay} entities.
 *
 * <p>The line offsets are recomputed from the boss's live height every tick, so the hologram sits on
 * the head of any mob (including differently sized MythicMobs). Position changes use the display
 * teleport-interpolation ({@link Display#setTeleportDuration}) so the hologram glides with the mob
 * instead of stuttering one tick behind it.
 */
final class BossHologram {

  private static final double LINE_SPACING = 0.28;
  private static final double HEAD_GAP = 0.30;
  /** Interpolate each position update over one tick to match the per-tick follow cadence. */
  private static final int TELEPORT_DURATION = 1;

  private final List<String> templates;
  private final List<TextDisplay> lines = new ArrayList<>();

  BossHologram(List<String> templates) {
    this.templates = templates;
  }

  /** Spawns the hologram lines above the given boss. */
  void spawn(LivingEntity boss) {
    int count = templates.size();
    Location base = boss.getLocation();
    for (int i = 0; i < count; i++) {
      double offset = offsetFor(boss, i, count);
      TextDisplay display =
          boss.getWorld()
              .spawn(
                  base.clone().add(0, offset, 0),
                  TextDisplay.class,
                  spawned -> {
                    spawned.setBillboard(Display.Billboard.CENTER);
                    spawned.setSeeThrough(true);
                    spawned.setBackgroundColor(Color.fromARGB(0, 0, 0, 0));
                    spawned.setPersistent(false);
                    spawned.setInvulnerable(true);
                    spawned.setTeleportDuration(TELEPORT_DURATION);
                  });
      lines.add(display);
    }
  }

  /** Re-renders every line, animating {@code <rainbow>} using the given phase. */
  void update(int phase, Map<String, String> placeholders) {
    for (int i = 0; i < lines.size(); i++) {
      String animated = templates.get(i).replace("<rainbow>", "<rainbow:" + phase + ">");
      lines.get(i).text(Text.parse(animated, null, placeholders));
    }
  }

  /** Keeps the hologram positioned above the moving boss, recomputing the head offset live. */
  void follow(LivingEntity boss) {
    Location base = boss.getLocation();
    int count = lines.size();
    for (int i = 0; i < count; i++) {
      TextDisplay display = lines.get(i);
      if (display.isValid()) {
        display.teleport(base.clone().add(0, offsetFor(boss, i, count), 0));
      }
    }
  }

  /** Removes all hologram entities. */
  void remove() {
    lines.forEach(TextDisplay::remove);
    lines.clear();
  }

  /** Vertical offset of line {@code i} (top line first) above the boss's feet. */
  private static double offsetFor(LivingEntity boss, int i, int count) {
    double head = boss.getHeight() + HEAD_GAP;
    return head + (count - 1 - i) * LINE_SPACING;
  }
}
