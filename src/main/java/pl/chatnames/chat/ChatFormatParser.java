package pl.chatnames.chat;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class ChatFormatParser {

    private static final Pattern NICK_PATTERN = Pattern.compile("[A-Za-z0-9_]{2,16}");

    public record ParseResult(String nick, String prefix, String messageContent) {}

    public static ParseResult parse(String raw, String format) {
        if (raw == null || raw.isEmpty()) return null;

        String cleanRaw = raw.replaceAll("§[0-9a-fk-orA-FK-OR]", "");

        int separatorIdx = -1;
        String separator = null;

        int idxArrow = cleanRaw.indexOf("»");
        int idxColon = cleanRaw.indexOf(":");

        if (idxArrow >= 0) {
            separatorIdx = idxArrow;
            separator = "»";
        } else if (idxColon >= 0) {
            separatorIdx = idxColon;
            separator = ":";
        }

        if (separatorIdx < 0) return null;

        String beforeSeparator = cleanRaw.substring(0, separatorIdx).trim();
        String afterSeparator = cleanRaw.substring(separatorIdx + separator.length()).trim();

        String nick = null;
        String[] parts = beforeSeparator.split("\\s+");
        for (int i = parts.length - 1; i >= 0; i--) {
            String candidate = parts[i].replaceAll("[^A-Za-z0-9_]", "");
            if (NICK_PATTERN.matcher(candidate).matches()) {
                nick = candidate;
                break;
            }
        }

        if (nick == null) return null;

        String prefix = beforeSeparator.substring(0, beforeSeparator.lastIndexOf(nick)).trim();

        return new ParseResult(nick, prefix, afterSeparator);
    }
}
