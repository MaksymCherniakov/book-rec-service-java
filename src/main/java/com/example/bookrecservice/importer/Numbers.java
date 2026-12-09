package com.example.bookrecservice.importer;

final class Numbers {

    private Numbers() {
    }

    /**
     * @return the integer from the value, or {@code null} if the value is not an integer from {@code min} to
     * {@code max}
     */
    static Integer parseInRange(String value, int min, int max) {

        int number;

        try {
            number = Integer.parseInt(value.strip());
        } catch (NumberFormatException _) {
            return null;
        }

        if (number < min || number > max) {
            return null;
        }

        return number;

    }

}
