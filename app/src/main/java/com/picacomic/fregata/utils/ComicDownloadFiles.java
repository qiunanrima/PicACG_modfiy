package com.picacomic.fregata.utils;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;

public final class ComicDownloadFiles {
    private ComicDownloadFiles() {}

    public static boolean reusable(File file, long downloadedBytes) {
        return file.isFile() && file.canRead() && file.length() > 0L &&
                (downloadedBytes <= 0L || file.length() == downloadedBytes);
    }

    /** Called under the download commit lock. Never expose an incomplete final file. */
    public static void commit(File pending, File destination) throws IOException {
        File parent = destination.getParentFile();
        if (!parent.isDirectory() && !parent.mkdirs() && !parent.isDirectory()) {
            throw new IOException("Cannot create " + parent);
        }
        File staged = File.createTempFile(".comic-download-", ".part", parent);
        try {
            try (FileInputStream input = new FileInputStream(pending); FileOutputStream output = new FileOutputStream(staged)) {
                byte[] buffer = new byte[16384];
                int read;
                while ((read = input.read(buffer)) != -1) output.write(buffer, 0, read);
                output.getFD().sync();
            }
            if (staged.length() != pending.length() || staged.length() == 0L) {
                throw new IOException("Cannot commit downloaded image " + destination);
            }
            if (!staged.renameTo(destination)) {
                // Android's rename replaces an existing target atomically. Some removable
                // filesystems refuse replacement; retain a rollback copy on those volumes.
                File backup = File.createTempFile(".comic-previous-", ".part", parent);
                backup.delete();
                if (!destination.isFile() || !destination.renameTo(backup)) {
                    throw new IOException("Cannot replace downloaded image " + destination);
                }
                if (!staged.renameTo(destination)) {
                    if (!backup.renameTo(destination)) {
                        throw new IOException("Cannot restore downloaded image; retained at " + backup);
                    }
                    throw new IOException("Cannot commit downloaded image " + destination);
                }
                backup.delete();
            }
        } finally {
            staged.delete();
        }
    }
}
