/*
 * LibreClinica is distributed under the
 * GNU Lesser General Public License (GNU LGPL).

 * For details see: https://libreclinica.org/license
 * copyright (C) 2003 - 2011 Akaza Research
 * copyright (C) 2003 - 2019 OpenClinica
 * copyright (C) 2020 - 2024 LibreClinica
 */
package org.akaza.openclinica.i18n.core;

import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import java.util.Properties;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Reads the exact files once. ResourceBundle inheritance would conceal absent translations. */
public final class InterfaceLanguages {
    public interface Bundles {
        InputStream open(String filename) throws IOException;
    }

    private static final String[] REQUIRED = {
        "admin", "audit_events", "exceptions", "format", "notes", "page_messages", "terms", "words", "workflow"
    };
    private static final Pattern ARGUMENT = Pattern.compile("\\$\\{[A-Za-z0-9_.-]+\\}|\\{\\d+(?:,[^{}]*)?\\}|%\\d*\\$?[sd]");
    private static final String DIRECTORY = "/org/akaza/openclinica/i18n/";
    public static final InterfaceLanguages INSTALLED =
            new InterfaceLanguages(file -> InterfaceLanguages.class.getResourceAsStream(DIRECTORY + file));

    private final List<String> incomplete;

    public InterfaceLanguages(Bundles bundles) {
        List<String> missing = new ArrayList<>();
        for (String family : REQUIRED) {
            try {
                Properties base = read(bundles, family + ".properties", false);
                Properties ja = read(bundles, family + "_ja.properties", true);
                if (!matches(base, ja)) missing.add(family);
            } catch (IOException | IllegalArgumentException e) {
                // A missing, malformed or unreadable family makes Japanese unavailable.
                missing.add(family);
            }
        }
        incomplete = Collections.unmodifiableList(missing);
    }

    public List<String> incompleteFamilies() {
        return incomplete;
    }

    public boolean offersJapanese() {
        return incomplete.isEmpty();
    }

    public Locale resolve(Object selection) {
        return offersJapanese() && "ja".equals(selection) ? Locale.JAPANESE : Locale.ENGLISH;
    }

    private static Properties read(Bundles bundles, String file, boolean rejectDuplicates) throws IOException {
        try (InputStream stream = bundles.open(file)) {
            if (stream == null) throw new IOException(file);
            // Base files have historic overrides. Match Java's effective value,
            // while refusing ambiguous translations in a new edition.
            Properties values = new Properties() {
                @Override public synchronized Object put(Object key, Object value) {
                    if (rejectDuplicates && containsKey(key)) throw new IllegalArgumentException(file);
                    return super.put(key, value);
                }
            };
            values.load(new InputStreamReader(stream, StandardCharsets.UTF_8.newDecoder()));
            return values;
        }
    }

    private static boolean matches(Properties base, Properties ja) {
        if (base.isEmpty() || !base.keySet().equals(ja.keySet())) return false;
        for (String key : base.stringPropertyNames()) {
            String source = base.getProperty(key);
            String translated = ja.getProperty(key);
            if (!blank(source) && blank(translated)) return false;
            if (!arguments(source).equals(arguments(translated))) return false;
        }
        return true;
    }

    private static boolean blank(String text) {
        return text.codePoints().allMatch(c -> Character.isWhitespace(c) || Character.isSpaceChar(c));
    }

    private static List<String> arguments(String text) {
        List<String> found = new ArrayList<>();
        Matcher matcher = ARGUMENT.matcher(text);
        while (matcher.find()) found.add(matcher.group());
        Collections.sort(found);
        return found;
    }
}
