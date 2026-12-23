package ru.uniproject.result.service;

import java.util.List;

public record Review(boolean open, String notice, List<StudentGrade> grades,
                     Short personalScore, String comment, String author) {
}
