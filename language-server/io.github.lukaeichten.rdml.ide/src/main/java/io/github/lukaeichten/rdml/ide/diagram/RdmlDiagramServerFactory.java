package io.github.lukaeichten.rdml.ide.diagram;

import java.util.List;
import org.eclipse.sprotty.xtext.DiagramServerFactory;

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
	 * @return the diagram types from {@link RdmlDiagramTypes#ALL}
	 */
	@Override
	public List<String> getDiagramTypes() {
		return RdmlDiagramTypes.ALL;
	}
}
