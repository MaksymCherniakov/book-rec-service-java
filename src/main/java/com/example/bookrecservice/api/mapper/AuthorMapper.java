package com.example.bookrecservice.api.mapper;

import com.example.bookrecservice.api.dto.AuthorDto;
import com.example.bookrecservice.api.model.Author;
import org.mapstruct.Mapper;
import org.mapstruct.ReportingPolicy;

@Mapper(componentModel = "spring", unmappedTargetPolicy = ReportingPolicy.ERROR)
public interface AuthorMapper {

    AuthorDto toDto(Author author);

}
