package com.uxplima.minions.application.port;

import java.util.UUID;

import com.uxplima.minions.domain.Minion;
import com.uxplima.minions.domain.MinionId;

public interface MinionView {

    void show(Minion minion, UUID viewer);

    void hide(MinionId minion, UUID viewer);

    void refresh(Minion minion);

    void animate(MinionId minion);

    void forget(MinionId minion);
}
