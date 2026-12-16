package com.sample;

import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Locale;
import java.util.PropertyResourceBundle;
import java.util.ResourceBundle;

/** Texts from i18n/messages_<lang>.properties; a missing key shows the ID. */
public final class Messages {

    public static final Locale POLISH = new Locale("pl");
    public static final Locale ENGLISH = Locale.ENGLISH;

    private static final String BUNDLE = "i18n.messages";

    private final ResourceBundle bundle;

    private Messages(ResourceBundle bundle) {
        this.bundle = bundle;
    }

    public static Messages load(Locale locale) {
        return new Messages(ResourceBundle.getBundle(BUNDLE, locale, new Utf8NoFallbackControl()));
    }

    public String question(String questionId) {
        return text(questionKey(questionId), questionId);
    }

    public String option(String questionId, String optionId) {
        return text(optionKey(questionId, optionId), optionId);
    }

    public String system(String systemId) {
        return text(systemKey(systemId), systemId);
    }

    public String systemDescription(String systemId) {
        return text(systemDescriptionKey(systemId), systemId);
    }

    public String ui(String key) {
        return text(uiKey(key), key);
    }

    static String questionKey(String questionId) {
        return "pytanie." + questionId;
    }

    static String optionKey(String questionId, String optionId) {
        return "opcja." + questionId + "." + optionId;
    }

    static String systemKey(String systemId) {
        return "system." + systemId;
    }

    static String systemDescriptionKey(String systemId) {
        return "system." + systemId + ".opis";
    }

    static String uiKey(String key) {
        return "ui." + key;
    }

    private String text(String key, String fallback) {
        return bundle.containsKey(key) ? bundle.getString(key) : fallback;
    }

    /** UTF-8, no fallback to another language. */
    private static final class Utf8NoFallbackControl extends ResourceBundle.Control {

        @Override
        public List<String> getFormats(String baseName) {
            return FORMAT_PROPERTIES;
        }

        @Override
        public Locale getFallbackLocale(String baseName, Locale locale) {
            return null;
        }

        @Override
        public ResourceBundle newBundle(String baseName, Locale locale, String format, ClassLoader loader,
                boolean reload) throws IOException {
            String resource = toResourceName(toBundleName(baseName, locale), "properties");
            InputStream in = loader.getResourceAsStream(resource);
            if (in == null) {
                return null;
            }
            try (Reader reader = new InputStreamReader(in, StandardCharsets.UTF_8)) {
                return new PropertyResourceBundle(reader);
            }
        }
    }
}
