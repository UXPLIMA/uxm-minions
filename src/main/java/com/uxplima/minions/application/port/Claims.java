package com.uxplima.minions.application.port;

import java.util.Optional;
import java.util.UUID;

import com.uxplima.minions.domain.BlockPosition;

public interface Claims {

    boolean installed();

    Optional<String> claimAt(BlockPosition position);

    boolean mayBuild(UUID player, BlockPosition position);

    boolean isLeaderAt(UUID player, BlockPosition position);

    static Claims none() {
        return new Claims() {
            @Override
            public boolean installed() {
                return false;
            }

            @Override
            public Optional<String> claimAt(BlockPosition position) {
                return Optional.empty();
            }

            @Override
            public boolean mayBuild(UUID player, BlockPosition position) {
                return true;
            }

            @Override
            public boolean isLeaderAt(UUID player, BlockPosition position) {
                return false;
            }
        };
    }
}
