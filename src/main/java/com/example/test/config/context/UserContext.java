package com.example.test.config.context;

import org.springframework.stereotype.Component;

@Component
public class UserContext {

    private final ThreadLocal<Long> userIdHolder = new ThreadLocal<>();

    public void setUserId(long userId) {
        userIdHolder.set(userId);
    }

    public long getUserId() {
        Long userId = userIdHolder.get();
        if (userId == null) {
            throw new IllegalArgumentException(
                    "Добавьте хедер x-user-id");
        }
        return userId;
    }

    public void clear() {
        userIdHolder.remove();
    }
}
