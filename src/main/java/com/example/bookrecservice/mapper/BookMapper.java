package com.example.bookrecservice.mapper;

import com.example.bookrecservice.dto.BookDto;
import com.example.bookrecservice.dto.BookRequest;
import com.example.bookrecservice.model.Book;
import com.example.bookrecservice.model.UrlImages;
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
