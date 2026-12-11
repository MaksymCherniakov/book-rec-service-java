package com.example.bookrecservice.api.service;

import com.example.bookrecservice.PostgresDataJpaTest;
import com.example.bookrecservice.api.dto.BookSearchItemDto;
import com.example.bookrecservice.api.dto.ParameterError;
import com.example.bookrecservice.api.dto.SearchParams;
import com.example.bookrecservice.api.model.Author;
import com.example.bookrecservice.api.model.Book;
import com.example.bookrecservice.api.model.Publisher;
import com.example.bookrecservice.api.model.Rating;
import com.example.bookrecservice.api.model.Reader;
import com.example.bookrecservice.api.model.Tag;
import com.example.bookrecservice.api.model.UrlImages;
import com.example.bookrecservice.api.repository.BookSearchRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.jpa.test.autoconfigure.TestEntityManager;
import org.springframework.context.annotation.Import;
import org.springframework.data.domain.Page;

import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Runs the search on a small controlled set of readers. The tags of the readers do not exist in the dataset, so
 * the real data is never part of a result.
 */
@PostgresDataJpaTest
@Import({BookSearchService.class, BookSearchRepository.class})
class BookSearchServiceTest {

    private static final UrlImages IMAGES = new UrlImages("http://images.example.com/small.jpg",
            "http://images.example.com/medium.jpg", "http://images.example.com/large.jpg");

    @Autowired
    private BookSearchService bookSearchService;

    @Autowired
    private TestEntityManager entityManager;

    private final Tag cityTag  = new Tag("searchtestcity");
    private final Tag stateTag = new Tag("searchteststate");

    private final Author firstAuthor  = new Author("Search Test First Author");
    private final Author secondAuthor = new Author("Search Test Second Author");
    private final Publisher publisher = new Publisher("Search Test Publisher");

    // aged 30-35, has both tags
    private final Reader youngReader      = new Reader(9_000_001, 30, Set.of(cityTag, stateTag));
    private final Reader middleReader     = new Reader(9_000_002, 33, Set.of(cityTag, stateTag));
    // has only one of the two tags: must never be counted when both tags are asked
    private final Reader cityOnlyReader   = new Reader(9_000_003, 32, Set.of(cityTag));
    // has both tags, but is older than the age filter of the tests
    private final Reader oldReader        = new Reader(9_000_004, 50, Set.of(cityTag, stateTag));
    // has both tags, but the age is unknown
    private final Reader noAgeReader      = new Reader(9_000_005, null, Set.of(cityTag, stateTag));

    // two explicit ratings: 10 and 9
    private final Book twoRatingsBook = new Book("B000000001", "Search Test Book A", firstAuthor, publisher, 1999,
            IMAGES);
    // explicit ratings from the aged 30-35 readers: 8 and 8; the others add a 1, a 10
    private final Book groupBook      = new Book("B000000002", "Search Test Book B", firstAuthor, publisher, 2003,
            IMAGES);
    // one explicit rating (10) only
    private final Book singleRatingBook = new Book("B000000003", "Search Test Book C", secondAuthor, publisher, 2001,
            IMAGES);
    // a 6, a 0 (not counted), a 4
    private final Book implicitRatingBook = new Book("B000000004", "Search Test Book D", secondAuthor, publisher,
            null, IMAGES);

    private final Rating twoRatingsBookFromYoung  = new Rating(youngReader, twoRatingsBook, 10);
    private final Rating twoRatingsBookFromMiddle = new Rating(middleReader, twoRatingsBook, 9);
    private final Rating groupBookFromYoung       = new Rating(youngReader, groupBook, 8);
    private final Rating groupBookFromMiddle      = new Rating(middleReader, groupBook, 8);
    private final Rating groupBookFromCityOnly    = new Rating(cityOnlyReader, groupBook, 1);
    private final Rating groupBookFromNoAge       = new Rating(noAgeReader, groupBook, 10);
    private final Rating singleRatingBookFromYoung = new Rating(youngReader, singleRatingBook, 10);
    private final Rating implicitBookFromYoung    = new Rating(youngReader, implicitRatingBook, 6);
    private final Rating implicitBookFromMiddle   = new Rating(middleReader, implicitRatingBook, 0);
    private final Rating implicitBookFromOld      = new Rating(oldReader, implicitRatingBook, 4);

    private final BookSearchItemDto twoRatingsItem = new BookSearchItemDto(twoRatingsBook.getIsbn(),
            twoRatingsBook.getTitle(), firstAuthor.getName(), publisher.getName(), twoRatingsBook.getPublicationYear(),
            IMAGES.small(), IMAGES.medium(), IMAGES.large(), 9.5, 2L);
    private final BookSearchItemDto groupItemOfAgedReaders = new BookSearchItemDto(groupBook.getIsbn(),
            groupBook.getTitle(), firstAuthor.getName(), publisher.getName(), groupBook.getPublicationYear(),
            IMAGES.small(), IMAGES.medium(), IMAGES.large(), 8.0, 2L);
    // (8 + 8 + 10) / 3 = 8.666... rounded to 8.67
    private final BookSearchItemDto groupItemOfAllReaders = new BookSearchItemDto(groupBook.getIsbn(),
            groupBook.getTitle(), firstAuthor.getName(), publisher.getName(), groupBook.getPublicationYear(),
            IMAGES.small(), IMAGES.medium(), IMAGES.large(), 8.67, 3L);
    // the city-only reader gives one more explicit rating (a 1) when only the city tag is asked:
    // (8 + 8 + 1 + 10) / 4 = 6.75
    private final BookSearchItemDto groupItemOfCityReaders = new BookSearchItemDto(groupBook.getIsbn(),
            groupBook.getTitle(), firstAuthor.getName(), publisher.getName(), groupBook.getPublicationYear(),
            IMAGES.small(), IMAGES.medium(), IMAGES.large(), 6.75, 4L);
    // (6 + 4) / 2 = 5; the 0 is not counted
    private final BookSearchItemDto implicitRatingItem = new BookSearchItemDto(implicitRatingBook.getIsbn(),
            implicitRatingBook.getTitle(), secondAuthor.getName(), publisher.getName(), null,
            IMAGES.small(), IMAGES.medium(), IMAGES.large(), 5.0, 2L);

    private final SearchParams ageAndLocationParams = new SearchParams(30, 35, "SearchTestCity, SEARCHTESTSTATE",
            null, null, null, null, null, null);
    private final SearchParams locationParams       = new SearchParams(null, null, "searchtestcity,searchteststate",
            null, null, null, null, null, null);
    private final SearchParams cityParams           = new SearchParams(null, null, "searchtestcity", null, null,
            null, null, null, null);
    private final SearchParams unknownTagParams     = new SearchParams(null, null, "searchtestcity,nosuchtag", null,
            null, null, null, null, null);
    private final SearchParams authorParams         = new SearchParams(null, null, "searchtestcity",
            "SEARCH TEST SECOND AUTHOR", null, null, null, null, null);
    private final SearchParams minYearParams        = new SearchParams(null, null, "searchtestcity", null, 2000, null,
            null, null, null);
    private final SearchParams maxYearParams        = new SearchParams(null, null, "searchtestcity", null, null, 2000,
            null, null, null);
    private final SearchParams descendingTitleParams = new SearchParams(null, null, "searchtestcity", null, null, null,
            null, null, "title,desc");
    private final SearchParams ascendingRatingParams = new SearchParams(null, null, "searchtestcity", null, null,
            null, null, null, "averageRating,asc");
    private final SearchParams secondPageParams     = new SearchParams(null, null, "searchtestcity", null, null, null,
            1, 1, null);
    private final SearchParams pageAfterLastParams  = new SearchParams(null, null, "searchtestcity", null, null, null,
            5, 1, null);

    private final SearchParams ageOrderParams       = new SearchParams(35, 30, null, null, null, null, null, null,
            null);
    private final SearchParams negativeAgeParams    = new SearchParams(-1, null, null, null, null, null, null, null,
            null);
    private final SearchParams manyErrorsParams     = new SearchParams(200, 5, "austin,,texas", " ", 2010, 1990, -1,
            101, "price");

    @BeforeEach
    void saveReadersBooksAndRatings() {

        entityManager.persist(cityTag);
        entityManager.persist(stateTag);
        entityManager.persist(firstAuthor);
        entityManager.persist(secondAuthor);
        entityManager.persist(publisher);

        List<Reader> readers = List.of(youngReader, middleReader, cityOnlyReader, oldReader, noAgeReader);
        for (Reader reader : readers) {
            entityManager.persist(reader);
        }

        List<Book> books = List.of(twoRatingsBook, groupBook, singleRatingBook, implicitRatingBook);
        for (Book book : books) {
            entityManager.persist(book);
        }

        List<Rating> ratings = List.of(twoRatingsBookFromYoung, twoRatingsBookFromMiddle, groupBookFromYoung,
                groupBookFromMiddle, groupBookFromCityOnly, groupBookFromNoAge, singleRatingBookFromYoung,
                implicitBookFromYoung, implicitBookFromMiddle, implicitBookFromOld);
        for (Rating rating : ratings) {
            entityManager.persist(rating);
        }

        entityManager.flush();
        entityManager.clear();

    }

    @Test
    void search_shouldCountOnlyReadersWithAllTagsAndAge_whenAgeAndLocationAreGiven() {

        Page<BookSearchItemDto> result = bookSearchService.search(ageAndLocationParams);

        assertEquals(List.of(twoRatingsItem, groupItemOfAgedReaders), result.getContent());
        assertEquals(2, result.getTotalElements());

    }

    @Test
    void search_shouldIncludeReaderWithoutAgeAndSkipImplicitRatings_whenAgeIsNotGiven() {

        Page<BookSearchItemDto> result = bookSearchService.search(locationParams);

        assertEquals(List.of(twoRatingsItem, groupItemOfAllReaders, implicitRatingItem), result.getContent());
        assertEquals(3, result.getTotalElements());

    }

    @Test
    void search_shouldNotReturnBookWithSingleExplicitRating_whenRatingIsTen() {

        Page<BookSearchItemDto> result = bookSearchService.search(cityParams);

        assertTrue(result.getContent().stream().noneMatch(item -> item.isbn().equals(singleRatingBook.getIsbn())));

    }

    @Test
    void search_shouldCountReaderWithOneTag_whenOnlyThatTagIsAsked() {

        Page<BookSearchItemDto> result = bookSearchService.search(cityParams);

        assertTrue(result.getContent().contains(groupItemOfCityReaders));

    }

    @Test
    void search_shouldReturnEmptyPage_whenOneOfTagsDoesNotExist() {

        Page<BookSearchItemDto> result = bookSearchService.search(unknownTagParams);

        assertEquals(List.of(), result.getContent());
        assertEquals(0, result.getTotalElements());

    }

    @Test
    void search_shouldReturnOnlyBooksOfAuthor_whenAuthorIsGivenInOtherCase() {

        Page<BookSearchItemDto> result = bookSearchService.search(authorParams);

        assertEquals(List.of(implicitRatingItem), result.getContent());

    }

    @Test
    void search_shouldSkipBooksBeforeMinYearAndWithoutYear_whenMinYearIsGiven() {

        Page<BookSearchItemDto> result = bookSearchService.search(minYearParams);

        assertEquals(List.of(groupItemOfCityReaders), result.getContent());

    }

    @Test
    void search_shouldReturnBooksUpToMaxYear_whenMaxYearIsGiven() {

        Page<BookSearchItemDto> result = bookSearchService.search(maxYearParams);

        assertEquals(List.of(twoRatingsItem), result.getContent());

    }

    @Test
    void search_shouldSortByTitleDescending_whenSortIsGiven() {

        Page<BookSearchItemDto> result = bookSearchService.search(descendingTitleParams);

        List<String> titles = result.getContent().stream().map(BookSearchItemDto::title).toList();

        assertEquals(List.of(implicitRatingBook.getTitle(), groupBook.getTitle(), twoRatingsBook.getTitle()), titles);

    }

    @Test
    void search_shouldPutBestBookLast_whenSortedByAverageRatingAscending() {

        Page<BookSearchItemDto> result = bookSearchService.search(ascendingRatingParams);

        List<String> isbns = result.getContent().stream().map(BookSearchItemDto::isbn).toList();

        assertEquals(List.of(implicitRatingBook.getIsbn(), groupBook.getIsbn(), twoRatingsBook.getIsbn()), isbns);

    }

    @Test
    void search_shouldReturnSecondBookWithTotal_whenSecondPageOfSizeOneIsAsked() {

        Page<BookSearchItemDto> result = bookSearchService.search(secondPageParams);

        assertEquals(List.of(groupItemOfCityReaders), result.getContent());
        assertEquals(3, result.getTotalElements());
        assertEquals(3, result.getTotalPages());

    }

    @Test
    void search_shouldReturnEmptyPageWithTotal_whenPageIsAfterTheLast() {

        Page<BookSearchItemDto> result = bookSearchService.search(pageAfterLastParams);

        assertEquals(List.of(), result.getContent());
        assertEquals(3, result.getTotalElements());

    }

    @Test
    void search_shouldThrowInvalidRequest_whenMinAgeIsGreaterThanMaxAge() {

        InvalidRequestException exception = assertThrows(InvalidRequestException.class,
                () -> bookSearchService.search(ageOrderParams));

        assertEquals(List.of(new ParameterError("minAge", "must be less than or equal to maxAge")),
                exception.getErrors());

    }

    @Test
    void search_shouldThrowInvalidRequest_whenAgeIsNegative() {

        InvalidRequestException exception = assertThrows(InvalidRequestException.class,
                () -> bookSearchService.search(negativeAgeParams));

        assertEquals(List.of(new ParameterError("minAge", "must be between 5 and 100")), exception.getErrors());

    }

    @Test
    void search_shouldReportEveryInvalidParameter_whenManyParametersAreInvalid() {

        InvalidRequestException exception = assertThrows(InvalidRequestException.class,
                () -> bookSearchService.search(manyErrorsParams));

        List<String> parameters = exception.getErrors().stream().map(ParameterError::parameter).toList();

        assertEquals(List.of("minAge", "minYear", "author", "location", "page", "size", "sort"), parameters);

    }

}
