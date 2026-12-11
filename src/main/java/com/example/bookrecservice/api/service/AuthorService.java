package com.example.bookrecservice.api.service;

import com.example.bookrecservice.api.dto.AuthorDto;
import com.example.bookrecservice.api.mapper.AuthorMapper;
import com.example.bookrecservice.api.model.Author;
import com.example.bookrecservice.api.repository.AuthorRepository;
import jakarta.persistence.EntityNotFoundException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
public class AuthorService {

    private final AuthorRepository authorRepository;
    private final AuthorMapper     authorMapper;

    public AuthorService(AuthorRepository authorRepository, AuthorMapper authorMapper) {
        this.authorRepository = authorRepository;
        this.authorMapper     = authorMapper;
    }

    public Page<AuthorDto> findAll(Pageable pageable) {
        return authorRepository.findAll(pageable).map(authorMapper::toDto);
    }

    public AuthorDto findById(Long id) {
        return authorMapper.toDto(getAuthor(id));
    }

    @Transactional
    public AuthorDto create(String name) {
        return authorMapper.toDto(
            authorRepository.save(
                new Author(name.strip()))
        );
    }

    @Transactional
    public AuthorDto update(Long id, String name) {

        Author author = getAuthor(id);
        author.setName(name.strip());

        return authorMapper.toDto(author);

    }

    @Transactional
    public void delete(Long id) {
        authorRepository.delete(getAuthor(id));
    }

    private Author getAuthor(Long id) {
        return authorRepository.findById(id)
                .orElseThrow(() -> new EntityNotFoundException("Author %d not found".formatted(id)));
    }

}
