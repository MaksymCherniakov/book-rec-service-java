package com.example.bookrecservice.importer;

import org.springframework.web.util.HtmlUtils;

import java.util.regex.Pattern;

final class TextCleaner {

    private static final Pattern SEVERAL_SPACES = Pattern.compile(" {2,}");

    private TextCleaner() {
    }

    static String clean(String value) {

        // htmlUnescape decodes the text once: "&amp;lt;" becomes "&lt;", not "<"
        String text = HtmlUtils.htmlUnescape(value)
                .replace('\u00A0', ' ')
                .replace('\r', ' ')
                .replace('\n', ' ');

        return SEVERAL_SPACES.matcher(text.strip()).replaceAll(" ");

    }

}
