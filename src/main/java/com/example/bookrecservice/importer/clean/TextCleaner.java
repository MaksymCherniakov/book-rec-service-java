package com.example.bookrecservice.importer.clean;

import org.springframework.web.util.HtmlUtils;

import java.util.regex.Pattern;

public final class TextCleaner {

    private static final Pattern SEVERAL_SPACES = Pattern.compile(" {2,}");

    private TextCleaner() {
    }

    public static String clean(String value) {

        // htmlUnescape decodes the text once: "&amp;lt;" becomes "&lt;", not "<"
        String text = HtmlUtils.htmlUnescape(value)
                .replace('\u00A0', ' ')
                .replace('\r', ' ')
                .replace('\n', ' ');

        return SEVERAL_SPACES.matcher(text.strip()).replaceAll(" ");

    }

}
