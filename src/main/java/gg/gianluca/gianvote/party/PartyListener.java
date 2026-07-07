package gg.gianluca.gianvote.party;

import org.bukkit.entity.Player;
import org.bukkit.entity.Projectile;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.entity.EntityDeathEvent;
import org.bukkit.projectiles.ProjectileSource;
import org.jetbrains.annotations.Nullable;

/** Tracks damage dealt to the vote boss and reports its death to the {@link VotePartyManager}. */
public final class PartyListener implements Listener {

  private final VotePartyManager partyManager;

  public PartyListener(VotePartyManager partyManager) {
    this.partyManager = partyManager;
  }

  @EventHandler(ignoreCancelled = true)
  public void onDamage(EntityDamageByEntityEvent event) {
    VoteParty party = partyManager.partyFor(event.getEntity());
    if (party == null) {
      return;
    }
    Player damager = resolvePlayer(event.getDamager());
    if (damager != null) {
      party.recordDamage(damager.getUniqueId(), event.getFinalDamage());
    }
  }

  @EventHandler
  public void onDeath(EntityDeathEvent event) {
    VoteParty party = partyManager.partyFor(event.getEntity());
    if (party == null) {
      return;
    }
    event.getDrops().clear();
    event.setDroppedExp(0);
    Player killer = event.getEntity().getKiller();
    party.onBossDeath(killer == null ? null : killer.getUniqueId());
  }

  @Nullable
  private static Player resolvePlayer(org.bukkit.entity.Entity damager) {
    if (damager instanceof Player player) {
      return player;
    }
    if (damager instanceof Projectile projectile) {
      ProjectileSource shooter = projectile.getShooter();
      if (shooter instanceof Player player) {
        return player;
      }
    }
    return null;
  }
}
