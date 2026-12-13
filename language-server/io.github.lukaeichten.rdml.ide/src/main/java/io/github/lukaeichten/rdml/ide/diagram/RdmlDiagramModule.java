package io.github.lukaeichten.rdml.ide.diagram;

import org.eclipse.sprotty.xtext.DefaultDiagramModule;
import org.eclipse.sprotty.xtext.IDiagramGenerator;
import org.eclipse.sprotty.xtext.IDiagramServerFactory;

/**
 * Guice bindings for the Sprotty diagram server.
 *
 * <p>{@link DefaultDiagramModule} binds the diagram server, popups, listeners and tracing;
 * override its {@code bind...} methods here to replace them. The layout engine defaults to no
 * layout ({@code ILayoutEngine.NullImpl}).
 *
 * <p>Sprotty injects a single {@link IDiagramGenerator} into every diagram server, whatever its
 * diagram type; one mapping per view is chosen inside the generator.
 */
public class RdmlDiagramModule extends DefaultDiagramModule {

    /**
     * Binds the factory that creates one diagram server per opened diagram.
     *
     * @return {@link RdmlDiagramServerFactory}
     */
    @Override
    public Class<? extends IDiagramServerFactory> bindIDiagramServerFactory() {
        return RdmlDiagramServerFactory.class;
    }

    /**
     * Binds the generator that turns the parsed RDML model into a Sprotty graph. Not declared by
     * {@link DefaultDiagramModule}, but required: the server does not start without it.
     *
     * @return {@link RdmlDiagramGenerator}
     */
    public Class<? extends IDiagramGenerator> bindIDiagramGenerator() {
        return RdmlDiagramGenerator.class;
    }
}
