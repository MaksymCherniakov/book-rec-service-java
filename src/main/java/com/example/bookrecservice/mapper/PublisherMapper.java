package com.example.bookrecservice.mapper;

import com.example.bookrecservice.dto.PublisherDto;
import com.example.bookrecservice.model.Publisher;
import org.mapstruct.Mapper;
import org.mapstruct.ReportingPolicy;

@Mapper(componentModel = "spring", unmappedTargetPolicy = ReportingPolicy.ERROR)
public interface PublisherMapper {

    PublisherDto toDto(Publisher publisher);

}
