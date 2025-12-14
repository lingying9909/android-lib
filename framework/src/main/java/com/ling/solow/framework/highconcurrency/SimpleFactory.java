package com.ling.solow.framework.highconcurrency;

import java.util.concurrent.TimeUnit;

public class SimpleFactory {
    public static PreciseDelaySystem buildPreciseDelay(int monitorRate, TimeUnit unit, int consumerNum, PreciseDelaySystem.WorkingObserver observer) {
        return new PreciseDelaySystem(monitorRate, unit, consumerNum, observer);
    }
}
