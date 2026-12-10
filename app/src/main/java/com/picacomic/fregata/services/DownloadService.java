package com.picacomic.fregata.services;

import android.app.IntentService;
import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.content.Context;
import android.content.Intent;
import android.os.Build;
import androidx.core.app.NotificationCompat;
import androidx.core.content.ContextCompat;
import androidx.localbroadcastmanager.content.LocalBroadcastManager;
import com.picacomic.fregata.R;
import com.picacomic.fregata.b.d;
import com.picacomic.fregata.objects.ComicPageObject;
import com.picacomic.fregata.objects.databaseTable.DbComicDetailObject;
import com.picacomic.fregata.objects.databaseTable.DownloadComicEpisodeObject;
import com.picacomic.fregata.objects.databaseTable.DownloadComicPageObject;
import com.picacomic.fregata.utils.ComicDownloadState;
import com.picacomic.fregata.utils.ComicDownloadFiles;
import com.picacomic.fregata.utils.ComicPageStore;
import com.picacomic.fregata.utils.NetworkSecurityHelper;
import com.picacomic.fregata.utils.b;
import com.picacomic.fregata.utils.c;
import com.picacomic.fregata.utils.e;
import com.picacomic.fregata.utils.g;
import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.Objects;
import okhttp3.Request;

/** IntentService already processes its queue serially. Network work never holds the commit lock. */
public class DownloadService extends IntentService {
    public static final String TAG = "DownloadService";
    public static final String tN = DownloadService.class.getName() + ".progress_update";
    private static final int DOWNLOAD_NOTIFICATION_ID = 2201;
    private static final String DOWNLOAD_CHANNEL_ID = "comic_downloads";
    private static final String GENERATION = "DOWNLOAD_GENERATION";
    private static final String ROW_ID = "DOWNLOAD_ROW_ID";
    private static final String TASK_TOKEN = "DOWNLOAD_TASK_TOKEN";
    private volatile boolean destroyed;
    private volatile Runnable activeCancellation;

    public DownloadService() {
        super(TAG);
    }

    public static void startDownload(Context context, Intent intent) {
        synchronized (ComicDownloadState.LOCK) {
            String comicId = intent.getStringExtra("COMIC_ID");
            String episodeId = intent.getStringExtra("EPISODE_ID");
            DownloadComicEpisodeObject episode = b.ay(comicId, episodeId);
            if (episode == null || episode.getId() == null) return;
            ComicDownloadState.Task task = ComicDownloadState.enqueue(comicId, episodeId, episode.getId());
            if (task == null) return;
            intent.putExtra(GENERATION, task.generation);
            intent.putExtra(ROW_ID, task.rowId);
            intent.putExtra(TASK_TOKEN, task.token);
            try {
                if (episode.getStatus() != 4) {
                    episode.setStatus(1);
                    episode.save();
                }
                ContextCompat.startForegroundService(context, intent);
            } catch (RuntimeException failure) {
                interruptTask(context, task);
                android.util.Log.w(TAG, "Cannot start download service", failure);
            }
        }
    }

    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {
        ComicDownloadState.Task task = taskFromIntent(intent);
        try {
            startForeground(DOWNLOAD_NOTIFICATION_ID, createDownloadNotification());
            synchronized (ComicDownloadState.LOCK) {
                if (!destroyed && task != null) ComicDownloadState.attach(task, this);
            }
            return super.onStartCommand(intent, flags, startId);
        } catch (RuntimeException failure) {
            if (task != null) interruptTask(this, task);
            stopSelf(startId);
            android.util.Log.w(TAG, "Cannot queue download", failure);
            return START_NOT_STICKY;
        }
    }

    @Override
    protected void onHandleIntent(Intent intent) {
        if (intent == null) return;
        ComicDownloadState.Task task = taskFromIntent(intent);
        if (!ComicDownloadState.isOwned(task, this)) return;
        try {
            downloadEpisode(task);
        } catch (Exception failure) {
            interruptTask(this, task);
            android.util.Log.w(TAG, "Download interrupted: " + task.episodeId, failure);
        } finally {
            ComicDownloadState.finish(task);
        }
    }

    private static ComicDownloadState.Task taskFromIntent(Intent intent) {
        return intent == null ? null : ComicDownloadState.findTask(
                intent.getLongExtra(ROW_ID, -1L), intent.getLongExtra(TASK_TOKEN, -1L));
    }

    private static boolean matchesRow(ComicDownloadState.Task task) {
        if (!ComicDownloadState.isCurrent(task.comicId, task.generation)) return false;
        DownloadComicEpisodeObject episode = b.ay(task.comicId, task.episodeId);
        return episode != null && episode.getId() != null && episode.getId().longValue() == task.rowId;
    }

    /** Status cleanup is valid after destruction, but only for this exact reserved attempt. */
    private static void interruptTask(Context context, ComicDownloadState.Task task) {
        synchronized (ComicDownloadState.LOCK) {
            if (ComicDownloadState.findTask(task.rowId, task.token) != task) return;
            try {
                if (matchesRow(task)) {
                    DownloadComicEpisodeObject episode = b.ay(task.comicId, task.episodeId);
                    if (episode.getStatus() == 1 || episode.getStatus() == 2) {
                        episode.setStatus(3);
                        episode.save();
                        Intent progress = new Intent(tN);
                        progress.putExtra("COMIC_ID", task.comicId);
                        progress.putExtra("EPISODE_ID", task.episodeId);
                        progress.putExtra(GENERATION, task.generation);
                        progress.putExtra("DOWNLOAD_FAILED", true);
                        LocalBroadcastManager.getInstance(context).sendBroadcast(progress);
                    }
                }
            } finally {
                ComicDownloadState.finish(task);
            }
        }
    }

    private boolean isCurrent(ComicDownloadState.Task task) {
        return !destroyed && ComicDownloadState.isOwned(task, this) && matchesRow(task);
    }

    private void requireCurrent(ComicDownloadState.Task task) throws IOException {
        if (!isCurrent(task)) throw new IOException("Download was interrupted or removed");
    }

    private boolean registerRequest(ComicDownloadState.Task task, Runnable cancel) {
        synchronized (ComicDownloadState.LOCK) {
            if (!isCurrent(task)) {
                cancel.run();
                return false;
            }
            activeCancellation = cancel;
            return ComicDownloadState.register(task.comicId, task.generation, cancel);
        }
    }

    private void downloadEpisode(ComicDownloadState.Task task) throws Exception {
        String comicId = task.comicId;
        String episodeId = task.episodeId;
        long generation = task.generation;
        synchronized (ComicDownloadState.LOCK) {
            if (!isCurrent(task)) return;
            DownloadComicEpisodeObject episode = b.ay(comicId, episodeId);
            if (episode.getStatus() == 4 && ComicPageStore.hasCompleteOrder(comicId, episodeId, episode.getTotal())) return;
            episode.setStatus(2);
            episode.save();
        }
        DbComicDetailObject comic = b.aw(comicId);
        String comicTitle = comic == null ? "" : comic.getTitle();
        var api = new d(this).dO();
        var client = NetworkSecurityHelper.createClient(this);
        int batches = 1;
        int total = 0;
        int downloaded = 0;
        String title = "";
        Set<String> pageIds = new HashSet<>();
        for (int batch = 1; batch <= batches; batch++) {
            synchronized (ComicDownloadState.LOCK) {
                requireCurrent(task);
            }
            var request = api.e(e.z(this), episodeId, batch);
            Runnable cancel = request::cancel;
            if (!registerRequest(task, cancel)) return;
            com.picacomic.fregata.objects.responses.DataClass.ComicPageResponse.ComicPagesResponse data;
            try {
                var response = request.execute();
                if (!response.isSuccessful() || response.body() == null || response.body().data == null) {
                    throw new IOException("Failed to load batch " + batch);
                }
                data = response.body().data;
            } finally {
                ComicDownloadState.unregister(comicId, cancel);
                activeCancellation = null;
            }
            var pages = data.getPages();
            if (pages == null || pages.getDocs() == null || pages.getPages() < batch ||
                    pages.getPage() != batch || pages.getLimit() <= 0 ||
                    (batch - 1) * pages.getLimit() != downloaded) {
                throw new IOException("Invalid episode batch " + batch);
            }
            if (batch == 1) {
                total = pages.getTotal();
                batches = pages.getPages();
                synchronized (ComicDownloadState.LOCK) {
                    requireCurrent(task);
                    DownloadComicEpisodeObject episode = b.ay(comicId, episodeId);
                    episode.setTotal(total);
                    episode.save();
                }
            } else if (pages.getTotal() != total || pages.getPages() != batches) {
                throw new IOException("Episode changed during download");
            }
            if (data.getEp() == null) throw new IOException("Missing episode metadata");
            title = data.getEp().getTitle();
            for (ComicPageObject page : pages.getDocs()) {
                synchronized (ComicDownloadState.LOCK) {
                    requireCurrent(task);
                }
                if (page.getComicPageId() == null || page.getMedia() == null || !pageIds.add(page.getComicPageId())) {
                    throw new IOException("Invalid or duplicate episode page");
                }
                synchronized (ComicDownloadState.LOCK) {
                    requireCurrent(task);
                    DownloadComicPageObject existing = b.az(comicId, page.getComicPageId());
                    if (existing != null && episodeId.equals(existing.getEpisodeId()) &&
                            Objects.equals(page.getMedia().getPath(), existing.getMediaPath()) &&
                            existing.getStorageFolder() != null && !existing.getStorageFolder().isEmpty()) {
                        File local = new File(existing.getStorageFolder(), episodeId + "/" + existing.getMediaPath());
                        if (ComicDownloadFiles.reusable(local, existing.getDownloadedBytes())) {
                            DownloadComicPageObject stored = new DownloadComicPageObject(comicId, episodeId, existing.getStorageFolder(), page);
                            stored.setPageOrder(downloaded + 1);
                            stored.setDownloadedBytes(local.length());
                            if (!b.a(stored)) throw new IOException("Cannot save resumed page");
                            downloaded++;
                            if (downloaded < total) sendProgress(comicId, episodeId, comicTitle, title, downloaded, total, generation);
                            continue;
                        }
                    }
                }
                var imageCall = client.newCall(new Request.Builder().url(g.b(page.getMedia())).header("User-Agent", "okhttp/3.8.1").build());
                Runnable cancelImage = imageCall::cancel;
                if (!registerRequest(task, cancelImage)) return;
                // Keep in-flight bytes outside the final episode directory. Deletion can run
                // immediately; only a current task may copy the completed file into place.
                File pending = null;
                try {
                    pending = File.createTempFile("comic-download-", ".part", getCacheDir());
                    try (var response = imageCall.execute()) {
                        if (!response.isSuccessful() || response.body() == null) throw new IOException("Image download failed");
                        try (InputStream input = response.body().byteStream(); FileOutputStream output = new FileOutputStream(pending)) {
                            byte[] buffer = new byte[16384];
                            int read;
                            while ((read = input.read(buffer)) != -1) output.write(buffer, 0, read);
                        }
                        if (response.body().contentLength() >= 0L && pending.length() != response.body().contentLength()) {
                            throw new IOException("Incomplete downloaded image");
                        }
                    }
                    if (pending.length() == 0L) throw new IOException("Empty downloaded image");
                    synchronized (ComicDownloadState.LOCK) {
                        requireCurrent(task);
                        String root = c.ec();
                        File file = new File(root, episodeId + "/" + page.getMedia().getPath());
                        ComicDownloadFiles.commit(pending, file);
                        DownloadComicPageObject stored = new DownloadComicPageObject(comicId, episodeId, root, page);
                        stored.setPageOrder(downloaded + 1);
                        stored.setDownloadedBytes(file.length());
                        if (!b.a(stored)) throw new IOException("Cannot save downloaded page");
                        downloaded++;
                        if (downloaded < total) sendProgress(comicId, episodeId, comicTitle, title, downloaded, total, generation);
                    }
                } finally {
                    if (pending != null) pending.delete();
                    ComicDownloadState.unregister(comicId, cancelImage);
                    activeCancellation = null;
                }
            }
        }
        if (downloaded != total) throw new IOException("Incomplete episode " + episodeId);
        synchronized (ComicDownloadState.LOCK) {
            requireCurrent(task);
            // Remove obsolete metadata only after obtaining the complete authoritative directory.
            List<DownloadComicPageObject> oldPages = DownloadComicPageObject.find(DownloadComicPageObject.class,
                    "comic_id = ? and episode_id = ?", comicId, episodeId);
            for (DownloadComicPageObject oldPage : oldPages) {
                if (!pageIds.contains(oldPage.getComicPageId())) oldPage.delete();
            }
            DownloadComicEpisodeObject episode = b.ay(comicId, episodeId);
            episode.setStatus(4);
            episode.save();
            updateComicDownloadStatus(comicId);
            sendProgress(comicId, episodeId, comicTitle, title, downloaded, total, generation);
        }
    }

    private void updateComicDownloadStatus(String comicId) {
        DbComicDetailObject comic = b.aw(comicId);
        if (comic == null) return;
        List<DownloadComicEpisodeObject> episodes = DownloadComicEpisodeObject.find(DownloadComicEpisodeObject.class, "comic_id = ?", comicId);
        boolean complete = !episodes.isEmpty();
        for (DownloadComicEpisodeObject episode : episodes) complete &= episode.getStatus() == 4;
        comic.setDownloadStatus(complete ? 4 : 1);
        comic.setDownloadedAt(System.currentTimeMillis());
        comic.save();
    }

    private void sendProgress(String comicId, String episodeId, String comicTitle, String title, int current, int total, long generation) {
        Intent intent = new Intent(tN);
        intent.putExtra("COMIC_ID", comicId);
        intent.putExtra("EPISODE_ID", episodeId);
        intent.putExtra("COMIC_NAME", comicTitle);
        intent.putExtra("EPISODE_TITLE", title);
        intent.putExtra("PROGRESS_CURRENT", current);
        intent.putExtra("PROGRESS_TOTAL", total);
        intent.putExtra(GENERATION, generation);
        LocalBroadcastManager.getInstance(this).sendBroadcast(intent);
    }

    @Override
    public void onDestroy() {
        Runnable cancel;
        synchronized (ComicDownloadState.LOCK) {
            destroyed = true;
            cancel = activeCancellation;
            activeCancellation = null;
            // Includes accepted Intents still waiting in IntentService's own queue. Reservations
            // awaiting onStartCommand belong to the next service instance and are left alone.
            for (ComicDownloadState.Task task : ComicDownloadState.tasksForOwner(this)) {
                try {
                    interruptTask(this, task);
                } catch (RuntimeException failure) {
                    android.util.Log.w(TAG, "Cannot persist interruption: " + task.episodeId, failure);
                }
            }
        }
        if (cancel != null) cancel.run();
        super.onDestroy();
    }

    private Notification createDownloadNotification() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            NotificationManager manager = (NotificationManager) getSystemService(Context.NOTIFICATION_SERVICE);
            manager.createNotificationChannel(new NotificationChannel(DOWNLOAD_CHANNEL_ID, getString(R.string.download), NotificationManager.IMPORTANCE_LOW));
        }
        return new NotificationCompat.Builder(this, DOWNLOAD_CHANNEL_ID)
                .setSmallIcon(R.drawable.ic_file_download_black_24dp)
                .setContentTitle(getString(R.string.download))
                .setContentText(getString(R.string.alert_continue_download_comic_title))
                .setOngoing(true).setOnlyAlertOnce(true).setPriority(NotificationCompat.PRIORITY_LOW).build();
    }
}
