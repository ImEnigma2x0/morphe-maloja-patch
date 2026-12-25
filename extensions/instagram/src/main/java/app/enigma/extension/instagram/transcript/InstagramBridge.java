package app.enigma.extension.instagram.transcript;

import java.util.List;

public final class InstagramBridge {
    private InstagramBridge() {
    }

    static Object modelValue(Object media, int key) {
        return null;
    }

    static String videoUrl(Object videoVersion) {
        return null;
    }

    static int carouselIndex(Object clipsState) {
        return 0;
    }

    static Object createFeedOption(String name, int ordinal, int icon) {
        return null;
    }

    static Class<?> feedOptionStyleClass() {
        return null;
    }

    static String feedOptionMethodName() {
        return null;
    }

    static String reelOptionMethodName() {
        return null;
    }

    static Object read(Object media, String key) {
        return media == null ? null : modelValue(media, key.hashCode());
    }

    static Object currentMedia(Object media, int index) {
        Object children = read(media, "carousel_media");
        if (!(children instanceof List) || ((List<?>) children).isEmpty()) return media;
        List<?> list = (List<?>) children;
        return list.get(Math.max(0, Math.min(index, list.size() - 1)));
    }

    static boolean isVideo(Object media) {
        Object versions = read(media, "video_versions");
        return versions instanceof List && !((List<?>) versions).isEmpty();
    }
}
