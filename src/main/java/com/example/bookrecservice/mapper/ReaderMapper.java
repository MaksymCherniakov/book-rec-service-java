package com.example.bookrecservice.mapper;

import com.example.bookrecservice.dto.ReaderDto;
import com.example.bookrecservice.dto.ReaderRequest;
import com.example.bookrecservice.model.Reader;
import com.example.bookrecservice.model.Tag;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.MappingTarget;
import org.mapstruct.ReportingPolicy;

import java.util.Set;
import java.util.TreeSet;

@Mapper(componentModel = "spring", unmappedTargetPolicy = ReportingPolicy.ERROR)
public interface ReaderMapper {

    ReaderDto toDto(Reader reader);

    @Mapping(target = "tags", ignore = true)
    void update(ReaderRequest request, @MappingTarget Reader reader);

    default Set<String> toTagNames(Set<Tag> tags) {

        Set<String> tagNames = new TreeSet<>();

        for (Tag tag : tags) {
            tagNames.add(tag.getName());
        }

        return tagNames;

    }

}
