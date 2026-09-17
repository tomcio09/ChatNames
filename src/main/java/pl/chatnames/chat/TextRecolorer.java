package pl.chatnames.chat;

import net.minecraft.text.MutableText;
import net.minecraft.text.Style;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;

/**
 * Koloruje część "wiadomości" (po separatorze »/:) ZACHOWUJĄC ClickEvent/HoverEvent.
 * Naprawia obsługę tekstu ze znacznikami § w treści.
 */
public class TextRecolorer {

    public static Text recolorMessagePart(Text original, Formatting color) {
        if (original == null || color == null) return original;

        String raw = original.getString();
        int sepIdx = raw.indexOf("»");
        if (sepIdx < 0) sepIdx = raw.indexOf(":");
        if (sepIdx < 0) return original;

        int msgStart = sepIdx + 1;

        MutableText result = Text.empty().setStyle(original.getStyle());
        int[] cursor = {0};
        walk(original, result, cursor, msgStart, color);
        return result;
    }

    private static void walk(Text src, MutableText dst, int[] cursor, int msgStart, Formatting color) {
        String content = getContentOnly(src);
        Style style = src.getStyle();

        if (!content.isEmpty()) {
            processContent(content, style, dst, cursor, msgStart, color);
        }

        for (Text sibling : src.getSiblings()) {
            walk(sibling, dst, cursor, msgStart, color);
        }
    }

    private static void processContent(String content, Style baseStyle, MutableText dst, int[] cursor, int msgStart, Formatting color) {
        int start = cursor[0];
        int end = start + content.length();

        if (end <= msgStart) {
            dst.append(Text.literal(content).setStyle(baseStyle));
        } else if (start >= msgStart) {
            // Cały fragment po separatorze - rozbij po § i pokoloruj tekst
            appendColored(content, baseStyle, dst, color);
        } else {
            int splitAt = msgStart - start;
            String before = content.substring(0, splitAt);
            String after = content.substring(splitAt);
            dst.append(Text.literal(before).setStyle(baseStyle));
            appendColored(after, baseStyle, dst, color);
        }
        cursor[0] = end;
    }

    /**
     * Dzieli tekst po znacznikach § i koloruje każdy segment na docelowy kolor,
     * zachowując inne modyfikatory (bold/italic) oraz styl root (ClickEvent/HoverEvent).
     */
    private static void appendColored(String text, Style baseStyle, MutableText dst, Formatting targetColor) {
        // Prosta wersja: nadpisujemy kolor na cały tekst zachowując base style (ClickEvent/HoverEvent)
        // usuwamy znaczniki § z tekstu i ustawiamy jeden kolor
        String clean = text.replaceAll("§[0-9a-fk-orA-FK-OR]", "");
        Style newStyle = baseStyle.withColor(targetColor);
        dst.append(Text.literal(clean).setStyle(newStyle));
    }

    private static String getContentOnly(Text text) {
        StringBuilder sb = new StringBuilder();
        text.getContent().visit(str -> {
            sb.append(str);
            return java.util.Optional.empty();
        });
        return sb.toString();
    }
}
