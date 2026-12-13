package io.github.lukaeichten.rdml.ide.diagram.conceptual;

/**
 * Sprotty element types of the conceptual (ER) view.
 *
 * <p>The webview registers one view per type, so these strings must match the client.
 */
public enum ConceptualModelType {

    /**
     * Root of the diagram.
     */
    GRAPH("graph"),

    /**
     * An entity type, drawn as a rectangle.
     */
    ENTITY("node:entity"),

    /**
     * The name of an entity type.
     */
    ENTITY_NAME("label:entity-name"),

    /**
     * A Relationship type, drawn as a diamond.
     */
    RELATIONSHIP("node:relationship"),

    /**
     * The name of a relationship type.
     */
    RELATIONSHIP_NAME("label:relationship-name");

    private final String type;

    ConceptualModelType(String type) {
        this.type = type;
    }

    /**
     * Returns the Sprotty type string sent to the client.
     *
     * @return the model type, e.g. {@code node:entity}
     */
    public String getType() {
        return type;
    }

    @Override
    public String toString() {
        return type;
    }
}
