package io.github.lukaeichten.rdml.ide.diagram;

import java.util.List;

/**
 * The Sprotty diagram types the server provides, one per view of an RDML file.
 *
 * <p>The client (VS Code extension) names one of these when it opens a diagram, so the same
 * strings must be used there.
 */
public final class RdmlDiagramTypes {

	/** The conceptual view: the ER diagram in INFO0009 notation. */
	public static final String CONCEPTUAL = "rdml-conceptual";

	/** All diagram types, in the order they are offered to the client. */
	public static final List<String> ALL = List.of(CONCEPTUAL);

	private RdmlDiagramTypes() {
	}
}
