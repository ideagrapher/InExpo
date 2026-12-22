package com.inexpo.app;

/** Implemented by every screen so the activity can refresh it and drive the + button. */
public interface Screen {
    void refresh();
    default boolean hasAdd() { return false; }
    default void onAdd() { }
}
