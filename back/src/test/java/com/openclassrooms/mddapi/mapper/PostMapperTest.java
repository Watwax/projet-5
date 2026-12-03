package com.openclassrooms.mddapi.mapper;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.LocalDateTime;
import java.util.List;

import org.junit.jupiter.api.Test;

import com.openclassrooms.mddapi.dto.request.CreatePostRequest;
import com.openclassrooms.mddapi.dto.response.CommentDto;
import com.openclassrooms.mddapi.dto.response.PostDetailDto;
import com.openclassrooms.mddapi.dto.response.PostDto;
import com.openclassrooms.mddapi.model.Post;
import com.openclassrooms.mddapi.model.Topic;
import com.openclassrooms.mddapi.model.User;

class PostMapperTest {

	private static final LocalDateTime CREATED_AT = LocalDateTime.of(2026, 1, 15, 10, 30);

	private final PostMapper mapper = new PostMapper();

	private static Post post(Long id, String title) {
		Topic topic = new Topic();
		topic.setId(1L);
		topic.setName("Java");
		User author = new User();
		author.setId(7L);
		author.setUsername("alice");
		author.setEmail("alice@test.fr");
		author.setPassword("$2a$10$hash");
		Post post = new Post();
		post.setId(id);
		post.setTitle(title);
		post.setContent("Contenu");
		post.setCreatedAt(CREATED_AT);
		post.setTopic(topic);
		post.setAuthor(author);
		return post;
	}

	@Test
	void toDto_copiesEveryField_andFlattensTopicAndAuthor() {
		PostDto dto = mapper.toDto(post(10L, "Titre"));

		assertThat(dto).isEqualTo(new PostDto(10L, "Titre", "Contenu", CREATED_AT, "Java", "alice"));
	}

	@Test
	void toDto_nullTopicAndAuthor_giveNullNames() {
		Post post = post(10L, "Titre");
		post.setTopic(null);
		post.setAuthor(null);

		PostDto dto = mapper.toDto(post);

		assertThat(dto.topicName()).isNull();
		assertThat(dto.authorUsername()).isNull();
		assertThat(dto.title()).isEqualTo("Titre");
	}

	@Test
	void toDtos_keepsOrder() {
		List<PostDto> dtos = mapper.toDtos(List.of(post(2L, "B"), post(1L, "A")));

		assertThat(dtos).extracting(PostDto::id).containsExactly(2L, 1L);
		assertThat(dtos).extracting(PostDto::title).containsExactly("B", "A");
	}

	@Test
	void toDtos_emptyList() {
		assertThat(mapper.toDtos(List.of())).isEmpty();
	}

	@Test
	void toDetailDto_copiesPostFieldsAndComments() {
		List<CommentDto> comments = List.of(new CommentDto(5L, "Bravo", CREATED_AT, "bob"));

		PostDetailDto dto = mapper.toDetailDto(post(10L, "Titre"), comments);

		assertThat(dto).isEqualTo(new PostDetailDto(10L, "Titre", "Contenu", CREATED_AT, "Java", "alice", comments));
	}

	@Test
	void toDetailDto_nullRelations_andNoComment() {
		Post post = post(10L, "Titre");
		post.setTopic(null);
		post.setAuthor(null);

		PostDetailDto dto = mapper.toDetailDto(post, List.of());

		assertThat(dto.topicName()).isNull();
		assertThat(dto.authorUsername()).isNull();
		assertThat(dto.comments()).isEmpty();
	}

	@Test
	void toEntity_trimsTitleAndContent_andSetsNothingElse() {
		Post post = mapper.toEntity(new CreatePostRequest(1L, "  Titre \t", "\n Contenu  "));

		assertThat(post.getTitle()).isEqualTo("Titre");
		assertThat(post.getContent()).isEqualTo("Contenu");
		assertThat(post.getId()).isNull();
		assertThat(post.getCreatedAt()).isNull();
		assertThat(post.getTopic()).isNull();
		assertThat(post.getAuthor()).isNull();
	}
}
