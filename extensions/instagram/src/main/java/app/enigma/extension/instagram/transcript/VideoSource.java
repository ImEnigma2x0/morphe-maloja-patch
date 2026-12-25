package app.enigma.extension.instagram.transcript;

import android.util.Xml;

import org.xmlpull.v1.XmlPullParser;

import java.io.StringReader;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

final class VideoSource {
    final String subtitlesUrl;
    final List<String> audioUrls;

    private VideoSource(String subtitlesUrl, List<String> audioUrls) {
        this.subtitlesUrl = subtitlesUrl;
        this.audioUrls = audioUrls;
    }

    static VideoSource of(Object media) {
        Object subtitles = InstagramBridge.read(media, "video_subtitles_uri");
        Set<String> urls = new LinkedHashSet<>();
        Object manifest = InstagramBridge.read(media, "video_dash_manifest");
        if (manifest instanceof String) {
            String audio = dashAudio((String) manifest);
            if (audio != null) urls.add(audio);
        }
        Object versions = InstagramBridge.read(media, "video_versions");
        if (versions instanceof List) {
            List<?> list = (List<?>) versions;
            for (int i = list.size() - 1; i >= 0; i--) {
                Object version = list.get(i);
                String url = version == null ? null : InstagramBridge.videoUrl(version);
                if (url != null && !url.isEmpty()) urls.add(url);
            }
        }
        String subtitlesUrl = subtitles instanceof String && !((String) subtitles).isEmpty() ? (String) subtitles : null;
        return new VideoSource(subtitlesUrl, new ArrayList<>(urls));
    }

    private static String dashAudio(String manifest) {
        try {
            XmlPullParser parser = Xml.newPullParser();
            parser.setInput(new StringReader(manifest));
            String setMimeType = null;
            boolean audio = false;
            String best = null;
            int bestBandwidth = -1;
            int bandwidth = 0;
            for (int event = parser.getEventType(); event != XmlPullParser.END_DOCUMENT; event = parser.next()) {
                if (event != XmlPullParser.START_TAG) continue;
                String name = parser.getName();
                if ("AdaptationSet".equals(name)) {
                    setMimeType = parser.getAttributeValue(null, "mimeType");
                    audio = false;
                } else if ("Representation".equals(name)) {
                    String mimeType = parser.getAttributeValue(null, "mimeType");
                    if (mimeType == null) mimeType = setMimeType;
                    audio = mimeType != null && mimeType.startsWith("audio/");
                    bandwidth = parseInt(parser.getAttributeValue(null, "bandwidth"));
                } else if ("BaseURL".equals(name) && audio) {
                    String url = parser.nextText().trim();
                    if (!url.isEmpty() && bandwidth > bestBandwidth) {
                        best = url;
                        bestBandwidth = bandwidth;
                    }
                }
            }
            return best;
        } catch (Exception e) {
            return null;
        }
    }

    private static int parseInt(String value) {
        try {
            return value == null ? 0 : Integer.parseInt(value);
        } catch (NumberFormatException e) {
            return 0;
        }
    }
}
