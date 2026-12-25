package app.enigma.extension.instagram.transcript;

import java.util.regex.Pattern;

public final class Subtitles {
    private static final Pattern TAG = Pattern.compile("<[^>]*>");

    private Subtitles() {
    }

    public static String toPlainText(String source) {
        StringBuilder text = new StringBuilder();
        String previous = "";
        String normalized = source.replace("\uFEFF", "").replace("\r\n", "\n").replace('\r', '\n');
        for (String block : normalized.split("\n[ \t]*\n")) {
            String[] lines = block.trim().split("\n");
            int start = -1;
            for (int i = 0; i < lines.length; i++) {
                if (lines[i].contains("-->")) {
                    start = i + 1;
                    break;
                }
            }
            if (start < 0) continue;
            for (int i = start; i < lines.length; i++) {
                String line = unescape(TAG.matcher(lines[i]).replaceAll("")).trim();
                if (line.isEmpty() || line.equals(previous)) continue;
                if (text.length() > 0) text.append(' ');
                text.append(line);
                previous = line;
            }
        }
        return text.toString();
    }

    public static String cleanWhisper(String source) {
        StringBuilder text = new StringBuilder();
        for (String line : source.split("\n")) {
            String clean = line.trim();
            if (clean.isEmpty()) continue;
            if (text.length() > 0) text.append(' ');
            text.append(clean);
        }
        return text.toString();
    }

    private static String unescape(String text) {
        return text.replace("&lt;", "<").replace("&gt;", ">").replace("&nbsp;", " ")
                .replace("&quot;", "\"").replace("&#39;", "'").replace("&amp;", "&");
    }
}
