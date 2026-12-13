package io.github.lukaeichten.rdml.ide.diagram;

import org.eclipse.sprotty.xtext.DiagramServerFactory;

import java.util.List;

/**
 * Creates a diagram server for each diagram the client opens.
 *
 * <p>The inherited {@link DiagramServerFactory#createDiagramServer(String, String)} already passes
 * the client ID and the diagram type to the new server; this class only declares which diagram
 * types exist.
 */
public class RdmlDiagramServerFactory extends DiagramServerFactory {

    /**
     * Returns the diagram types this server can create.
     *
     * @return the diagram types from {@link RdmlDiagramType#ALL}
     */
    @Override
    public List<String> getDiagramTypes() {
        return RdmlDiagramType.ALL.stream()
                .map(RdmlDiagramType::getType)
                .toList();
    }
}
