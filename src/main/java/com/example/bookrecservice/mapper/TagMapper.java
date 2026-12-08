package com.example.bookrecservice.mapper;

import com.example.bookrecservice.dto.TagDto;
import com.example.bookrecservice.model.Tag;
import org.mapstruct.Mapper;
import org.mapstruct.ReportingPolicy;

@Mapper(componentModel = "spring", unmappedTargetPolicy = ReportingPolicy.ERROR)
public interface TagMapper {

    TagDto toDto(Tag tag);

}
