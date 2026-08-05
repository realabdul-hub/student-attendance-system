package com.example.demo1;

import com.example.demo1.model.User;

/** Holds the currently logged-in user and other runtime session state. */
public final class Session {

    public static User currentUser;

    private Session() {
    }
}
