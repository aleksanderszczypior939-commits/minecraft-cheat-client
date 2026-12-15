package pl.lumen.client.core;

public enum Category {
    COMBAT("Combat", "⚔"),
    MOVEMENT("Movement", "➤"),
    PLAYER("Player", "☺"),
    VISUALS("Visuals", "◉"),
    WORLD("World", "▦"),
    MISC("Misc", "⚙");

    public final String title;
    public final String glyph;

    Category(String title, String glyph) {
        this.title = title;
        this.glyph = glyph;
    }
}
