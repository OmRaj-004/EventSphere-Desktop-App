package com.eventsphere.desktop;

import com.eventsphere.model.User;

public final class SessionContext {
    private static final SessionContext INSTANCE = new SessionContext();

    private User currentUser;

    private SessionContext() {
    }

    public static SessionContext getInstance() {
        return INSTANCE;
    }

    public User getCurrentUser() {
        return currentUser;
    }

    public void setCurrentUser(User currentUser) {
        this.currentUser = currentUser;
    }

    public boolean isAuthenticated() {
        return currentUser != null;
    }

    public User.Role getRole() {
        return currentUser != null ? currentUser.getRole() : null;
    }

    public void clear() {
        this.currentUser = null;
    }
}
