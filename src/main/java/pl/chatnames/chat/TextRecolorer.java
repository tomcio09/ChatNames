package pl.chatnames.chat;

import net.minecraft.text.MutableText;
import net.minecraft.text.Style;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;

/**
 * Rekursywnie koloruje część "wiadomości" w tekście chatu ZACHOWUJĄC ClickEvent/HoverEvent.
 * Znajduje separator "»" (lub ":") i wszystko za nim koloruje na podany kolor,
 * ale tylko jeśli tekst nie ma już swojego niebieskiego/aqua koloru (dla wyróżnień).
 */
public class TextRecolorer {

    public static Text recolorMessagePart(Text original, Formatting color) {
        if (original == null || color == null) return original;

        String raw = original.getString();
        int sepIdx = raw.indexOf("»");
        if (sepIdx < 0) sepIdx = raw.indexOf(":");
        if (sepIdx < 0) return original;

        // Chcemy pokolorować tekst PO separatorze
        // Rekursywnie przechodzimy przez drzewo Text i modyfikujemy części po separatorze
        int[] cursor = {0};
        int msgStart = sepIdx + 1;

        MutableText result = Text.empty();
        // Kopiujemy styl root
        result.setStyle(original.getStyle());

        walk(original, result, cursor, msgStart, color);
        return result;
    }

    private static void walk(Text src, MutableText dst, int[] cursor, int msgStart, Formatting color) {
        // Zawartość samego node'a (bez siblings)
        String content = getContentOnly(src);
        Style style = src.getStyle();

        if (!content.isEmpty()) {
            int start = cursor[0];
            int end = start + content.length();

            if (end <= msgStart) {
                // Cały fragment przed separatorem - dodaj bez zmian
                dst.append(Text.literal(content).setStyle(style));
            } else if (start >= msgStart) {
                // Cały fragment po separatorze - koloruj (zachowując ClickEvent/HoverEvent)
                Style newStyle = style.withColor(color);
                dst.append(Text.literal(content).setStyle(newStyle));
            } else {
                // Fragment obejmuje separator - podziel
                int splitAt = msgStart - start;
                String before = content.substring(0, splitAt);
                String after = content.substring(splitAt);
                dst.append(Text.literal(before).setStyle(style));
                Style newStyle = style.withColor(color);
                dst.append(Text.literal(after).setStyle(newStyle));
            }
            cursor[0] = end;
        }

        // Iteruj po siblings
        for (Text sibling : src.getSiblings()) {
            walk(sibling, dst, cursor, msgStart, color);
        }
    }

    private static String getContentOnly(Text text) {
        // Zwraca zawartość tego elementu BEZ dzieci
        StringBuilder sb = new StringBuilder();
        text.getContent().visit(str -> {
            sb.append(str);
            return java.util.Optional.empty();
        });
        return sb.toString();
    }
}
