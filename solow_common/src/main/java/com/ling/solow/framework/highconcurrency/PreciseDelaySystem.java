package com.ling.solow.framework.highconcurrency;

import com.ling.solow.framework.highconcurrency.bean.precisedelay.DataLifecycle;
import com.ling.solow.framework.highconcurrency.bean.precisedelay.DataSlot;

import java.util.Comparator;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.PriorityBlockingQueue;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;

public class PreciseDelaySystem {

    private static final int PRIORITY_QUEUE_CAPACITY = 1000;
    private static final int DEFAULT_CONSUMER_NUM = 4;

    private static final int DEFAULT_MONITOR_RATE = 200; // μs

    // 核心数据结构
    private final ConcurrentHashMap<Integer, DataSlot> dataStore = new ConcurrentHashMap<>();
    private final PriorityBlockingQueue<DataLifecycle> readyQueue = new PriorityBlockingQueue<>(PRIORITY_QUEUE_CAPACITY,
            Comparator.comparingLong(DataLifecycle::getExpectedEndTime));

    // 线程控制
    private static final ScheduledExecutorService producerScheduler = Executors.newScheduledThreadPool(4);
    private final ExecutorService consumerExecutor;
    private final ScheduledExecutorService monitorExecutor;

    private volatile boolean isStarted = false;
    private volatile boolean isRunning = false;

    private final int monitorRate;
    private final TimeUnit monitorUnit;

    private final WorkingObserver workingObserver;

    public interface WorkingObserver {
        void onError(Exception e);
    }

    public PreciseDelaySystem() {
        this(DEFAULT_MONITOR_RATE, TimeUnit.MICROSECONDS, DEFAULT_CONSUMER_NUM);
    }

    public PreciseDelaySystem(int monitorRate, TimeUnit unit) {
        this(monitorRate, unit, DEFAULT_CONSUMER_NUM);
    }

    public PreciseDelaySystem(int monitorRate, TimeUnit unit, int consumerNum) {
        this(monitorRate, unit, DEFAULT_CONSUMER_NUM, null);
    }

    public PreciseDelaySystem(int monitorRate, TimeUnit unit, int consumerNum, WorkingObserver observer) {
        this.monitorRate = monitorRate;
        this.monitorUnit = unit;
        this.workingObserver = observer;

        consumerExecutor = Executors.newFixedThreadPool(consumerNum);
        monitorExecutor = Executors.newSingleThreadScheduledExecutor();
    }

    public void startUp() {
        isStarted = true;

//        monitorExecutor.scheduleAtFixedRate(() -> {
//            try {
//                checkReadyData();
//            } catch (Exception e) {
//                e.printStackTrace();
//                if (null != workingObserver) {
//                    workingObserver.onError(e);
//                }
//            }
//        }, 0, monitorRate, monitorUnit);

        monitorExecutor.scheduleWithFixedDelay(() -> {
            if (!isRunning) {
                return;
            }
            try {
                checkReadyData();
            } catch (Exception e) {
                e.printStackTrace();
                if (null != workingObserver) {
                    workingObserver.onError(e);
                }
            }
        }, 0, monitorRate, monitorUnit);

        // 启动消费者线程
        for (int i = 0; i < 4; i++) {
            consumerExecutor.execute(() -> {
                while (isRunning) {
                    try {
                        consumeData();
                    } catch (InterruptedException e) {
                        Thread.currentThread().interrupt();
                        break;
                    }
                }
            });
        }
    }

    public void pause() {
        isRunning = false;
    }

    public void start() {
        isRunning = true;
        if (!isStarted) {
            startUp();
        }
    }

    public void shutdown() {
        isRunning = false;
        isStarted = false;

        consumerExecutor.shutdown();
        monitorExecutor.shutdown();
    }

    public boolean isRunning() {
        return isRunning;
    }

    public void processNewData(DataLifecycle newData) {
        DataSlot slot = dataStore.computeIfAbsent(newData.getId(), k -> new DataSlot());

        slot.getLock().lock();
        try { // 计算新数据实际剩余延迟时间（考虑已经等待的时间）
            DataLifecycle oldData = slot.getData();
            final long now = System.nanoTime();
            long newRemaining = newData.getSpanNanos(); // 等待时间以新值为准

            newData.isStarting();
            newData.setStartTime(now);
            newData.setExpectedEndTime(now + newData.getSpanNanos());

            if (null == oldData || !oldData.isStarting()) {
                newData.onTimeStart();
            } else {
                // 计算新数据实际剩余延迟时间（考虑已经等待的时间）
                long elapsed = now - oldData.getStartTime();
                long additionalDelay = newData.getSpanNanos() - oldData.getSpanNanos() + elapsed;

                // 只有新数据的完整延迟时间 > 旧数据的剩余时间时才替换
                if (additionalDelay <= 0) {
                    return; // 保留旧数据
                }

                // 尝试取消旧任务（如果有）
                if (slot.getPendingTask() != null) {
                    slot.getPendingTask().cancel(false);
                }
            }

            // 更新数据
            slot.setData(newData);

            // 提交新任务（延迟 = 剩余时间）
            slot.setPendingTask(producerScheduler.schedule(
                    () -> markDataReady(newData, slot),
                    newRemaining,
                    TimeUnit.NANOSECONDS));
        } finally {
            slot.getLock().unlock();
        }
    }

    private void markDataReady(DataLifecycle data, DataSlot slot) {
        slot.getLock().lock();
        try {
            if (slot.getData() == data) { // 验证数据是否仍有效
                readyQueue.put(data);
                slot.setData(null);
                slot.setPendingTask(null);
            }
        } finally {
            slot.getLock().unlock();
        }
    }

    // 监控线程：检查到期数据（弥补可能遗漏的任务）
    private void checkReadyData() {
        for (DataSlot slot : dataStore.values()) {
            if (slot.getLock().tryLock()) {
                try {
                    DataLifecycle data = slot.getData();
                    if (data != null && data.isEnd()) {
                        markDataReady(data, slot);
                    }
                } finally {
                    slot.getLock().unlock();
                }
            }
        }
    }

    // 消费数据
    private void consumeData() throws InterruptedException {
        DataLifecycle data = readyQueue.take();
        long actualDelay = System.nanoTime() - data.getStartTime();

        // 实际消费逻辑
        if (actualDelay > data.getSpanNanos()) {
            data.onTimeEnd();
        }
    }
}
