package com.uxplima.minions.application.port;

import com.uxplima.minions.domain.MinionId;

public interface ToolWear {

    int usedBy(MinionId minion);

    void wear(MinionId minion);

    void reset(MinionId minion);
}
