package com.example.bookrecservice.model;

/**
 * Rules for the values of the dataset and the API in one place: limits of numbers, formats of text, sizes of a page.
 * The age, the year and the ISBN are also in the CHECK constraints of the Flyway migration V1, so change them in both
 * places.
 */
public final class DataConstraints {

    // Reader age. Used by: the import of readers (ReaderValues) and the minAge / maxAge parameters of the search
    // (BookSearchService).
    public static final int READER_AGE_MIN = 5;
    public static final int READER_AGE_MAX = 100;

    // Year of publication of a book. Used by: the import of books (BookValues), the year of a book in the requests
    // (BookRequest, BookCreateRequest) and the minYear / maxYear parameters of the search (BookSearchService).
    public static final int BOOK_PUBLICATION_YEAR_MIN = 1450;
    public static final int BOOK_PUBLICATION_YEAR_MAX = 2005;

    // Format of the ISBN of a book: ISBN-10 (nine digits and a digit or X) or ASIN (B and nine digits or upper case
    // letters). Used by: the ISBN in the request to create a book (BookCreateRequest) and the {isbn} in the paths of
    // BookController.
    public static final String BOOK_ISBN_FORMAT = "[0-9]{9}[0-9X]|B[0-9A-Z]{9}";

    // Size of a page of every list in the API. Used by: PagingParameters (the size parameter).
    public static final int PAGE_SIZE_MIN = 1;
    public static final int PAGE_SIZE_MAX = 100;

    private DataConstraints() {
    }

}
