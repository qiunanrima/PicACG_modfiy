package com.picacomic.fregata.utils;

import com.picacomic.fregata.objects.databaseTable.DownloadComicPageObject;
import java.util.ArrayList;
import java.util.List;

public final class ComicPageStore {
    private ComicPageStore() {}

    public static boolean hasLegacyOrder(String comicId, String episodeId) {
        return DownloadComicPageObject.count(DownloadComicPageObject.class,
                "comic_id = ? and episode_id = ? and (page_order is null or page_order <= 0)",
                new String[]{comicId, episodeId}) > 0;
    }

    public static boolean hasCompleteOrder(String comicId, String episodeId, int total) {
        if (total <= 0 || hasLegacyOrder(comicId, episodeId)) return false;
        List<DownloadComicPageObject> pages = DownloadComicPageObject.findWithQuery(
                DownloadComicPageObject.class,
                "SELECT * FROM download_comic_page_object WHERE comic_id = ? and episode_id = ? ORDER BY page_order ASC, id ASC",
                comicId, episodeId);
        if (pages == null || pages.size() != total) return false;
        for (int index = 0; index < pages.size(); index++) {
            if (pages.get(index).getPageOrder() != index + 1) return false;
        }
        return true;
    }

    public static List<DownloadComicPageObject> loadBlock(String comicId, String episodeId, int offset, int limit) {
        if (hasLegacyOrder(comicId, episodeId)) {
            // Old rows contain no authoritative order. Preserve their previous behavior, never
            // invent page numbers from IDs. An online read/download repairs orders from the API.
            return DownloadComicPageObject.findWithQuery(DownloadComicPageObject.class,
                    "SELECT * FROM download_comic_page_object WHERE comic_id = ? and episode_id = ? ORDER BY id ASC LIMIT ? OFFSET ?",
                    comicId, episodeId, Integer.toString(limit), Integer.toString(offset));
        }
        List<DownloadComicPageObject> rows = DownloadComicPageObject.findWithQuery(
                DownloadComicPageObject.class,
                "SELECT * FROM download_comic_page_object WHERE comic_id = ? and episode_id = ? and page_order > ? and page_order <= ? ORDER BY page_order ASC, id ASC",
                comicId, episodeId, Integer.toString(offset), Integer.toString(offset + limit));
        List<DownloadComicPageObject> contiguous = new ArrayList<>();
        if (rows != null) {
            for (DownloadComicPageObject row : rows) {
                if (row.getPageOrder() != offset + contiguous.size() + 1) break;
                contiguous.add(row);
            }
        }
        return contiguous;
    }
}
