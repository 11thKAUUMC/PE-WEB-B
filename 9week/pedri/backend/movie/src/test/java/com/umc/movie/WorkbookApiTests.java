package com.umc.movie;

import com.umc.movie.entity.Favorite;
import com.umc.movie.entity.Member;
import com.umc.movie.repository.FavoriteRepository;
import com.umc.movie.repository.MemberRepository;
import com.umc.movie.repository.RatingRepository;
import com.umc.movie.util.JwtUtil;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
class WorkbookApiTests {

    private static final long MOVIE_ID = 550L;
    private static final String FAVORITE_BODY = """
            {"movieId":550}
            """;
    private static final String RATING_BODY = """
            {"movieId":550,"score":4,"comment":"재밌어요"}
            """;

    @Autowired MockMvc mvc;
    @Autowired MemberRepository members;
    @Autowired FavoriteRepository favorites;
    @Autowired RatingRepository ratings;
    @Autowired JwtUtil jwtUtil;

    private Member member;
    private String authorization;

    @BeforeEach
    void createTestMember() {
        String id = UUID.randomUUID().toString();
        member = members.save(new Member(id + "@example.com", "unused-hash", id.substring(0, 12)));
        authorization = "Bearer " + jwtUtil.createAccessToken(member.getMemberId(), member.getEmail());
    }

    @Test
    @DisplayName("토큰 없이 즐겨찾기 등록을 요청하면 401과 AUTH401_2가 반환된다")
    void rejectsFavoriteWithoutToken() throws Exception {
        mvc.perform(jsonPost("/favorites", FAVORITE_BODY))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value("AUTH401_2"));
    }

    @Test
    @DisplayName("토큰과 함께 즐겨찾기를 등록하면 201과 영화 ID가 반환된다")
    void createsFavoriteWithToken() throws Exception {
        mvc.perform(jsonPost("/favorites", FAVORITE_BODY).header(HttpHeaders.AUTHORIZATION, authorization))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.code").value("COMMON201"))
                .andExpect(jsonPath("$.result.movieId").value(MOVIE_ID));
        assertThat(favorites.existsByMember_MemberIdAndMovieId(member.getMemberId(), MOVIE_ID)).isTrue();
    }

    @Test
    @DisplayName("즐겨찾기를 중복 등록하면 409와 FAVORITE409_1이 반환된다")
    void rejectsDuplicateFavorite() throws Exception {
        favorites.save(new Favorite(member, MOVIE_ID));

        mvc.perform(jsonPost("/favorites", FAVORITE_BODY).header(HttpHeaders.AUTHORIZATION, authorization))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("FAVORITE409_1"));
    }

    @Test
    @DisplayName("즐겨찾기하지 않은 영화를 조회하면 200과 isFavorite false가 반환된다")
    void returnsFalseForUnfavoritedMovie() throws Exception {
        mvc.perform(get("/favorites/{movieId}", MOVIE_ID).header(HttpHeaders.AUTHORIZATION, authorization))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.result.isFavorite").value(false));
    }

    @Test
    @DisplayName("토큰 없이 평점 등록을 요청하면 401과 AUTH401_2가 반환된다")
    void rejectsRatingWithoutToken() throws Exception {
        mvc.perform(jsonPost("/ratings", RATING_BODY))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value("AUTH401_2"));
    }

    @Test
    @DisplayName("토큰과 함께 평점을 등록하면 201과 저장된 영화 ID가 반환된다")
    void createsRatingWithToken() throws Exception {
        mvc.perform(jsonPost("/ratings", RATING_BODY).header(HttpHeaders.AUTHORIZATION, authorization))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.code").value("COMMON201"))
                .andExpect(jsonPath("$.result.movieId").value(MOVIE_ID))
                .andExpect(jsonPath("$.result.score").value(4));
        assertThat(ratings.existsByMember_MemberIdAndMovieId(member.getMemberId(), MOVIE_ID)).isTrue();
    }

    @Test
    @DisplayName("즐겨찾기 중복으로 영화 기록 저장이 실패하면 평점도 롤백된다")
    void rollsBackRatingWhenFavoriteAlreadyExists() throws Exception {
        favorites.save(new Favorite(member, MOVIE_ID));
        long ratingCount = ratings.count();

        mvc.perform(jsonPost("/movie-records", """
                {"movieId":550,"score":4,"comment":"롤백 확인","addToFavorites":true}
                """).header(HttpHeaders.AUTHORIZATION, authorization))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("FAVORITE409_1"));

        assertThat(ratings.count()).isEqualTo(ratingCount);
        assertThat(ratings.existsByMember_MemberIdAndMovieId(member.getMemberId(), MOVIE_ID)).isFalse();
    }

    @Test
    @DisplayName("Swagger 문서를 공개하고 인증이 필요한 API에만 Bearer 인증을 안내한다")
    void servesPublicDocsWithPerOperationSecurity() throws Exception {
        mvc.perform(get("/swagger-ui/index.html")).andExpect(status().isOk());
        mvc.perform(get("/v3/api-docs"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.components.securitySchemes.bearerAuth.scheme").value("bearer"))
                .andExpect(jsonPath("$.paths['/members'].post.security").doesNotExist())
                .andExpect(jsonPath("$.paths['/auth/login'].post.security").doesNotExist())
                .andExpect(jsonPath("$.paths['/members/{memberId}/ratings'].get.security").doesNotExist())
                .andExpect(jsonPath("$.paths['/favorites'].post.security[0].bearerAuth").isArray())
                .andExpect(jsonPath("$.paths['/favorites'].post.responses['409'].description").value("FAVORITE409_1 이미 등록한 즐겨찾기"))
                .andExpect(jsonPath("$.paths['/ratings/{ratingId}'].patch.security[0].bearerAuth").isArray());
    }

    private MockHttpServletRequestBuilder jsonPost(String path, String body) {
        return post(path).contentType(MediaType.APPLICATION_JSON).content(body);
    }
}
