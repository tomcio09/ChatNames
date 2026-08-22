package pl.chatnames.chat;

import java.util.regex.Pattern;

/**
 * Parsuje format chatu typu "{prefix} {nick} » {wiadomość}"
 * i wyciąga nick z prawdziwej wiadomości.
 */
public class ChatFormatParser {

    public static class ParseResult {
        public String nick;
        public String messagePart; // treść wiadomości (część po separatorze)
        public int messageStartIndex; // indeks w oryginalnym stringu gdzie zaczyna się wiadomość

        public ParseResult(String nick, String messagePart, int idx) {
            this.nick = nick;
            this.messagePart = messagePart;
            this.messageStartIndex = idx;
        }
    }

    /**
     * @param format np. "{prefix} {nick} » {wiadomość}"
     * @param raw plaintext (bez kodów kolorów §)
     * @return nick + message lub null
     */
    public static ParseResult parse(String format, String raw) {
        if (format == null || raw == null) return null;

        // Znajdź separator - to co jest między {nick} a {wiadomość}
        int nickIdx = format.indexOf("{nick}");
        int msgIdx = indexOfMessagePlaceholder(format);
        if (nickIdx < 0 || msgIdx < 0 || msgIdx < nickIdx) return null;

        String separator = format.substring(nickIdx + "{nick}".length(), msgIdx).trim();
        if (separator.isEmpty()) separator = "»";

        // Znajdź separator w raw
        int sepPos = raw.indexOf(separator);
        if (sepPos < 0) return null;

        String beforeSep = raw.substring(0, sepPos).trim();
        String afterSep = raw.substring(sepPos + separator.length());
        // usuń wiodące spacje z wiadomości ale zachowaj indeks
        int msgStart = sepPos + separator.length();
        while (msgStart < raw.length() && raw.charAt(msgStart) == ' ') msgStart++;

        // Nick to ostatni token z beforeSep
        String[] tokens = beforeSep.split("\\s+");
        if (tokens.length == 0) return null;
        String nick = tokens[tokens.length - 1];

        // Sanity: nick musi być rozsądny (litery/cyfry/_)
        if (!nick.matches("[A-Za-z0-9_]{2,20}")) return null;

        return new ParseResult(nick, raw.substring(msgStart), msgStart);
    }

    private static int indexOfMessagePlaceholder(String format) {
        int i = format.indexOf("{wiadomość}");
        if (i >= 0) return i;
        i = format.indexOf("{wiadomosc}");
        if (i >= 0) return i;
        i = format.indexOf("{message}");
        return i;
    }

    // Usuwa kody kolorów § (paragraph)
    public static String stripColors(String s) {
        if (s == null) return null;
        return s.replaceAll("§.", "");
    }
}
