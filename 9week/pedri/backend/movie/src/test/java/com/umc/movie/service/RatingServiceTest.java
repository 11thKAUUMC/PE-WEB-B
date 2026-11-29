package com.umc.movie.service;

import com.umc.movie.dto.CreateRatingRequest;
import com.umc.movie.dto.UpdateRatingRequest;
import com.umc.movie.entity.Member;
import com.umc.movie.entity.Rating;
import com.umc.movie.exception.ApiException;
import com.umc.movie.repository.MemberRepository;
import com.umc.movie.repository.RatingRepository;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class RatingServiceTest {

    @Mock RatingRepository ratings;
    @Mock MemberRepository members;
    @InjectMocks RatingService service;

    @Test
    @DisplayName("같은 영화에 평점을 다시 등록하면 RATING409_1을 던진다")
    void rejectsDuplicateRating() {
        Member member = new Member("rating@example.com", "unused-hash", "평점팬");
        when(members.findById(1L)).thenReturn(Optional.of(member));
        when(ratings.existsByMember_MemberIdAndMovieId(1L, 550L)).thenReturn(true);

        assertThatThrownBy(() -> service.create(1L, new CreateRatingRequest(550L, 4, "재밌어요")))
                .isInstanceOfSatisfying(ApiException.class, error -> {
                    assertThat(error.getStatus()).isEqualTo(HttpStatus.CONFLICT);
                    assertThat(error.getCode()).isEqualTo("RATING409_1");
                });
        verify(ratings, never()).save(any(Rating.class));
    }

    @Test
    @DisplayName("다른 회원의 평점을 수정하면 RATING403_1을 던진다")
    void rejectsUpdateByAnotherMember() {
        Member owner = mock(Member.class);
        when(owner.getMemberId()).thenReturn(1L);
        Rating rating = new Rating(owner, 550L, 4, "기존 한줄평");
        when(ratings.findById(10L)).thenReturn(Optional.of(rating));

        assertThatThrownBy(() -> service.update(2L, 10L, new UpdateRatingRequest(1, "수정")))
                .isInstanceOfSatisfying(ApiException.class, error -> {
                    assertThat(error.getStatus()).isEqualTo(HttpStatus.FORBIDDEN);
                    assertThat(error.getCode()).isEqualTo("RATING403_1");
                });
        assertThat(rating.getScore()).isEqualTo(4);
        verify(ratings, never()).flush();
    }
}
