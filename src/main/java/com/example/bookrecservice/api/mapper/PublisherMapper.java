package com.example.bookrecservice.api.mapper;

import com.example.bookrecservice.api.dto.PublisherDto;
import com.example.bookrecservice.api.model.Publisher;
import org.mapstruct.Mapper;
import org.mapstruct.ReportingPolicy;

@Mapper(componentModel = "spring", unmappedTargetPolicy = ReportingPolicy.ERROR)
public interface PublisherMapper {

    PublisherDto toDto(Publisher publisher);

}
