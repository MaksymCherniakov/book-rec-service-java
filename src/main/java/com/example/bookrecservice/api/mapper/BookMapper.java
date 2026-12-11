package com.example.bookrecservice.api.mapper;

import com.example.bookrecservice.api.dto.BookDto;
import com.example.bookrecservice.api.dto.BookRequest;
import com.example.bookrecservice.api.model.Book;
import com.example.bookrecservice.api.model.UrlImages;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.MappingTarget;
import org.mapstruct.ReportingPolicy;

@Mapper(componentModel = "spring", unmappedTargetPolicy = ReportingPolicy.ERROR)
public interface BookMapper {

    @Mapping(target = "author", source = "author.name")
    @Mapping(target = "publisher", source = "publisher.name")
    @Mapping(target = "imageUrlSmall", source = "urlImages.small")
    @Mapping(target = "imageUrlMedium", source = "urlImages.medium")
    @Mapping(target = "imageUrlLarge", source = "urlImages.large")
    BookDto toDto(Book book);

    // the request has author and publisher names; the service finds or creates the entities
    @Mapping(target = "author", ignore = true)
    @Mapping(target = "publisher", ignore = true)
    @Mapping(target = "urlImages", source = "request")
    void update(BookRequest request, @MappingTarget Book book);

    default UrlImages toUrlImages(BookRequest request) {
        return new UrlImages(request.imageUrlSmall(), request.imageUrlMedium(), request.imageUrlLarge());
    }

}
