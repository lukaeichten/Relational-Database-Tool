package io.github.lukaeichten.rdml.ide.launch;

import org.eclipse.sprotty.xtext.launch.DiagramLanguageServerSetup;
import org.eclipse.sprotty.xtext.launch.DiagramServerLauncher;

/**
 * Entry point of the language server as started by the VS Code extension: LSP over stdin/stdout.
 *
 * <p>Recognised arguments (from {@link DiagramServerLauncher}): {@code -trace} logs the LSP
 * messages, {@code -log} writes standard output and error to a log file, {@code -noValidate}
 * turns off message validation.
 */
public class RdmlServerLauncher extends DiagramServerLauncher {

    /**
     * Starts the language server on stdin/stdout.
     *
     * @param args launcher arguments, see the class comment
     */
    public static void main(String[] args) {
        new RdmlServerLauncher().run(args);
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
