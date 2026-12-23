package ru.uniproject.result.service;

public enum Material {

    REPORT("report", "Пояснительная записка", ".pdf", "application/pdf"),
    PRESENTATION("presentation", "Презентация", ".pptx",
            "application/vnd.openxmlformats-officedocument.presentationml.presentation");

    private final String code;
    private final String title;
    private final String extension;
    private final String mime;

    Material(String code, String title, String extension, String mime) {
        this.code = code;
        this.title = title;
        this.extension = extension;
        this.mime = mime;
    }

    public String getCode() {
        return code;
    }

    public String getTitle() {
        return title;
    }

    public String getExtension() {
        return extension;
    }

    public String getMime() {
        return mime;
    }

    public static Material from(String code) {
        for (Material material : values()) {
            if (material.code.equals(code)) {
                return material;
            }
        }
        throw new IllegalArgumentException("Неизвестный вид материала.");
    }
}
