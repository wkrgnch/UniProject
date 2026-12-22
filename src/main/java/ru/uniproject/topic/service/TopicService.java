package ru.uniproject.topic.service;

import java.util.List;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import ru.uniproject.topic.entity.Topic;
import ru.uniproject.topic.repository.TopicRepository;
import ru.uniproject.user.service.DirectoryService;

@Service
@Transactional(readOnly = true)
public class TopicService {

    private final TopicRepository topics;
    private final DirectoryService directory;

    public TopicService(TopicRepository topics, DirectoryService directory) {
        this.topics = topics;
        this.directory = directory;
    }

    public List<Topic> all() {
        return topics.findAll(Sort.by("id").descending());
    }

    public List<Topic> published() {
        return topics.findByPublishedTrueOrderByCreatedAtDesc();
    }

    public Topic publishedTopic(Long id) {
        return topics.findById(id)
                .filter(Topic::isPublished)
                .orElseThrow(() -> new IllegalArgumentException("Выберите опубликованную тему."));
    }

    @Transactional
    public void create(String email, String title, String description, boolean publish) {
        if (title.isBlank() || title.strip().length() > 250 || description.isBlank()) {
            throw new IllegalArgumentException("Укажите название до 250 символов и описание темы.");
        }

        Topic topic = new Topic();
        topic.setCoordinator(directory.coordinator(email));
        topic.setTitle(title.strip());
        topic.setDescription(description.strip());
        topic.setPublished(publish);
        topics.save(topic);
    }

    @Transactional
    public void publish(Long id) {
        Topic topic = topics.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Тема не найдена."));
        topic.setPublished(true);
    }
}
