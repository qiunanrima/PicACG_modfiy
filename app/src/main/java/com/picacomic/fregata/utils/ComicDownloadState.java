package com.picacomic.fregata.utils;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.ArrayList;
import java.util.List;

/** Serializes deletion with download commits and invalidates queued work and reader callbacks. */
public final class ComicDownloadState {
    public static final Object LOCK = new Object();
    private static final Map<String, Long> generations = new HashMap<>();
    private static final Map<String, Set<Runnable>> cancellations = new HashMap<>();
    private static final Map<Long, Task> tasks = new HashMap<>();
    private static long nextToken;

    /** A reservation exists before starting the service, including while its Intent is queued. */
    public static final class Task {
        public final String comicId;
        public final String episodeId;
        public final long generation;
        public final long rowId;
        public final long token;
        private Object owner;

        private Task(String comicId, String episodeId, long generation, long rowId) {
            this.comicId = comicId;
            this.episodeId = episodeId;
            this.generation = generation;
            this.rowId = rowId;
            this.token = ++nextToken;
        }
    }

    private ComicDownloadState() {}

    public static Task enqueue(String comicId, String episodeId, long rowId) {
        synchronized (LOCK) {
            if (hasTask(comicId, episodeId, rowId)) return null;
            Task task = new Task(comicId, episodeId, generation(comicId), rowId);
            tasks.put(rowId, task);
            return task;
        }
    }

    public static Task findTask(long rowId, long token) {
        synchronized (LOCK) {
            Task task = tasks.get(rowId);
            return task != null && task.token == token && isCurrent(task.comicId, task.generation) ? task : null;
        }
    }

    public static boolean hasTask(String comicId, String episodeId, long rowId) {
        synchronized (LOCK) {
            Task task = tasks.get(rowId);
            return task != null && task.comicId.equals(comicId) && task.episodeId.equals(episodeId) &&
                    isCurrent(comicId, task.generation);
        }
    }

    public static boolean shouldRecover(String comicId, String episodeId, long rowId, int status) {
        synchronized (LOCK) {
            return (status == 1 || status == 2) && !hasTask(comicId, episodeId, rowId);
        }
    }

    public static boolean attach(Task task, Object owner) {
        synchronized (LOCK) {
            if (findTask(task.rowId, task.token) != task || (task.owner != null && task.owner != owner)) return false;
            task.owner = owner;
            return true;
        }
    }

    public static boolean isOwned(Task task, Object owner) {
        synchronized (LOCK) {
            return task != null && findTask(task.rowId, task.token) == task && task.owner == owner;
        }
    }

    public static List<Task> tasksForOwner(Object owner) {
        synchronized (LOCK) {
            List<Task> owned = new ArrayList<>();
            for (Task task : tasks.values()) {
                if (task.owner == owner) owned.add(task);
            }
            return owned;
        }
    }

    public static void finish(Task task) {
        synchronized (LOCK) {
            if (tasks.get(task.rowId) == task) tasks.remove(task.rowId);
        }
    }

    public static long generation(String comicId) {
        synchronized (LOCK) {
            Long value = generations.get(comicId);
            return value == null ? 0L : value;
        }
    }

    public static boolean isCurrent(String comicId, long generation) {
        return generation(comicId) == generation;
    }

    public static boolean register(String comicId, long generation, Runnable cancel) {
        synchronized (LOCK) {
            if (!isCurrent(comicId, generation)) {
                cancel.run();
                return false;
            }
            cancellations.computeIfAbsent(comicId, key -> new HashSet<>()).add(cancel);
            return true;
        }
    }

    public static void unregister(String comicId, Runnable cancel) {
        synchronized (LOCK) {
            Set<Runnable> callbacks = cancellations.get(comicId);
            if (callbacks != null) {
                callbacks.remove(cancel);
                if (callbacks.isEmpty()) cancellations.remove(comicId);
            }
        }
    }

    /** Caller keeps LOCK through file/DB deletion; commits must check the generation under LOCK. */
    public static void invalidate(String comicId) {
        synchronized (LOCK) {
            generations.put(comicId, generation(comicId) + 1L);
            tasks.values().removeIf(task -> task.comicId.equals(comicId));
            Set<Runnable> callbacks = cancellations.remove(comicId);
            if (callbacks != null) {
                for (Runnable cancel : callbacks) cancel.run();
            }
        }
    }
}
