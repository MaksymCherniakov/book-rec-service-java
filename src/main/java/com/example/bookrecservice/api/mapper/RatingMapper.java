package com.example.bookrecservice.api.mapper;

import com.example.bookrecservice.api.dto.RatingDto;
import com.example.bookrecservice.api.model.Rating;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.ReportingPolicy;

@Mapper(componentModel = "spring", unmappedTargetPolicy = ReportingPolicy.ERROR)
public interface RatingMapper {

    @Mapping(target = "userId"  , source = "reader.userId")
    @Mapping(target = "bookIsbn", source = "book.isbn")
    RatingDto toDto(Rating rating);

}
