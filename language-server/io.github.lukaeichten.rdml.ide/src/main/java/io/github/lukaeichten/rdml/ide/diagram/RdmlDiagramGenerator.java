package io.github.lukaeichten.rdml.ide.diagram;

import java.util.ArrayList;
import org.eclipse.sprotty.SGraph;
import org.eclipse.sprotty.SModelRoot;
import org.eclipse.sprotty.xtext.IDiagramGenerator;

/**
 * PLACEHOLDER: turns an RDML model into a Sprotty diagram
 *
 * <p>It exists because Guice checks every binding when the language server starts: without an
 * {@link IDiagramGenerator} binding the whole server, not only the diagram, fails to start.
 * Replace the body of {@link #generate(Context)} with the real mapping. To support several views,
 * choose the mapping from the diagram type of the requesting server (see {@link RdmlDiagramTypes}).
 */
// TODO: currently always an empty graph
public class RdmlDiagramGenerator implements IDiagramGenerator {

	/**
	 * Sprotty model type of the diagram root; the webview must register a view for it.
	 */
	private static final String GRAPH_TYPE = "graph";

	/**
	 * Generates the diagram for the RDML file in {@code context}.
	 *
	 * @param context the parsed resource, the diagram state and helpers for IDs, tracing and issues
	 * @return an empty graph
	 */
	// TODO: update later when RDML spec advances
	@Override
	public SModelRoot generate(Context context) {
		SGraph graph = new SGraph();
		graph.setType(GRAPH_TYPE);
		graph.setId(GRAPH_TYPE);
		graph.setChildren(new ArrayList<>());
		return graph;
	}
}
