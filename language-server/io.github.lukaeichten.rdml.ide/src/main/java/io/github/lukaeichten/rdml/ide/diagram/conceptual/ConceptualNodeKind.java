package io.github.lukaeichten.rdml.ide.diagram.conceptual;

/**
 * The kinds of node in the conceptual (ER) view, each with the Sprotty types of the node and of
 * its name label and the prefix of its ID.
 *
 * <p>Keeping the node and label types together prevents a node from getting a label of another
 * kind.
 */
public enum ConceptualNodeKind {

    /** An entity type: a rectangle with the entity's name. */
    ENTITY(ConceptualModelType.ENTITY, ConceptualModelType.ENTITY_NAME, "entity"),

    /** A relationship type: a diamond with the relationship's name. */
    RELATIONSHIP(ConceptualModelType.RELATIONSHIP, ConceptualModelType.RELATIONSHIP_NAME, "relationship");

    private final ConceptualModelType node;
    private final ConceptualModelType label;
    private final String idPrefix;

    ConceptualNodeKind(ConceptualModelType node, ConceptualModelType label, String idPrefix) {
        this.node = node;
        this.label = label;
        this.idPrefix = idPrefix;
    }

    /**
     * Returns the Sprotty type of the node.
     *
     * @return the node's model type
     */
    public ConceptualModelType getNode() {
        return node;
    }

    /**
     * Returns the Sprotty type of the node's name label.
     *
     * @return the label's model type
     */
    public ConceptualModelType getLabel() {
        return label;
    }

    /**
     * Returns the prefix of the node's ID proposal, e.g. {@code entity} in {@code entity_Employee}.
     *
     * @return the ID prefix
     */
    public String getIdPrefix() {
        return idPrefix;
    }
}
