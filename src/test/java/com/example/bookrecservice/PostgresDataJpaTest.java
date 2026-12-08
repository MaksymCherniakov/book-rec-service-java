package com.example.bookrecservice;

import com.example.bookrecservice.mapper.AuthorMapperImpl;
import com.example.bookrecservice.mapper.BookMapperImpl;
import com.example.bookrecservice.mapper.PublisherMapperImpl;
import com.example.bookrecservice.mapper.RatingMapperImpl;
import com.example.bookrecservice.mapper.ReaderMapperImpl;
import com.example.bookrecservice.mapper.TagMapperImpl;
import com.example.bookrecservice.service.AuthorService;
import com.example.bookrecservice.service.BookService;
import com.example.bookrecservice.service.PublisherService;
import com.example.bookrecservice.service.RatingService;
import com.example.bookrecservice.service.ReaderService;
import com.example.bookrecservice.service.TagService;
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
