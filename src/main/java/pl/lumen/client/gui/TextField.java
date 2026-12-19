package pl.lumen.client.gui;

import java.util.function.IntPredicate;
import net.minecraft.client.Minecraft;
import org.lwjgl.glfw.GLFW;

/** State of one single-line text input. */
public final class TextField {
    public String text;
    public final int maxLength;
    public Runnable onChange = () -> {};
    public Runnable onSubmit = () -> {};
    public IntPredicate allowed = cp -> cp >= 32 && cp != 127;

    public TextField(String initial, int maxLength) {
        this.text = initial;
        this.maxLength = maxLength;
    }

    public void type(int codepoint) {
        if (!allowed.test(codepoint) || text.length() >= maxLength) return;
        text += new String(Character.toChars(codepoint));
        onChange.run();
    }

    /** @return true if the key was used */
    public boolean key(int key, int modifiers) {
        if (key == GLFW.GLFW_KEY_BACKSPACE) {
            if (!text.isEmpty()) {
                text = (modifiers & GLFW.GLFW_MOD_CONTROL) != 0 ? "" : text.substring(0, text.length() - 1);
                onChange.run();
            }
            return true;
        }
        if (key == GLFW.GLFW_KEY_ENTER || key == GLFW.GLFW_KEY_KP_ENTER) {
            onSubmit.run();
            return true;
        }
        if (key == GLFW.GLFW_KEY_V && (modifiers & GLFW.GLFW_MOD_CONTROL) != 0) {
            String clip = GLFW.glfwGetClipboardString(Minecraft.getInstance().getWindow().handle());
            if (clip != null) clip.codePoints().forEach(this::type);
            return true;
        }
        return false;
    }

    public void set(String value) {
        text = value.length() > maxLength ? value.substring(0, maxLength) : value;
    }
}
