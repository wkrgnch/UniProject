package ru.uniproject.stage.entity;

import jakarta.persistence.*;

@Entity
@Table(name = "stage_statuses", schema = "uniproject")
public class StageStatus {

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
