package com.example.bookrecservice.api.service;

import com.example.bookrecservice.api.dto.TagDto;
import com.example.bookrecservice.api.mapper.TagMapper;
import com.example.bookrecservice.api.model.Tag;
import com.example.bookrecservice.api.repository.TagRepository;
import jakarta.persistence.EntityNotFoundException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
public class TagService {

    private final TagRepository tagRepository;
    private final TagMapper     tagMapper;

    public TagService(TagRepository tagRepository, TagMapper tagMapper) {
        this.tagRepository = tagRepository;
        this.tagMapper     = tagMapper;
    }

    public Page<TagDto> findAll(Pageable pageable) {
        return tagRepository.findAll(pageable).map(tagMapper::toDto);
    }

    public TagDto findById(Long id) {
        return tagRepository.findById(id)
                .map(tagMapper::toDto)
                .orElseThrow(() -> new EntityNotFoundException("Tag %d not found".formatted(id)));
    }

    @Transactional
    public TagDto create(String name) {
        return tagMapper.toDto(tagRepository.save(new Tag(name)));
    }

    @Transactional
    public void delete(Long id) {
        tagRepository.deleteById(id);
    }

}
