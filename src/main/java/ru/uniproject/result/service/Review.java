package ru.uniproject.result.service;

import java.util.List;

public record Review(boolean open, boolean visible, String notice, List<StudentGrade> grades,
                     Short personalScore, String comment, String author) {
}
