package ru.uniproject.project.entity;

import jakarta.persistence.*;

@Entity
@Table(name = "project_statuses", schema = "uniproject")
public class ProjectStatus {

    @Id
    @Column(name = "code", length = 20)
    private String code;

    @Column(name = "name", nullable = false, length = 80)
    private String name;

    public String getCode() {
        return code;
    }

    public void setCode(String code) {
        this.code = code;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }
}
