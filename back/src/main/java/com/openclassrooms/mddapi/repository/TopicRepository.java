package com.openclassrooms.mddapi.repository;

import org.springframework.data.jpa.repository.JpaRepository;

import com.openclassrooms.mddapi.model.Topic;

/**
 * Data access to the {@link Topic} entity (topics are seeded by {@code data.sql}).
 */
public interface TopicRepository extends JpaRepository<Topic, Long> {

}
