package ru.lqdfire.ecanimations.util;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.minimessage.MiniMessage;
import net.kyori.adventure.text.serializer.legacy.LegacyComponentSerializer;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Central placeholder + color parser used by menus, holograms and messages. */
public final class TextUtil {

    private static final MiniMessage MINI = MiniMessage.miniMessage();
    private static final LegacyComponentSerializer LEGACY = LegacyComponentSerializer.legacyAmpersand();
    private static final Pattern HEX = Pattern.compile("&#([0-9A-Fa-f]{6})");
    private static final Pattern LEGACY_HEX = Pattern.compile("(?i)&x((?:&[0-9a-f]){6})");
    private static final Pattern LEGACY_CODE = Pattern.compile("(?i)&(?:#[0-9a-f]{6}|x(?:&[0-9a-f]){6}|[0-9a-fk-or])");
    private static final Pattern LANG_TAG = Pattern.compile("<(?:lang|translatable):([^>]*)>");
    private static final Pattern MINI_HEX = Pattern.compile("(?i)<(?:color:#|#)([0-9a-f]{6})>");
    private static final Map<Character, String> LEGACY_TAGS = Map.ofEntries(
        Map.entry('0', "black"), Map.entry('1', "dark_blue"), Map.entry('2', "dark_green"),
        Map.entry('3', "dark_aqua"), Map.entry('4', "dark_red"), Map.entry('5', "dark_purple"),
        Map.entry('6', "gold"), Map.entry('7', "gray"), Map.entry('8', "dark_gray"),
        Map.entry('9', "blue"), Map.entry('a', "green"), Map.entry('b', "aqua"),
        Map.entry('c', "red"), Map.entry('d', "light_purple"), Map.entry('e', "yellow"),
        Map.entry('f', "white"), Map.entry('k', "obfuscated"), Map.entry('l', "bold"),
        Map.entry('m', "strikethrough"), Map.entry('n', "underlined"), Map.entry('o', "italic"),
        Map.entry('r', "reset")
    );

    private TextUtil() {}

    @NotNull
    public static Component component(@Nullable String text) {
        return component(text, "AUTO");
    }

    /** Parses text using the configured color mode: AUTO, LEGACY, MINIMESSAGE or PLAIN. */
    @NotNull
    public static Component component(@Nullable String text, @Nullable String colorMode) {
        if (text == null || text.isEmpty()) return Component.empty();
        String mode = colorMode == null ? "AUTO" : colorMode.trim().toUpperCase(Locale.ROOT);
        String value = text;

        if (mode.equals("PLAIN")) {
            value = HEX.matcher(value).replaceAll("");
            value = value.replaceAll("(?i)&[0-9a-fk-or]", "");
            value = value.replaceAll("<[^>]*>", "");
            return Component.text(value);
        }

        if (mode.equals("MINIMESSAGE")) {
            try {
                return MINI.deserialize(legacyToMini(normalizeMiniHex(value)));
            } catch (Throwable ignored) {
                return LEGACY.deserialize(hexToLegacy(value));
            }
        }

        if (mode.equals("LEGACY")) {
            return LEGACY.deserialize(hexToLegacy(miniHexToLegacy(sanitizeTags(value))));
        }

        // AUTO: pure legacy text uses the legacy parser; mixed text is converted to MiniMessage
        // so "&e" never becomes literal while <...> tags still work.
        value = normalizeMiniHex(value);
        boolean hasLegacy = LEGACY_CODE.matcher(value).find();
        boolean hasMini = value.indexOf('<') >= 0 && value.indexOf('>') > value.indexOf('<');
        if (hasLegacy && hasMini) {
            try {
                return MINI.deserialize(legacyToMini(value));
            } catch (Throwable ignored) {
                return LEGACY.deserialize(hexToLegacy(value));
            }
        }
        if (hasLegacy) return LEGACY.deserialize(hexToLegacy(value));
        if (hasMini) {
            try {
                return MINI.deserialize(value);
            } catch (Throwable ignored) {
                return LEGACY.deserialize(value);
            }
        }
        return LEGACY.deserialize(value);
    }

    @NotNull
    private static String hexToMini(@NotNull String value) {
        Matcher matcher = HEX.matcher(value);
        StringBuffer result = new StringBuffer();
        while (matcher.find()) {
            matcher.appendReplacement(result, "<color:#" + matcher.group(1) + ">");
        }
        matcher.appendTail(result);
        return result.toString();
    }

    @NotNull
    private static String hexToLegacy(@NotNull String value) {
        Matcher matcher = HEX.matcher(value);
        StringBuffer result = new StringBuffer();
        while (matcher.find()) {
            StringBuilder replacement = new StringBuilder("&x");
            for (char c : matcher.group(1).toCharArray()) replacement.append('&').append(c);
            matcher.appendReplacement(result, Matcher.quoteReplacement(replacement.toString()));
        }
        matcher.appendTail(result);
        return result.toString();
    }

    /** Drops ExcellentCrates <lang:...> tags so translation keys are never shown as text. */
    @NotNull
    private static String sanitizeTags(@NotNull String value) {
        Matcher matcher = LANG_TAG.matcher(value);
        StringBuffer result = new StringBuffer();
        while (matcher.find()) {
            String inner = matcher.group(1).trim();
            if (inner.length() >= 2 && inner.charAt(0) == '"' && inner.charAt(inner.length() - 1) == '"') {
                inner = inner.substring(1, inner.length() - 1);
            }
            int colon = inner.lastIndexOf(':');
            String fallback = colon >= 0 && colon < inner.length() - 1 ? inner.substring(colon + 1) : "";
            matcher.appendReplacement(result, Matcher.quoteReplacement(fallback));
        }
        matcher.appendTail(result);
        return result.toString();
    }

    /** Normalises <#RRGGBB> to <color:#RRGGBB> for MiniMessage. */
    @NotNull
    private static String normalizeMiniHex(@NotNull String value) {
        return MINI_HEX.matcher(value).replaceAll(match -> "<color:#" + match.group(1) + ">");
    }

    /** Converts MiniMessage colour tags into legacy &x hex for the LEGACY parser. */
    @NotNull
    private static String miniHexToLegacy(@NotNull String value) {
        String result = MINI_HEX.matcher(value).replaceAll(match -> legacyHex(match.group(1)));
        result = result.replaceAll("</?color>", "");
        result = result.replaceAll("<[^>]*>", "");
        return result;
    }

    @NotNull
    private static String legacyHex(@NotNull String hex) {
        StringBuilder out = new StringBuilder("&x");
        for (char c : hex.toCharArray()) out.append('&').append(Character.toLowerCase(c));
        return out.toString();
    }

    /** Converts & codes AND existing <...> tags into one MiniMessage string. */
    @NotNull
    private static String legacyToMini(@NotNull String value) {
        String result = HEX.matcher(value).replaceAll(match -> "<color:#" + match.group(1) + ">");
        result = LEGACY_HEX.matcher(result).replaceAll(
            match -> "<color:#" + match.group(1).replace("&", "") + ">");

        StringBuilder out = new StringBuilder();
        for (int i = 0; i < result.length(); i++) {
            char c = result.charAt(i);
            if (c == '&' && i + 1 < result.length()) {
                String tag = LEGACY_TAGS.get(Character.toLowerCase(result.charAt(i + 1)));
                if (tag != null) {
                    out.append('<').append(tag).append('>');
                    i++;
                    continue;
                }
            }
            out.append(c);
        }
        return out.toString();
    }

    /** Converts a component back into legacy ampersand text for generated YAML files. */
    @NotNull
    public static String serialize(@Nullable Component component) {
        return component == null ? "" : LEGACY.serialize(component);
    }

    @NotNull
    public static String plain(@Nullable String text) {
        if (text == null) return "";
        return net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer.plainText()
            .serialize(component(text, "PLAIN"));
    }

    @NotNull
    public static String replace(@Nullable String text, @NotNull Map<String, Object> values) {
        if (text == null) return "";
        String result = text;
        for (Map.Entry<String, Object> entry : values.entrySet()) {
            result = result.replace("%" + entry.getKey() + "%", String.valueOf(entry.getValue()));
        }
        return result;
    }

    @NotNull
    public static List<String> replace(@Nullable List<String> lines, @NotNull Map<String, Object> values) {
        List<String> result = new ArrayList<>();
        if (lines == null) return result;
        for (String line : lines) result.add(replace(line, values));
        return result;
    }
}
