package dev.jessentials.core;

/** Bereiche im Jessentials-Menue. */
public enum Category {
    CHAT("Chat"),
    HUD("HUD"),
    VISUALS("Visuals"),
    STREAM("Stream"),
    TOOLS("Tools"),
    MUSIC("Musik"),
    SERVER("Server"),
    THEMES("Themes");

    public final String label;

    Category(String label) { this.label = label; }
}
