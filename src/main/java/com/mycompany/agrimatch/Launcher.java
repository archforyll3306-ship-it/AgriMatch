package com.mycompany.agrimatch;

/** Entry point for the packaged jar (JavaFX refuses to start from an Application subclass on the classpath). */
public final class Launcher {
    private Launcher() {}

    public static void main(String[] args) {
        AgriMatch.main(args);
    }
}