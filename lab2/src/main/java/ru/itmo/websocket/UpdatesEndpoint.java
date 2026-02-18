package ru.itmo.websocket;

import jakarta.enterprise.context.ApplicationScoped;
import jakarta.websocket.*;
import jakarta.websocket.server.ServerEndpoint;

import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

@ServerEndpoint("/ws/updates")
@ApplicationScoped
public class UpdatesEndpoint {

    private static final Set<Session> SESSIONS = ConcurrentHashMap.newKeySet();

    @OnOpen
    public void onOpen(Session session) {
        SESSIONS.add(session);
    }

    @OnClose
    public void onClose(Session session) {
        SESSIONS.remove(session);
    }

    @OnError
    public void onError(Session session, Throwable t) {
        SESSIONS.remove(session);
    }

    public static void broadcast(String message) {
        for (Session s : SESSIONS) {
            try {
                if (s.isOpen()) {
                    s.getAsyncRemote().sendText(message);
                }
            } catch (Exception ignored) {
            }
        }
    }
}
