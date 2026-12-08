package com.example.bookrecservice.mapper;

import com.example.bookrecservice.dto.AuthorDto;
import com.example.bookrecservice.model.Author;
import org.mapstruct.Mapper;
import org.mapstruct.ReportingPolicy;

@Mapper(componentModel = "spring", unmappedTargetPolicy = ReportingPolicy.ERROR)
public interface AuthorMapper {

    AuthorDto toDto(Author author);

}
