package io.github.lukaeichten.rdml.ide.launch;

import org.eclipse.elk.alg.layered.options.LayeredMetaDataProvider;
import org.eclipse.sprotty.layout.ElkLayoutEngine;
import org.eclipse.sprotty.xtext.launch.DiagramLanguageServerSetup;

/**
 * Process-wide setup of the RDML language server, shared by both launchers.
 *
 * <p>The RDML language itself is not registered here: Xtext finds it through
 * {@code META-INF/services/org.eclipse.xtext.ISetup}, which the generator creates for
 * {@code RdmlIdeSetup}. The inherited defaults combine Xtext's {@code ServerModule} with Sprotty's
 * {@code DiagramServerModule} and register Sprotty's JSON adapters for actions.
 */
public class RdmlLanguageServerSetup extends DiagramLanguageServerSetup {

    /** Registers the ELK layered algorithm, used for automatic diagram layout. */
    @Override
    public void setupLanguages() {
        ElkLayoutEngine.initialize(new LayeredMetaDataProvider());
    }
}
