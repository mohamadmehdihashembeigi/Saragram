package org.telegram.saragram;

import android.content.Context;

import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.FileLoader;
import org.telegram.messenger.Utilities;

import java.io.File;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

public final class SaragramCacheCleaner {

    public interface SizeCallback {
        void onResult(long bytes);
    }

    private SaragramCacheCleaner() {
    }

    public static void computeCacheSizeAsync(Context context, SizeCallback callback) {
        if (context == null || callback == null) {
            return;
        }
        Utilities.globalQueue.postRunnable(() -> {
            long total = 0L;
            for (File dir : getSafeCacheDirs(context)) {
                total += dirSize(dir);
            }
            final long result = total;
            AndroidUtilities.runOnUIThread(() -> callback.onResult(result));
        });
    }

    public static void clearCacheAsync(Context context, SizeCallback callback) {
        if (context == null || callback == null) {
            return;
        }
        Utilities.globalQueue.postRunnable(() -> {
            long freed = 0L;
            for (File dir : getSafeCacheDirs(context)) {
                freed += deleteContents(dir);
            }
            final long result = freed;
            AndroidUtilities.runOnUIThread(() -> callback.onResult(result));
        });
    }

    private static List<File> getSafeCacheDirs(Context context) {
        List<File> dirs = new ArrayList<>();
        Set<String> seen = new HashSet<>();
        addDir(dirs, seen, context.getCacheDir());
        addDir(dirs, seen, context.getExternalCacheDir());
        int[] mediaDirs = new int[]{
                FileLoader.MEDIA_DIR_CACHE,
                FileLoader.MEDIA_DIR_IMAGE,
                FileLoader.MEDIA_DIR_VIDEO,
                FileLoader.MEDIA_DIR_AUDIO,
                FileLoader.MEDIA_DIR_DOCUMENT
        };
        for (int type : mediaDirs) {
            try {
                addDir(dirs, seen, FileLoader.getDirectory(type));
            } catch (Throwable ignore) {
            }
        }
        return dirs;
    }

    private static void addDir(List<File> list, Set<String> seen, File dir) {
        if (dir == null || !dir.exists() || !dir.isDirectory()) {
            return;
        }
        try {
            String path = dir.getCanonicalPath();
            if (seen.add(path)) {
                list.add(dir);
            }
        } catch (Exception ignore) {
        }
    }

    private static long dirSize(File file) {
        if (file == null || !file.exists()) {
            return 0L;
        }
        if (file.isFile()) {
            return isProtectedFile(file) ? 0L : file.length();
        }
        long total = 0L;
        File[] children = file.listFiles();
        if (children != null) {
            for (File child : children) {
                total += dirSize(child);
            }
        }
        return total;
    }

    private static long deleteContents(File dir) {
        if (dir == null || !dir.exists() || !dir.isDirectory()) {
            return 0L;
        }
        long freed = 0L;
        File[] children = dir.listFiles();
        if (children == null) {
            return 0L;
        }
        for (File child : children) {
            if (child.isDirectory()) {
                if ("saragram_updates".equals(child.getName())) {
                    continue;
                }
                freed += deleteContents(child);
                child.delete();
            } else if (!isProtectedFile(child)) {
                long len = child.length();
                if (child.delete()) {
                    freed += len;
                }
            }
        }
        return freed;
    }

    private static boolean isProtectedFile(File file) {
        String name = file.getName();
        return ".nomedia".equals(name)
                || name.endsWith(".db")
                || name.endsWith(".db-wal")
                || name.endsWith(".db-shm")
                || name.contains("saragram_custom_font");
    }
}
