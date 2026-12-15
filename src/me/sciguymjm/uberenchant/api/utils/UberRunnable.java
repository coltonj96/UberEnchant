package me.sciguymjm.uberenchant.api.utils;

import me.sciguymjm.uberenchant.utils.Scheduler;
import org.bukkit.entity.Entity;
import org.bukkit.scheduler.BukkitRunnable;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

public class UberRunnable extends BukkitRunnable {

    private static UberRunnable instance;

    private static final Map<String, UberTask> actions = new ConcurrentHashMap<>();
    private static final Map<String, EntityTask> entityTasks = new ConcurrentHashMap<>();
    private Runnable cancelTimer;

    private UberRunnable() {
        start();
    }

    public static synchronized UberRunnable getInstance() {
        if (instance == null)
            instance = new UberRunnable();
        return instance;
    }

    /** For global tasks that do not access entities or world state. */
    public static void addTask(String key, UberTask task) {
        actions.put(key, task);
    }

    public static void addTask(Entity owner, String key, UberTask task) {
        entityTasks.compute(key, (id, previous) -> {
            if (previous != null)
                previous.cancel.run();
            EntityTask next = new EntityTask(owner, id, task);
            return next.cancel == null ? null : next;
        });
    }

    public void start() {
        cancelTimer = Scheduler.repeat(null, this, null);
    }

    public void stop() {
        cancelTimer.run();
        actions.clear();
        entityTasks.values().forEach(task -> task.cancel.run());
        entityTasks.clear();
        instance = null;
    }

    @Override
    public void run() {
        actions.entrySet().removeIf(action -> !action.getValue().update());
    }

    private static final class EntityTask {
        private final String key;
        private final UberTask task;
        private final Runnable cancel;

        EntityTask(Entity owner, String key, UberTask task) {
            this.key = key;
            this.task = task;
            cancel = Scheduler.repeat(owner, this::tick, this::retire);
        }

        void tick() {
            if (!task.update()) {
                cancel.run();
                retire();
            }
        }

        void retire() {
            entityTasks.remove(key, this);
        }
    }
}
