package com.uxplima.minions.application.port;

import java.util.List;
import java.util.Optional;

import com.uxplima.minions.domain.Minion;
import com.uxplima.minions.domain.upgrade.LevelBlocks;

public interface LevelPayment {

    sealed interface Check {

        record Met() implements Check {}

        record Missing(String message) implements Check {}

        record NoPlayer() implements Check {}
    }

    Check check(Minion minion, LevelBlocks blocks);

    Optional<String> payAndReward(Minion minion, LevelBlocks blocks);

    List<String> describe(Minion minion, LevelBlocks blocks);
}
