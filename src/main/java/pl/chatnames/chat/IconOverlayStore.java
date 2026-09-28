package pl.chatnames.chat;

/**
 * @deprecated Replaced by NickHolder Duck Interface in ChatHudLine.Visible.
 */
@Deprecated
public class IconOverlayStore {
    public static void put(String lineText, String nick) {}
    public static String get(String lineText) { return null; }
    public static void clear() {}
}
