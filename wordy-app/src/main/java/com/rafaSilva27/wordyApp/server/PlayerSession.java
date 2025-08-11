package com.rafaSilva27.wordyApp.server;

import org.springframework.web.socket.WebSocketSession;

public class PlayerSession {
    private Long userId;
    private WebSocketSession session;

    public PlayerSession(Long userId, WebSocketSession session) {
        this.userId = userId;
        this.session = session;
    }

    public Long getUserId() {
        return userId;
    }

    public WebSocketSession getSession() {
        return session;
    }
}
