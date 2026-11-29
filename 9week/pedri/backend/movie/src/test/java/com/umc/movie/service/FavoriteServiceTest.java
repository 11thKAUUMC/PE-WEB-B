package com.umc.movie.service;

import com.umc.movie.dto.CreateFavoriteRequest;
import com.umc.movie.entity.Favorite;
import com.umc.movie.entity.Member;
import com.umc.movie.exception.ApiException;
import com.umc.movie.repository.FavoriteRepository;
import com.umc.movie.repository.MemberRepository;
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
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class FavoriteServiceTest {

    @Mock FavoriteRepository favorites;
    @Mock MemberRepository members;
    @InjectMocks FavoriteService service;

    private final Member member = new Member("favorite@example.com", "unused-hash", "즐겨찾기팬");

    @Test
    @DisplayName("새 영화는 즐겨찾기로 저장하고 영화 ID를 돌려준다")
    void createsFavorite() {
        when(members.findById(1L)).thenReturn(Optional.of(member));
        when(favorites.saveAndFlush(any(Favorite.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        assertThat(service.create(1L, new CreateFavoriteRequest(550L)).movieId()).isEqualTo(550L);
        verify(favorites).saveAndFlush(any(Favorite.class));
    }

    @Test
    @DisplayName("이미 즐겨찾기한 영화는 저장하지 않고 FAVORITE409_1을 던진다")
    void rejectsDuplicateBeforeSaving() {
        when(members.findById(1L)).thenReturn(Optional.of(member));
        when(favorites.existsByMember_MemberIdAndMovieId(1L, 550L)).thenReturn(true);

        assertThatThrownBy(() -> service.create(1L, new CreateFavoriteRequest(550L)))
                .isInstanceOfSatisfying(ApiException.class, error -> {
                    assertThat(error.getStatus()).isEqualTo(HttpStatus.CONFLICT);
                    assertThat(error.getCode()).isEqualTo("FAVORITE409_1");
                });
        verify(favorites, never()).saveAndFlush(any(Favorite.class));
    }
}
