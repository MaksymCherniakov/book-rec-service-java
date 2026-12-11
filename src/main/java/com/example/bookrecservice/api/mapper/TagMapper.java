package com.example.bookrecservice.api.mapper;

import com.example.bookrecservice.api.dto.TagDto;
import com.example.bookrecservice.api.model.Tag;
import org.mapstruct.Mapper;
import org.mapstruct.ReportingPolicy;

@Mapper(componentModel = "spring", unmappedTargetPolicy = ReportingPolicy.ERROR)
public interface TagMapper {

    TagDto toDto(Tag tag);

}
