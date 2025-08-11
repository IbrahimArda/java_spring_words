package com.rafaSilva27.wordyApp.repository;

import com.rafaSilva27.wordyApp.models.Match;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface MatchRepository extends JpaRepository<Match, Long> {


    @Query("SELECT m FROM Match m WHERE m.isActive = true AND (m.player1.id = :userId OR m.player2.id = :userId)")
    List<Match> findByIsActiveTrueAndPlayers(@Param("userId") Long userId);

    @Query("SELECT m FROM Match m WHERE m.isActive = false AND (m.player1.id = :userId OR m.player2.id = :userId)")
    List<Match> findByIsActiveFalseAndPlayers(Long userId);
}
