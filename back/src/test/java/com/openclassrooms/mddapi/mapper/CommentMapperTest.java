package com.openclassrooms.mddapi.mapper;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.LocalDateTime;
import java.util.List;

import org.junit.jupiter.api.Test;

import com.openclassrooms.mddapi.dto.request.CreateCommentRequest;
import com.openclassrooms.mddapi.dto.response.CommentDto;
import com.openclassrooms.mddapi.model.Comment;
import com.openclassrooms.mddapi.model.User;

class CommentMapperTest {

	private static final LocalDateTime CREATED_AT = LocalDateTime.of(2026, 2, 1, 8, 0);

	private final CommentMapper mapper = new CommentMapper();

	private static Comment comment(Long id, String content) {
		User author = new User();
		author.setId(7L);
		author.setUsername("bob");
		author.setEmail("bob@test.fr");
		Comment comment = new Comment();
		comment.setId(id);
		comment.setContent(content);
		comment.setCreatedAt(CREATED_AT);
		comment.setAuthor(author);
		return comment;
	}

	@Test
	void toDto_copiesEveryField_andFlattensAuthor() {
		CommentDto dto = mapper.toDto(comment(4L, "Bravo"));

		assertThat(dto).isEqualTo(new CommentDto(4L, "Bravo", CREATED_AT, "bob"));
	}

	@Test
	void toDto_nullAuthor_givesNullUsername() {
		Comment comment = comment(4L, "Bravo");
		comment.setAuthor(null);

		CommentDto dto = mapper.toDto(comment);

		assertThat(dto.authorUsername()).isNull();
		assertThat(dto.content()).isEqualTo("Bravo");
	}

	@Test
	void toDtos_keepsOrder() {
		List<CommentDto> dtos = mapper.toDtos(List.of(comment(1L, "A"), comment(2L, "B")));

		assertThat(dtos).extracting(CommentDto::id).containsExactly(1L, 2L);
		assertThat(dtos).extracting(CommentDto::content).containsExactly("A", "B");
	}

	@Test
	void toEntity_trimsContent_andSetsNothingElse() {
		Comment comment = mapper.toEntity(new CreateCommentRequest("  Bravo !  "));

		assertThat(comment.getContent()).isEqualTo("Bravo !");
		assertThat(comment.getId()).isNull();
		assertThat(comment.getCreatedAt()).isNull();
		assertThat(comment.getPost()).isNull();
		assertThat(comment.getAuthor()).isNull();
	}
}
