package io.github.lukaeichten.rdml.ide.launch;

import org.eclipse.sprotty.xtext.launch.DiagramLanguageServerSetup;
import org.eclipse.sprotty.xtext.launch.DiagramServerSocketLauncher;

/**
 * Development entry point: runs the language server on a TCP socket so it can be started under a
 * Java debugger and the extension connects to it, instead of the extension starting it.
 *
 * <p>Listens on {@link DiagramServerSocketLauncher#DEFAULT_PORT} (5008) unless the arguments
 * {@code --port <n>} are given. Sprotty binds to all network interfaces ({@code 0.0.0.0}), so use
 * it on a trusted machine only. Run it with {@code ./gradlew runSocketServer}.
 */
public class RdmlSocketServerLauncher extends DiagramServerSocketLauncher {

    /**
     * Starts the language server on a TCP socket.
     *
     * @param args optional {@code --port <n>}
     */
    public static void main(String[] args) {
        new RdmlSocketServerLauncher().run(args);
    }

    /**
     * Creates the setup shared by all launchers.
     *
     * @return a new {@link RdmlLanguageServerSetup}
     */
    @Override
    public DiagramLanguageServerSetup createSetup() {
        return new RdmlLanguageServerSetup();
    }
}
