package com.rafaSilva27.wordyApp.service;

import com.rafaSilva27.wordyApp.models.Match;
import com.rafaSilva27.wordyApp.models.MatchUser;
import com.rafaSilva27.wordyApp.models.User;
import com.rafaSilva27.wordyApp.repository.MatchUserRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

@Service
public class MatchUserService {

    private final MatchUserRepository matchUserRepository;

    @Autowired
    public MatchUserService(MatchUserRepository matchUserRepository) {
        this.matchUserRepository = matchUserRepository;
    }

    public void saveWinner(Match match, User user) {
        MatchUser matchUser = new MatchUser();
        matchUser.setMatch(match);
        matchUser.setUser(user);
        matchUser.setWinner(true);

        matchUserRepository.save(matchUser);
    }

    public void saveLoser(Match match, User user) {
        MatchUser matchUser = new MatchUser();
        matchUser.setMatch(match);
        matchUser.setUser(user);
        matchUser.setWinner(false);

        matchUserRepository.save(matchUser);
    }
}
