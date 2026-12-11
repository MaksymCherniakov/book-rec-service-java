package com.example.bookrecservice;

import com.example.bookrecservice.api.mapper.AuthorMapperImpl;
import com.example.bookrecservice.api.mapper.BookMapperImpl;
import com.example.bookrecservice.api.mapper.PublisherMapperImpl;
import com.example.bookrecservice.api.mapper.RatingMapperImpl;
import com.example.bookrecservice.api.mapper.ReaderMapperImpl;
import com.example.bookrecservice.api.mapper.TagMapperImpl;
import com.example.bookrecservice.api.service.AuthorService;
import com.example.bookrecservice.api.service.BookService;
import com.example.bookrecservice.api.service.PublisherService;
import com.example.bookrecservice.api.service.RatingService;
import com.example.bookrecservice.api.service.ReaderService;
import com.example.bookrecservice.api.service.TagService;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.context.annotation.Import;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

@Target(ElementType.TYPE)
@Retention(RetentionPolicy.RUNTIME)
@DataJpaTest(showSql = false)
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@Import({AuthorService.class, PublisherService.class, TagService.class, BookService.class, ReaderService.class,
        RatingService.class, AuthorMapperImpl.class, PublisherMapperImpl.class, TagMapperImpl.class,
        BookMapperImpl.class, ReaderMapperImpl.class, RatingMapperImpl.class})
public @interface PostgresDataJpaTest {
}
