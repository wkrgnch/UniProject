package ru.uniproject.result.repository;

import java.time.Instant;

public interface FileInfo {

    Long getId();

    String getKind();

    String getName();

    Long getSize();

    Instant getUploadedAt();

    String getAuthor();
}
