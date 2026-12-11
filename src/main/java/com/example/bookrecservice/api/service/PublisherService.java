package com.example.bookrecservice.api.service;

import com.example.bookrecservice.api.dto.PublisherDto;
import com.example.bookrecservice.api.mapper.PublisherMapper;
import com.example.bookrecservice.api.model.Publisher;
import com.example.bookrecservice.api.repository.PublisherRepository;
import jakarta.persistence.EntityNotFoundException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
public class PublisherService {

    private final PublisherRepository publisherRepository;
    private final PublisherMapper     publisherMapper;

    public PublisherService(PublisherRepository publisherRepository, PublisherMapper publisherMapper) {
        this.publisherRepository = publisherRepository;
        this.publisherMapper     = publisherMapper;
    }

    public Page<PublisherDto> findAll(Pageable pageable) {
        return publisherRepository.findAll(pageable).map(publisherMapper::toDto);
    }

    public PublisherDto findById(Long id) {
        return publisherMapper.toDto(getPublisher(id));
    }

    @Transactional
    public PublisherDto create(String name) {
        return publisherMapper.toDto(
            publisherRepository.save(
                new Publisher(name.strip())
            )
        );
    }

    @Transactional
    public PublisherDto update(Long id, String name) {

        Publisher publisher = getPublisher(id);
        publisher.setName(name.strip());

        return publisherMapper.toDto(publisher);

    }

    @Transactional
    public void delete(Long id) {
        publisherRepository.delete(getPublisher(id));
    }

    private Publisher getPublisher(Long id) {
        return publisherRepository.findById(id)
                .orElseThrow(() -> new EntityNotFoundException("Publisher %d not found".formatted(id)));
    }

}
