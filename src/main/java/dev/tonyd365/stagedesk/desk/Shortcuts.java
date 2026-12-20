package dev.tonyd365.stagedesk.desk;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * Eos computer-keyboard shortcuts (Eos manual "Windows and macOS Keyboard Shortcuts", p.383-389) for the desk keys. A combination is
 * written {@code [CONTROL+][ALT+][SHIFT+]NAME}, the NAME the key's own (a letter, a digit, F1, ENTER, BACKSPACE, ";" ...), so the
 * web mirror (from the page's key code) and the game (from the GLFW key) build the same text. The function keys and the
 * Control and Alt combinations always work; the plain letters (Eos "hotkeys") only while they are switched on with F8, because
 * otherwise they are the words being typed on the command line.
 */
public final class Shortcuts {

    private Shortcuts() {
    }

    /** Combination to the desk key's name. */
    public static final Map<String, String> KEYS = new LinkedHashMap<>();
    /** Combinations that are plain keys (no Control or Alt): hotkeys. */
    private static final java.util.Set<String> PLAIN = new java.util.HashSet<>();

    private static void k(String combo, String key) {
        KEYS.put(combo, key);
    }

    static {
        // function keys
        k("F1", "LIVE");
        k("F2", "BLIND");
        k("F3", "FLEXI");
        k("F4", "FORMAT");
        k("F5", "EXPAND");
        k("F6", "STAGE");
        k("F7", "MLCTRL");
        k("F9", "DISPLAYS");
        // the same on the Control digit row (macOS)
        k("CONTROL+1", "LIVE");
        k("CONTROL+2", "BLIND");
        k("CONTROL+3", "FLEXI");
        k("CONTROL+4", "FORMAT");
        k("CONTROL+5", "EXPAND");
        k("CONTROL+7", "MLCTRL");
        k("CONTROL+9", "DISPLAYS");
        // Control
        k("CONTROL+D", "DATA");
        k("CONTROL+Q", "QUERY");
        k("CONTROL+G", "GOTOCUE");
        k("CONTROL+R", "RECONLY");
        k("CONTROL+L", "SELLAST");
        k("CONTROL+A", "SELACT");
        k("CONTROL+M", "SELMAN");
        k("CONTROL+W", "ASSERT");
        k("CONTROL+X", "UNDO");
        k("CONTROL+ENTER", "SELECT");
        k("CONTROL+COMMA", "LAST");
        k("CONTROL+PERIOD", "NEXT");
        k("CONTROL+H", "HOME");
        k("CONTROL+6", "SCROLLLOCK");
        // Alt
        k("ALT+A", "PATCH");
        k("ALT+B", "BP");
        k("ALT+C", "CP");
        k("ALT+F", "FP");
        k("ALT+I", "IP");
        k("ALT+P", "PRESET");
        k("ALT+E", "EFFECT");
        k("ALT+L", "LEARN");
        k("ALT+K", "PARK");
        k("ALT+SLASH", "HELP");
        k("ALT+1", "SK1");
        k("ALT+2", "SK2");
        k("ALT+3", "SK3");
        k("ALT+4", "SK4");
        k("ALT+5", "SK5");
        k("ALT+6", "SK6");
        k("ALT+7", "MORESK");
        // Shift
        k("SHIFT+BACKSPACE", "CLR");
        // keys by themselves
        k("ENTER", "ENTER");
        k("ESCAPE", "ESC");
        k("BACKSPACE", "CLR");
        k("DELETE", "DEL");
        k("TAB", "TAB");
        k("PAGEUP", "LAST");
        k("PAGEDOWN", "NEXT");
        k("HOME", "HOME");
        k("UP", "UP");
        k("LEFT", "PGLEFT");
        k("RIGHT", "PGRIGHT");
        k("DOWN", "PGDOWN");
        // hotkeys: letters and signs
        String[] hot = {"A", "AT", "B", "BLOCK", "C", "COPY", "D", "DELAY", "E", "RECALL", "F", "FULL", "G", "GROUP", "H", "REMDIM", "I", "TIME",
            "J", "TRACE", "K", "MARK", "L", "LABEL", "M", "MACRO", "N", "SNEAK", "O", "OUT", "P", "PART", "Q", "CUE", "R", "REC", "S", "SUB",
            "T", "THRU", "U", "UPDATE", "W", "FAN", "X", "QONLY", "Y", "ABOUT", "Z", "SHIFT", "SEMICOLON", "PATCH", "QUOTE", "FILTER",
            "BACKSLASH", "HILITE", "EQUALS", "PLUS", "MINUS", "MINUS", "SLASH", "SLASH", "ASTERISK", "AT"};
        for (int i = 0; i < hot.length; i += 2) {
            k(hot[i], hot[i + 1]);
            PLAIN.add(hot[i]);
        }
        k("SHIFT+EQUALS", "PLUSP");
        k("SHIFT+MINUS", "MINUSP");
    }

    /** F8: switches the plain-letter hotkeys on and off (Eos "Toggle Hotkeys"). */
    public static final String TOGGLE = "F8";

    /** Keys that need no hotkeys switch: arrows, Enter, Backspace and the like that the command line editing also uses. */
    private static boolean editing(String combo) {
        return switch (combo) {
            case "ENTER", "ESCAPE", "BACKSPACE", "DELETE", "TAB", "UP", "LEFT", "RIGHT", "DOWN", "HOME", "PAGEUP", "PAGEDOWN" -> true;
            default -> false;
        };
    }

    /** The desk key for a combination, or null: plain letters, digits and signs only with {@code hotkeys}; the arrows, Enter,
     * Backspace and Delete are left to the command line typing (they are edit keys there). */
    public static String lookup(String combo, boolean hotkeys) {
        String key = KEYS.get(combo);
        if (key == null || editing(combo)) {
            return null;
        }
        if (PLAIN.contains(combo) && !hotkeys) {
            return null;
        }
        return key;
    }

    /** The combination text from the modifier state and a key name. */
    public static String combo(boolean ctrl, boolean alt, boolean shift, String name) {
        return (ctrl ? "CONTROL+" : "") + (alt ? "ALT+" : "") + (shift ? "SHIFT+" : "") + name;
    }

    /** The word that presses a desk key through the typed-word path ("Go To Cue"). */
    public static String word(String key) {
        return DeskLayout.keyLabel(key).replace('\n', ' ');
    }

    /** The table for the web page: combination to the word to type, as a JSON object (plain keys marked with a leading "!"). */
    public static String json() {
        return KEYS.entrySet().stream().filter(en -> !editing(en.getKey()))
                .map(en -> "\"" + en.getKey() + "\":\"" + (PLAIN.contains(en.getKey()) ? "!" : "") + word(en.getValue()).replace("\"", "") + "\"")
                .collect(Collectors.joining(",", "{", "}"));
    }

    /** The GLFW key name used in combinations, null for keys that have none. */
    public static String glfwName(int key) {
        if (key >= 65 && key <= 90) {
            return String.valueOf((char) key);
        }
        if (key >= 48 && key <= 57) {
            return String.valueOf((char) key);
        }
        if (key >= 290 && key <= 301) {
            return "F" + (key - 289);
        }
        return switch (key) {
            case 257, 335 -> "ENTER";
            case 256 -> "ESCAPE";
            case 259 -> "BACKSPACE";
            case 261 -> "DELETE";
            case 258 -> "TAB";
            case 266 -> "PAGEUP";
            case 267 -> "PAGEDOWN";
            case 268 -> "HOME";
            case 265 -> "UP";
            case 263 -> "LEFT";
            case 262 -> "RIGHT";
            case 264 -> "DOWN";
            case 59 -> "SEMICOLON";
            case 39 -> "QUOTE";
            case 92 -> "BACKSLASH";
            case 61 -> "EQUALS";
            case 45 -> "MINUS";
            case 47 -> "SLASH";
            case 44 -> "COMMA";
            case 46 -> "PERIOD";
            case 332 -> "ASTERISK";
            default -> null;
        };
    }
}
