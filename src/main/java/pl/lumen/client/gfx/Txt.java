package pl.lumen.client.gfx;

import java.util.HashMap;
import java.util.Map;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.FontDescription;
import net.minecraft.network.chat.Style;
import net.minecraft.resources.Identifier;

/** Builds text components in the client's own fonts (bundled Roboto). */
public final class Txt {
    private Txt() {}

    private static final Style REGULAR = Style.EMPTY.withFont(new FontDescription.Resource(Identifier.fromNamespaceAndPath("lumen", "regular")));
    private static final Style BOLD = Style.EMPTY.withFont(new FontDescription.Resource(Identifier.fromNamespaceAndPath("lumen", "semibold")));
    private static final Map<String, Component> CACHE_REGULAR = new HashMap<>();
    private static final Map<String, Component> CACHE_BOLD = new HashMap<>();

    public static Component of(String text, boolean bold) {
        Map<String, Component> cache = bold ? CACHE_BOLD : CACHE_REGULAR;
        Component c = cache.get(text);
        if (c == null) {
            if (cache.size() > 3000) cache.clear();
            c = Component.literal(text).withStyle(bold ? BOLD : REGULAR);
            cache.put(text, c);
        }
        return c;
    }
}
