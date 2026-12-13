package io.github.lukaeichten.rdml.ide.diagram;

import java.util.List;

/**
 * The Sprotty diagram types the server provides, one per view of an RDML file.
 *
 * <p>The client (VS Code extension) names one of these when it opens a diagram, so the same
 * strings must be used there.
 */
public enum RdmlDiagramType {

    /**
     * The conceptual view: the ER diagram in INFO0009 notation.
     */
    CONCEPTUAL("rdml-conceptual");

    /**
     * All diagram types, in the order they are offered to the client.
     */
    public static final List<RdmlDiagramType> ALL = List.of(CONCEPTUAL);

    private final String type;

    RdmlDiagramType(String type) {
        this.type = type;
    }

    /**
     * Returns the diagram type string the client sends when it opens a diagram.
     *
     * @return the diagram type, e.g. {@code rdml-conceptual}
     */
    public String getType() {
        return type;
    }

    @Override
    public String toString() {
        return type;
    }
}
