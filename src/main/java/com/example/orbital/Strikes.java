package com.example.orbital;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

import net.fabricmc.fabric.api.networking.v1.PlayerLookup;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/** Server side: damage, crater, sounds, particles and the screen shader. */
final class Strikes {
    private static final int RADIUS = 12; // crater radius: change for a bigger or smaller hole
    private static final List<Strike> ACTIVE = new ArrayList<>();
    private static final Map<String, String> EFFECTS = new HashMap<>();
    private static final Set<String> STALE = new HashSet<>();

    static boolean start(ServerLevel level, Vec3 pos) {
        if (ACTIVE.size() >= 3) {
            return false;
        }
        ACTIVE.add(new Strike(level, pos));
        StrikePayload payload = new StrikePayload(pos.x, pos.y, pos.z);
        for (ServerPlayer player : PlayerLookup.level(level)) {
            ServerPlayNetworking.send(player, payload);
        }
        sound(level, pos, "block.beacon.activate", 12.0F, 0.6F);
        sound(level, pos, "block.conduit.activate", 12.0F, 0.5F);
        return true;
    }

    static void tick(MinecraftServer server) {
        Iterator<Strike> iterator = ACTIVE.iterator();
        while (iterator.hasNext()) {
            Strike strike = iterator.next();
            strike.tick();
            if (strike.age >= OrbitalMod.LIFETIME) {
                iterator.remove();
            }
        }
        syncShaders(server);
    }

    static void markStale(ServerPlayer player) {
        STALE.add(player.getScoreboardName());
    }

    static void reset() {
        ACTIVE.clear();
        EFFECTS.clear();
        STALE.clear();
    }

    /** Turns the full screen shader on and off for players near a strike. */
    private static void syncShaders(MinecraftServer server) {
        if (ACTIVE.isEmpty() && EFFECTS.isEmpty() && STALE.isEmpty()) {
            return;
        }
        for (ServerPlayer player : server.getPlayerList().getPlayers()) {
            String name = player.getScoreboardName();
            if (STALE.remove(name)) { // left over from before a disconnect
                command(server, "posteffect remove " + name + " orbital:charge");
                command(server, "posteffect remove " + name + " orbital:blast");
                EFFECTS.remove(name);
            }
            String wanted = null;
            for (Strike strike : ACTIVE) {
                if (strike.level != player.level() || player.distanceToSqr(strike.pos) > 200.0 * 200.0) {
                    continue;
                }
                if (strike.age >= OrbitalMod.CHARGE && strike.age < OrbitalMod.BEAM_END) {
                    wanted = "orbital:blast";
                } else if (strike.age < OrbitalMod.CHARGE && wanted == null) {
                    wanted = "orbital:charge";
                }
            }
            String current = EFFECTS.get(name);
            if (Objects.equals(wanted, current)) {
                continue;
            }
            if (current != null) {
                command(server, "posteffect remove " + name + " " + current);
                EFFECTS.remove(name);
            }
            if (wanted != null) {
                command(server, "posteffect add " + name + " " + wanted);
                EFFECTS.put(name, wanted);
            }
        }
    }

    private static void command(MinecraftServer server, String command) {
        server.getCommands().performPrefixedCommand(
                server.createCommandSourceStack().withSuppressedOutput(), command);
    }

    private static void sound(ServerLevel level, Vec3 pos, String name, float volume, float pitch) {
        level.playSound(null, pos.x, pos.y, pos.z,
                SoundEvent.createVariableRangeEvent(Identifier.withDefaultNamespace(name)),
                SoundSource.PLAYERS, volume, pitch);
    }

    private static final class Strike {
        private final ServerLevel level;
        private final Vec3 pos;
        private final BlockPos center;
        private int age;
        private double carved;

        private Strike(ServerLevel level, Vec3 pos) {
            this.level = level;
            this.pos = pos;
            this.center = BlockPos.containing(pos);
        }

        private void tick() {
            age++;
            RandomSource random = level.getRandom();
            if (age < OrbitalMod.CHARGE) {
                for (int i = 0; i < 4; i++) {
                    double angle = random.nextDouble() * Math.PI * 2;
                    double radius = 3 + random.nextDouble() * 9;
                    particles(ParticleTypes.ELECTRIC_SPARK, pos.x + Math.cos(angle) * radius, pos.y + 0.3,
                            pos.z + Math.sin(angle) * radius, 3, 0.2, 0.1);
                }
                if (age == 30) {
                    sound(level, pos, "entity.warden.sonic_charge", 12.0F, 0.7F);
                }
                return;
            }
            if (age == OrbitalMod.CHARGE) {
                sound(level, pos, "entity.lightning_bolt.thunder", 16.0F, 0.6F);
                sound(level, pos, "entity.lightning_bolt.impact", 16.0F, 0.5F);
                sound(level, pos, "entity.warden.sonic_boom", 16.0F, 0.5F);
                sound(level, pos, "block.end_portal.spawn", 12.0F, 0.8F);
            }
            if (age < OrbitalMod.BEAM_END) {
                carve(random);
                if (age % 5 == 0) {
                    level.explode(null, pos.x, pos.y - random.nextInt(8), pos.z, 9.0F, false,
                            Level.ExplosionInteraction.NONE);
                }
                double ring = (age - OrbitalMod.CHARGE) % 30 * 0.8 + 3;
                for (int i = 0; i < 12; i++) {
                    double angle = i * Math.PI / 6 + age * 0.2;
                    particles(ParticleTypes.LARGE_SMOKE, pos.x + Math.cos(angle) * ring, pos.y + 0.5,
                            pos.z + Math.sin(angle) * ring, 2, 0.4, 0.02);
                }
                particles(ParticleTypes.LAVA, pos.x, pos.y + 1, pos.z, 12, 3.0, 0.0);
                particles(ParticleTypes.FLAME, pos.x, pos.y + 1, pos.z, 40, 1.0, 0.6);
            } else {
                if (age == OrbitalMod.BEAM_END) {
                    sound(level, pos, "block.beacon.deactivate", 16.0F, 0.5F);
                }
                particles(ParticleTypes.CAMPFIRE_SIGNAL_SMOKE, pos.x, pos.y - 4, pos.z, 6, 4.0, 0.02);
            }
        }

        private void particles(ParticleOptions particle, double x, double y, double z,
                               int count, double spread, double speed) {
            level.sendParticles(particle, true, true, x, y, z, count, spread, spread, spread, speed);
        }

        /** Digs the crater a ring at a time so the game does not freeze. */
        private void carve(RandomSource random) {
            if (carved >= RADIUS) {
                return;
            }
            double inner = carved;
            double outer = Math.min(RADIUS, inner + 0.35);
            carved = outer;
            BlockPos.MutableBlockPos block = new BlockPos.MutableBlockPos();
            for (int dx = -RADIUS; dx <= RADIUS; dx++) {
                for (int dz = -RADIUS; dz <= RADIUS; dz++) {
                    double distance = Math.sqrt(dx * dx + dz * dz);
                    if (distance < inner || distance >= outer) {
                        continue;
                    }
                    double edge = distance / RADIUS;
                    int depth = (int) (9 * (1 - edge * edge)) + (distance < 4 ? 24 : 0) + random.nextInt(2);
                    int bottom = center.getY() - depth;
                    for (int y = center.getY() + 24; y >= bottom; y--) {
                        block.set(center.getX() + dx, y, center.getZ() + dz);
                        BlockState state = level.getBlockState(block);
                        if (!state.isAir() && state.getDestroySpeed(level, block) >= 0.0F) {
                            level.setBlock(block, Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS);
                        }
                    }
                    block.set(center.getX() + dx, bottom - 1, center.getZ() + dz);
                    scorch(block, random);
                }
            }
        }

        private void scorch(BlockPos block, RandomSource random) {
            BlockState state = level.getBlockState(block);
            if (state.isAir() || state.getDestroySpeed(level, block) < 0.0F) {
                return;
            }
            Block burnt = switch (random.nextInt(8)) {
                case 0, 1, 2 -> Blocks.MAGMA_BLOCK;
                case 3, 4, 5 -> Blocks.BLACKSTONE;
                case 6 -> Blocks.BASALT;
                default -> Blocks.CRYING_OBSIDIAN;
            };
            level.setBlock(block, burnt.defaultBlockState(), Block.UPDATE_CLIENTS);
            if (random.nextInt(7) == 0) {
                level.setBlock(block.above(), Blocks.FIRE.defaultBlockState(), Block.UPDATE_CLIENTS);
            }
        }
    }
}
