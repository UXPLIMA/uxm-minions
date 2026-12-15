package com.uxplima.minions.application.port;

import com.uxplima.minions.domain.BlockPosition;

public interface WorkQueue {

    void atBlock(BlockPosition where, Runnable work);

    void async(Runnable work);
}
