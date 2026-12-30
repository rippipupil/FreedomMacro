package app.freedommacro.core;

import java.io.IOException;

/** Se ha rechazado una pulsación porque Roblox no está en primer plano: habría ido a parar a otra app. */
public final class Away extends IOException {
    public Away() { super("Roblox no está en primer plano"); }
}
