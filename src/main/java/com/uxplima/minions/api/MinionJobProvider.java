package com.uxplima.minions.api;

public interface MinionJobProvider {

    String id();

    JobOutcome perform(JobRequest request);
}
