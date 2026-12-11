package com.example.bookrecservice.api.service;

import com.example.bookrecservice.api.dto.ListParams;
import com.example.bookrecservice.api.dto.ParameterError;
import com.example.bookrecservice.model.DataConstraints;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Checks {@code page}, {@code size} and {@code sort} of a list request. Every problem is added to the list of
 * errors, so the client sees all of them in one response.
 */
public final class PagingParameters {

    public static final int DEFAULT_PAGE = 0;
    public static final int DEFAULT_SIZE = 20;

    private PagingParameters() {
    }

    /**
     * @param sortProperties API name of a sort property -> entity property
     * @param tieBreaker     entity property that makes the order stable
     */
    public static Pageable pageable(ListParams params, Map<String, String> sortProperties,
                                    Sort.Order defaultOrder, String tieBreaker) {

        List<ParameterError> errors = new ArrayList<>();

        int page = page(params.page(), errors);
        int size = size(params.size(), errors);

        Sort.Order apiOrder = sort(params.sort(), sortProperties.keySet(), defaultOrder, errors);

        if (!errors.isEmpty()) {
            throw new InvalidRequestException(errors);
        }

        Sort.Order order = new Sort.Order(apiOrder.getDirection(), sortProperties.get(apiOrder.getProperty()));

        Sort sort = Sort.by(order);
        if (!order.getProperty().equals(tieBreaker)) {
            sort = sort.and(Sort.by(Sort.Direction.ASC, tieBreaker));
        }

        return PageRequest.of(page, size, sort);

    }

    public static int page(Integer page, List<ParameterError> errors) {

        if (page == null) {
            return DEFAULT_PAGE;
        }

        if (page < 0) {
            errors.add(new ParameterError("page", "must be greater than or equal to 0"));
            return DEFAULT_PAGE;
        }

        return page;

    }

    public static int size(Integer size, List<ParameterError> errors) {

        if (size == null) {
            return DEFAULT_SIZE;
        }

        if (size < DataConstraints.PAGE_SIZE_MIN || size > DataConstraints.PAGE_SIZE_MAX) {
            errors.add(new ParameterError("size",
                    "must be between %d and %d".formatted(DataConstraints.PAGE_SIZE_MIN, DataConstraints.PAGE_SIZE_MAX)));
            return DEFAULT_SIZE;
        }

        return size;

    }

    /**
     * Parses {@code property,direction}. A missing direction is {@code asc}. On an error the default order is
     * returned, so the caller can go on and collect the other errors.
     */
    public static Sort.Order sort(String sort, Collection<String> allowedProperties, Sort.Order defaultOrder,
                                  List<ParameterError> errors) {

        if (sort == null) {
            return defaultOrder;
        }

        String[] parts = sort.split(",", -1);

        if (parts.length > 2) {
            errors.add(new ParameterError("sort", "must be property,direction"));
            return defaultOrder;
        }

        String property = parts[0].strip();

        if (!allowedProperties.contains(property)) {
            errors.add(new ParameterError("sort", "property must be one of " + allowedProperties.stream().sorted().toList()));
            return defaultOrder;
        }

        if (parts.length == 1) {
            return Sort.Order.asc(property);
        }

        String direction = parts[1].strip().toLowerCase(Locale.ROOT);

        return switch (direction) {
            case "asc" -> Sort.Order.asc(property);
            case "desc" -> Sort.Order.desc(property);
            default -> {
                errors.add(new ParameterError("sort", "direction must be asc or desc"));
                yield defaultOrder;
            }
        };

    }

}
