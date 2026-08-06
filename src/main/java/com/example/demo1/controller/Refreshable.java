package com.example.demo1.controller;

/** Implemented by dashboard views that can re-read their data from the database. */
public interface Refreshable {

    /** Reload the view's data from the database (used for live auto-refresh). */
    void refresh();
}
