package com.openclassrooms.mddapi.mapper;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

import com.openclassrooms.mddapi.dto.response.TopicDto;
import com.openclassrooms.mddapi.model.Topic;

class TopicMapperTest {

	private final TopicMapper mapper = new TopicMapper();

	private static Topic topic() {
		Topic topic = new Topic();
		topic.setId(3L);
		topic.setName("Java");
		topic.setDescription("Le langage Java");
		return topic;
	}

	@Test
	void toDto_copiesEveryField_subscribed() {
		TopicDto dto = mapper.toDto(topic(), true);

		assertThat(dto).isEqualTo(new TopicDto(3L, "Java", "Le langage Java", true));
	}

	@Test
	void toDto_notSubscribed() {
		TopicDto dto = mapper.toDto(topic(), false);

		assertThat(dto.subscribed()).isFalse();
		assertThat(dto.id()).isEqualTo(3L);
		assertThat(dto.name()).isEqualTo("Java");
		assertThat(dto.description()).isEqualTo("Le langage Java");
	}
}
