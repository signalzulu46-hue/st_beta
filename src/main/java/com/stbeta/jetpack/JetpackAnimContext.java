package com.stbeta.jetpack;

// Istemci: jetpack modeli cizilirken hangi oyuncu icin cizildigini animasyona bildirir
public final class JetpackAnimContext {

    public static boolean flying = false;
    public static int playerId = -1;

    private JetpackAnimContext() {
    }

    public static void reset() {
        flying = false;
        playerId = -1;
    }
}
