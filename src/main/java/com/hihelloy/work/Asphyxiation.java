package com.hihelloy.work;

import com.projectkorra.projectkorra.GeneralMethods;
import com.projectkorra.projectkorra.ProjectKorra;
import com.projectkorra.projectkorra.ability.AddonAbility;
import com.projectkorra.projectkorra.ability.AirAbility;
import com.projectkorra.projectkorra.configuration.ConfigManager;
import com.projectkorra.projectkorra.region.RegionProtection;
import com.projectkorra.projectkorra.util.DamageHandler;
import net.kyori.adventure.key.Key;
import net.kyori.adventure.sound.Sound;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.ComponentLike;
import net.kyori.adventure.text.format.Style;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.entity.ArmorStand;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;
import org.bukkit.util.Vector;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Unmodifiable;

import java.util.List;

public class Asphyxiation extends AirAbility implements AddonAbility {
    public long cooldown;
    public double damage;
    public static final String path = "ExtraAbilities.Hihelloy.Asphyxiation.";
    public double radius;
    private Location location;
    private Location origin;
    public int particleamount;
    public long duration;
    private long time;
    public int distance;


    public Asphyxiation(Player player) {
        super(player);

        this.time = System.currentTimeMillis();


        Entity target = getTargetInFront(player, 10, 1.5);

        if (target != null) {
            this.origin = target.getLocation().clone().add(0, target.getHeight() / 2, 0);
        } else {
            double offset = 2.0;
            this.origin = player.getEyeLocation().clone().add(
                    player.getEyeLocation().getDirection().normalize().multiply(offset)
            );
        }

        this.location = this.origin.clone();


        this.cooldown = ConfigManager.getConfig().getLong(path + "Cooldown");
        this.damage = ConfigManager.getConfig().getDouble(path + "DamagePerSecond");
        this.radius = ConfigManager.getConfig().getDouble(path + "Radius");
        this.particleamount = ConfigManager.getConfig().getInt(path + "ParticleAmount");
        this.duration = ConfigManager.getConfig().getLong(path + "Duration");
        this.distance = ConfigManager.getConfig().getInt(path + "DistanceFromFace");

        start();
        bPlayer.addCooldown(this);
    }

    @Override
    public void progress() {
        if (!bPlayer.canBendIgnoreCooldowns(this)) {
            remove();
            return;
        }

        if (!player.isSneaking()) {
            remove();
            return;
        }

        if (RegionProtection.isRegionProtected(player, player.getLocation(), this)) {
            remove();
            return;
        }

        if (System.currentTimeMillis() > time + duration) {
            remove();
            return;
        }

        this.location = player.getEyeLocation().add(
                player.getEyeLocation().getDirection().multiply(distance)
        );

        playAirbendingParticles(this.location, this.particleamount, this.radius, this.radius, this.radius);
        for (Entity entity : GeneralMethods.getEntitiesAroundPoint(this.location, this.radius)) {
            if (entity != this.player) {
                DamageHandler.damageEntity(entity, this.damage, this);
                boolean HasAddedPotionEffect = false;
                if (entity instanceof Player p && !HasAddedPotionEffect) {
                    p.addPotionEffect(new PotionEffect(PotionEffectType.BLINDNESS, 5 * 20, 2));
                    HasAddedPotionEffect = true;
                }
                if (!isFolia()) {
                    entity.teleport(this.location);
                } else {
                    entity.teleportAsync(this.location);
                }
                playAirbendingSound(this.location);
            }
        }
    }


    @Override
    public boolean isEnabled() {
        return ConfigManager.getConfig().getBoolean(path + "Enabled", true);
    }

    @Override
    public boolean isSneakAbility() {
        return true;
    }

    @Override
    public boolean isHarmlessAbility() {
        return false;
    }

    @Override
    public long getCooldown() {
        return cooldown;
    }

    @Override
    public String getName() {
        return "Asphyxiation";
    }

    @Override
    public Location getLocation() {
        return this.location;
    }

    @Override
    public void load() {
        Bukkit.getServer().getPluginManager().registerEvents(new AbilityListener(), ProjectKorra.plugin);
        ConfigManager.defaultConfig.get().addDefault(path + "Enabled", true);
        ConfigManager.defaultConfig.get().addDefault(path + "Cooldown", 4000);
        ConfigManager.defaultConfig.get().addDefault(path + "DamagePerSecond", 0.5);
        ConfigManager.defaultConfig.get().addDefault(path + "Radius", 0.5);
        ConfigManager.defaultConfig.get().addDefault(path + "ParticleAmount", 4);
        ConfigManager.defaultConfig.get().addDefault(path + "Duration", 2000);
        ConfigManager.defaultConfig.get().addDefault(path + "DistanceFromFace", 4);
        ConfigManager.languageConfig.get().addDefault(path + "DeathMessage", "{victim} was suffocated by {attacker}'s {ability}.");
        ConfigManager.defaultConfig.save();
        ConfigManager.languageConfig.save();
        ProjectKorra.log.info("Ability " + this.getName() + " by " + this.getAuthor() + " has been loaded in!");
    }


    @Override
    public void stop() {
        ProjectKorra.log.info("Ability " + this.getName() + " by " + this.getAuthor() + " has been stopped!");
    }

    @Override
    public String getAuthor() {
        return "Hihelloy";
    }

    @Override
    public String getVersion() {
        return "v1.0";
    }

    @Override
    public String getInstructions() {
        return "Crouch near a mob/player";
    }

    @Override
    public String getDescription() {
        return "A sneak activated air ability that creates a focused vacuum in front of the player, instantly pulling any enemies near it toward its center while dealing continuous damage. Any entity caught in the effect is briefly blinded and teleported to the location of the vacuum, simulating suffocation, while swirling air particles and sounds emphasize the force of the technique. It is precise, fast, and overwhelming, turning the very air around the target into a weapon.";
    }

    private Entity getTargetInFront(Player player, double range, double radius) {
        Location eye = player.getEyeLocation();
        Vector direction = eye.getDirection().normalize();

        final double step = 0.75;

        for (double d = 0; d <= range; d += step) {
            Location point = eye.clone().add(direction.clone().multiply(d));

            List<Entity> nearby = GeneralMethods.getEntitiesAroundPoint(point, radius);

            for (Entity entity : nearby) {
                if (entity == player) continue;
                if (!entity.isValid()) continue;
                if (entity.isDead()) continue;
                if (entity instanceof ArmorStand) continue;

                return entity;
            }
        }
        return null;
    }

    public static boolean isFolia() {
        try {
            Class.forName("io.papermc.paper.threadedregions.RegionizedServer");
            return true;
        } catch (ClassNotFoundException e) {
            return false;
        }
    }
}
