package me.sciguymjm.uberenchant.utils;

import me.sciguymjm.uberenchant.UberEnchant;
import org.bukkit.Bukkit;
import org.bukkit.entity.Entity;
import org.bukkit.plugin.Plugin;

import java.lang.reflect.Method;
import java.util.function.Consumer;

/** Use Paper's region schedulers when available, keeping Spigot as the compile-time API. */
public final class Scheduler {

    private static final RegionSchedulers regions = RegionSchedulers.find();

    private Scheduler() {}

    public static void global(Runnable action) {
        if (regions == null)
            Bukkit.getScheduler().runTask(UberEnchant.instance(), action);
        else
            invoke(regions.globalExecute, regions.global, UberEnchant.instance(), action);
    }

    public static void later(Entity entity, long ticks, Runnable action) {
        if (regions == null)
            Bukkit.getScheduler().runTaskLater(UberEnchant.instance(), action, ticks);
        else
            invoke(regions.entityExecute, regions.scheduler(entity), UberEnchant.instance(), action, null, ticks);
    }

    public static void forEntity(Entity entity, Runnable action, Runnable retired) {
        if (regions == null) {
            action.run();
            return;
        }
        boolean queued = (boolean) invoke(regions.entityExecute, regions.scheduler(entity),
                UberEnchant.instance(), action, retired, 1L);
        if (!queued && retired != null)
            retired.run();
    }

    /** Returns a cancellation handle. A null owner is for global tasks only. */
    public static Runnable repeat(Entity owner, Runnable action, Runnable retired) {
        Plugin plugin = UberEnchant.instance();
        if (regions == null)
            return Bukkit.getScheduler().runTaskTimer(plugin, action, 1L, 1L)::cancel;

        Consumer<Object> tick = task -> action.run();
        Object task = owner == null
                ? invoke(regions.globalTimer, regions.global, plugin, tick, 1L, 1L)
                : invoke(regions.entityTimer, regions.scheduler(owner), plugin, tick, retired, 1L, 1L);
        // An already retired entity rejects the task without calling the retirement callback.
        return task == null ? null : () -> invoke(regions.cancel, task);
    }

    private static Object invoke(Method method, Object target, Object... args) {
        try {
            return method.invoke(target, args);
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException("Cannot invoke " + method, e);
        }
    }

    private static final class RegionSchedulers {
        final Object global;
        final Method globalExecute, globalTimer, getScheduler, entityExecute, entityTimer, cancel;

        static RegionSchedulers find() {
            Method getter;
            try {
                getter = Bukkit.class.getMethod("getGlobalRegionScheduler");
            } catch (NoSuchMethodException e) {
                return null;
            }
            try {
                return new RegionSchedulers(getter);
            } catch (NoSuchMethodException e) {
                throw new IllegalStateException("Unsupported region scheduler API", e);
            }
        }

        RegionSchedulers(Method getter) throws NoSuchMethodException {
            global = invoke(getter, null);
            Class<?> globalType = getter.getReturnType();
            globalExecute = globalType.getMethod("execute", Plugin.class, Runnable.class);
            globalTimer = globalType.getMethod("runAtFixedRate", Plugin.class, Consumer.class, long.class, long.class);
            getScheduler = Entity.class.getMethod("getScheduler");
            Class<?> entityType = getScheduler.getReturnType();
            entityExecute = entityType.getMethod("execute", Plugin.class, Runnable.class, Runnable.class, long.class);
            entityTimer = entityType.getMethod("runAtFixedRate", Plugin.class, Consumer.class, Runnable.class, long.class, long.class);
            cancel = entityTimer.getReturnType().getMethod("cancel");
        }

        Object scheduler(Entity entity) {
            return invoke(getScheduler, entity);
        }
    }
}
