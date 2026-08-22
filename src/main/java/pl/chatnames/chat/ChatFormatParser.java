package pl.chatnames.chat;

public class ChatFormatParser {

    public static class ParseResult {
        public String nick;
        public String messagePart;
        public int messageStartIndex;

        public ParseResult(String nick, String messagePart, int idx) {
            this.nick = nick;
            this.messagePart = messagePart;
            this.messageStartIndex = idx;
        }
    }

    public static ParseResult parse(String format, String raw) {
        if (raw == null) return null;

        String clean = stripColors(raw);

        // Szukamy separatora "»"
        int sepIdx = clean.indexOf("»");
        if (sepIdx < 0) {
            // Alternatywny separator ":"
            sepIdx = clean.indexOf(":");
            if (sepIdx < 0) return null;
        }

        // Bierzemy tekst przed operatorem »
        String beforeSep = clean.substring(0, sepIdx).trim();
        if (beforeSep.isEmpty()) return null;

        // Dzielimy po spacjach - ostatnie słowo tuż przed » to ZAWSZE nick gracza (ignorujemy rangi NUREK, GVIP itp.)
        String[] words = beforeSep.split("\\s+");
        if (words.length == 0) return null;

        String lastWord = words[words.length - 1].replaceAll("[^a-zA-Z0-9_]", "");
        if (lastWord.length() < 2 || lastWord.length() > 16) return null;

        int rawSepIdx = raw.indexOf("»");
        int msgStart = (rawSepIdx >= 0) ? rawSepIdx + 1 : 0;
        if (msgStart > raw.length()) msgStart = raw.length();

        return new ParseResult(lastWord, raw.substring(msgStart), msgStart);
    }

    public static String stripColors(String s) {
        if (s == null) return "";
        return s.replaceAll("§[0-9a-fk-orA-FK-OR]", "").replaceAll("&[0-9a-fk-orA-FK-OR]", "");
    }
}
