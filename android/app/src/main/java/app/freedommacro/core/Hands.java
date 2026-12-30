package app.freedommacro.core;

import java.io.IOException;

import app.freedommacro.input.Key;

/** Lo que la macro puede hacer. En Android lo cumple el ayudante root; en las pruebas, un juego simulado. */
public interface Hands {
    /** @throws Away al pulsar, si Roblox no está en primer plano. */
    void key(Key key, boolean down) throws IOException;
    void click(boolean down) throws IOException;
    void releaseAll() throws IOException;
    /** Cierra Roblox si hace falta y entra en Bee Swarm. */
    void join(String link) throws IOException;
}
