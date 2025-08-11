package com.rafaSilva27.wordyApp.repository;

import com.rafaSilva27.wordyApp.models.MatchUser;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface MatchUserRepository extends JpaRepository<MatchUser, Long> {

    List<MatchUser> findByMatchId(Long matchId);

    Optional<MatchUser> findByMatchIdAndUserId(Long matchId, Long userId);

}
