package pl.chatnames.chat;

import net.minecraft.text.*;
import net.minecraft.util.Formatting;

import java.util.List;

public class TextRecolorer {

    public static Text recolor(Text original, String nick, Formatting color) {
        String fullText = original.getString();

        int separatorIdx = fullText.indexOf("»");
        if (separatorIdx < 0) separatorIdx = fullText.indexOf(":");
        if (separatorIdx < 0) return original;

        return recolorTree(original, separatorIdx, color, new int[]{0});
    }

    private static MutableText recolorTree(Text node, int separatorIdx, Formatting color, int[] pos) {
        String literal = getDirectText(node);
        Style baseStyle = node.getStyle();
        MutableText result;

        if (!literal.isEmpty()) {
            int start = pos[0];
            int end = start + literal.length();

            if (end <= separatorIdx) {
                result = Text.literal(literal).setStyle(baseStyle);
            } else if (start >= separatorIdx) {
                result = Text.literal(literal).setStyle(baseStyle.withColor(color));
            } else {
                int splitAt = separatorIdx - start;
                String before = literal.substring(0, splitAt);
                String after = literal.substring(splitAt);
                result = Text.literal(before).setStyle(baseStyle);
                result.append(Text.literal(after).setStyle(baseStyle.withColor(color)));
            }

            pos[0] = end;
        } else {
            result = Text.empty().setStyle(baseStyle);
        }

        List<Text> siblings = node.getSiblings();
        for (Text sibling : siblings) {
            result.append(recolorTree(sibling, separatorIdx, color, pos));
        }

        return result;
    }

    private static String getDirectText(Text text) {
        if (text.getContent() instanceof PlainTextContent ptc) {
            return ptc.string();
        }
        if (text.getContent() instanceof PlainTextContent.Literal lit) {
            return lit.string();
        }
        return "";
    }
}
