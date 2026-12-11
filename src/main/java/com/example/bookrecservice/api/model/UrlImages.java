package com.example.bookrecservice.api.model;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;

@Embeddable
public record UrlImages(

        @Column(name = "image_url_small", nullable = false)
        String small,

        @Column(name = "image_url_medium", nullable = false)
        String medium,

        @Column(name = "image_url_large", nullable = false)
        String large

) {
}
