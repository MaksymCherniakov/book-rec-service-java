package com.example.bookrecservice.api.service;

import com.example.bookrecservice.api.dto.ReaderDto;
import com.example.bookrecservice.api.dto.ReaderRequest;
import com.example.bookrecservice.api.mapper.ReaderMapper;
import com.example.bookrecservice.api.model.Reader;
import com.example.bookrecservice.api.model.Tag;
import com.example.bookrecservice.api.repository.ReaderRepository;
import com.example.bookrecservice.api.repository.TagRepository;
import jakarta.persistence.EntityExistsException;
import jakarta.persistence.EntityNotFoundException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

@Service
@Transactional(readOnly = true)
public class ReaderService {

    private final ReaderRepository readerRepository;
    private final TagRepository tagRepository;
    private final ReaderMapper readerMapper;

    public ReaderService(ReaderRepository readerRepository, TagRepository tagRepository, ReaderMapper readerMapper) {
        this.readerRepository   = readerRepository;
        this.tagRepository      = tagRepository;
        this.readerMapper       = readerMapper;
    }

    public Page<ReaderDto> findAll(Pageable pageable) {
        return readerRepository.findAll(pageable).map(readerMapper::toDto);
    }

    public ReaderDto findByUserId(Integer userId) {
        return readerMapper.toDto(getReader(userId));
    }

    @Transactional
    public ReaderDto create(Integer userId, ReaderRequest request) {

        if (readerRepository.existsByUserId(userId)) {
            throw new EntityExistsException("Reader %d already exists".formatted(userId));
        }

        Reader reader = new Reader(userId, request.age(), findOrCreateTags(request.tags()));

        return readerMapper.toDto(readerRepository.save(reader));

    }

    @Transactional
    public ReaderDto update(Integer userId, ReaderRequest request) {

        Reader reader = getReader(userId);

        readerMapper.update(request, reader);
        reader.setTags(findOrCreateTags(request.tags()));

        return readerMapper.toDto(reader);

    }

    @Transactional
    public void delete(Integer userId) {
        readerRepository.deleteByUserId(userId);
    }

    private Reader getReader(Integer userId) {
        return readerRepository.findWithTagsByUserId(userId)
                .orElseThrow(() -> new EntityNotFoundException("Reader %d not found".formatted(userId)));
    }

    private Set<Tag> findOrCreateTags(Set<String> names) {

        if (names == null || names.isEmpty()) {
            throw new IllegalArgumentException("A reader must have at least one tag");
        }

        Set<Tag> tags = new HashSet<>(tagRepository.findByNameIn(names));

        Set<String> missingNames = new HashSet<>(names);

        for (Tag tag : tags) {
            missingNames.remove(tag.getName());
        }

        List<Tag> newTags = new ArrayList<>();

        for (String name : missingNames) {
            newTags.add(new Tag(name));
        }

        tags.addAll(tagRepository.saveAll(newTags));

        return tags;

    }

}
