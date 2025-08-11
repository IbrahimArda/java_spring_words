package com.rafaSilva27.wordyApp.repository;

import com.rafaSilva27.wordyApp.models.MatchState;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface MatchStateRepository extends JpaRepository<MatchState, Long> {
    Optional<MatchState> findByMatchId(Long matchId);
}
