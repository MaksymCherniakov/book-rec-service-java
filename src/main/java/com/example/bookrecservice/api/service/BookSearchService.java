package com.example.bookrecservice.api.service;

import com.example.bookrecservice.api.dto.BookSearchItemDto;
import com.example.bookrecservice.api.dto.ParameterError;
import com.example.bookrecservice.api.dto.SearchParams;
import com.example.bookrecservice.model.DataConstraints;
import com.example.bookrecservice.api.repository.BookSearchFilter;
import com.example.bookrecservice.api.repository.BookSearchRepository;
import com.example.bookrecservice.api.repository.BookSearchRow;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

@Service
@Transactional(readOnly = true)
public class BookSearchService {


    private static final Set<String>  SORT_PROPERTIES = Set.of("averageRating", "ratingsCount", "title", "publicationYear", "isbn");
    private static final Sort.Order   DEFAULT_ORDER   = Sort.Order.desc("averageRating");

    private final BookSearchRepository bookSearchRepository;

    public BookSearchService(BookSearchRepository bookSearchRepository) {
        this.bookSearchRepository = bookSearchRepository;
    }

    public Page<BookSearchItemDto> search(SearchParams params) {

        List<ParameterError> errors = new ArrayList<>();

        boolean minAgeValid = checkRange("minAge", params.minAge(), DataConstraints.READER_AGE_MIN, DataConstraints.READER_AGE_MAX, errors);
        boolean maxAgeValid = checkRange("maxAge", params.maxAge(), DataConstraints.READER_AGE_MIN, DataConstraints.READER_AGE_MAX, errors);

        boolean minYearValid = checkRange("minYear", params.minYear(), DataConstraints.BOOK_PUBLICATION_YEAR_MIN, DataConstraints.BOOK_PUBLICATION_YEAR_MAX, errors);
        boolean maxYearValid = checkRange("maxYear", params.maxYear(), DataConstraints.BOOK_PUBLICATION_YEAR_MIN, DataConstraints.BOOK_PUBLICATION_YEAR_MAX, errors);

        if (minAgeValid && maxAgeValid && params.minAge() != null && params.maxAge() != null && params.minAge() > params.maxAge()) {
            errors.add(new ParameterError("minAge", "must be less than or equal to maxAge"));
        }

        if (minYearValid && maxYearValid && params.minYear() != null && params.maxYear() != null && params.minYear() > params.maxYear()) {
            errors.add(new ParameterError("minYear", "must be less than or equal to maxYear"));
        }

        if (params.author() != null && params.author().isBlank()) {
            errors.add(new ParameterError("author", "must not be blank"));
        }

        List<String> tags = List.of();
        if (params.location() != null) {
            tags = SearchLocationParser.parse(params.location(), errors);
        }

        int page    = PagingParameters.page(params.page(), errors);
        int size    = PagingParameters.size(params.size(), errors);

        Sort.Order sortOrder = PagingParameters.sort(params.sort(), SORT_PROPERTIES, DEFAULT_ORDER, errors);

        if (!errors.isEmpty()) {
            throw new InvalidRequestException(errors);
        }

        String author = params.author() == null ? null : params.author().strip();

        BookSearchFilter filter = new BookSearchFilter(params.minAge(), params.maxAge(), tags, author,
                params.minYear(), params.maxYear());

        return bookSearchRepository
                .search(filter, sortOrder.getProperty(), sortOrder.isAscending(), PageRequest.of(page, size))
                .map(BookSearchService::toDto);

    }

    /**
     * @return {@code true} when the value is not set or is inside the range
     */
    private static boolean checkRange(String parameter, Integer value, int min, int max,
                                      List<ParameterError> errors) {

        if (value != null && (value < min || value > max)) {
            errors.add(new ParameterError(parameter, "must be between %d and %d".formatted(min, max)));
            return false;
        }

        return true;

    }

    private static BookSearchItemDto toDto(BookSearchRow row) {
        return new BookSearchItemDto(row.isbn(), row.title(), row.author(), row.publisher(), row.publicationYear(),
                row.imageUrlSmall(), row.imageUrlMedium(), row.imageUrlLarge(), row.averageRating().doubleValue(),
                row.ratingsCount());
    }

}
