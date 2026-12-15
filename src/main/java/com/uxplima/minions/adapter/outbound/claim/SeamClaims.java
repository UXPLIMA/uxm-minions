package com.uxplima.minions.adapter.outbound.claim;

import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

import org.bukkit.Server;
import org.bukkit.World;

import com.uxplima.minions.application.port.Claims;
import com.uxplima.minions.domain.BlockPosition;
import com.uxplima.uxmlib.claim.ClaimProvider;
import com.uxplima.uxmlib.claim.ClaimWorld;
import org.jspecify.annotations.Nullable;

public final class SeamClaims implements Claims {

    private final ClaimProvider provider;

    private final Server server;

    public SeamClaims(ClaimProvider provider, Server server) {
        this.provider = Objects.requireNonNull(provider, "provider");
        this.server = Objects.requireNonNull(server, "server");
    }

    @Override
    public boolean installed() {
        return provider.active();
    }

    @Override
    public Optional<String> claimAt(BlockPosition position) {
        Objects.requireNonNull(position, "position");
        if (!provider.active()) {
            return Optional.empty();
        }
        ClaimWorld world = worldOf(position);
        if (world == null) {
            return Optional.empty();
        }
        return provider.claimAt(world, position.x(), position.z())
                .flatMap(ClaimProvider.ClaimLookup::owner)
                .map(UUID::toString);
    }

    @Override
    public boolean mayBuild(UUID player, BlockPosition position) {
        Objects.requireNonNull(player, "player");
        Objects.requireNonNull(position, "position");
        if (!provider.active()) {
            return true;
        }
        ClaimWorld world = worldOf(position);
        if (world == null) {
            return true;
        }
        Optional<ClaimProvider.ClaimLookup> claim = provider.claimAt(world, position.x(), position.z());
        if (claim.isEmpty()) {
            return true;
        }
        ClaimProvider.ClaimLookup lookup = claim.get();
        return !lookup.isBanned(player) && lookup.isTrusted(player);
    }

    @Override
    public boolean isLeaderAt(UUID player, BlockPosition position) {
        Objects.requireNonNull(player, "player");
        Objects.requireNonNull(position, "position");
        if (!provider.active()) {
            return false;
        }
        ClaimWorld world = worldOf(position);
        if (world == null) {
            return false;
        }
        return provider.claimAt(world, position.x(), position.z())
                .map(claim -> claim.isOwner(player))
                .orElse(false);
    }

    private @Nullable ClaimWorld worldOf(BlockPosition position) {
        World world = server.getWorld(position.world());
        return world == null ? null : ClaimWorld.of(world);
    }
}
