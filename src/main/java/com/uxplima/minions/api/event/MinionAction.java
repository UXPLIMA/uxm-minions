package com.uxplima.minions.api.event;

import org.bukkit.Location;

import com.uxplima.minions.domain.MinionId;
import com.uxplima.minions.domain.MinionTypeId;

public interface MinionAction {

    MinionId minion();

    java.util.UUID owner();

    MinionTypeId type();

    int level();

    Location where();
}
