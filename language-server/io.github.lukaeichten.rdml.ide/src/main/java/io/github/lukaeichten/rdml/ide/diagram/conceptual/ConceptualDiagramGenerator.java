package io.github.lukaeichten.rdml.ide.diagram.conceptual;

import com.google.inject.Inject;
import io.github.lukaeichten.rdml.ide.diagram.IdProposals;
import io.github.lukaeichten.rdml.rdml.Declaration;
import io.github.lukaeichten.rdml.rdml.Entity;
import io.github.lukaeichten.rdml.rdml.Model;
import io.github.lukaeichten.rdml.rdml.RdmlPackage;
import io.github.lukaeichten.rdml.rdml.Relationship;
import org.eclipse.emf.ecore.EObject;
import org.eclipse.sprotty.LayoutContainer;
import org.eclipse.sprotty.Point;
import org.eclipse.sprotty.SGraph;
import org.eclipse.sprotty.SLabel;
import org.eclipse.sprotty.SModelRoot;
import org.eclipse.sprotty.SNode;
import org.eclipse.sprotty.xtext.IDiagramGenerator;
import org.eclipse.sprotty.xtext.tracing.ITraceProvider;

import java.util.ArrayList;
import java.util.List;

/**
 * Generates the conceptual (ER) view: one node with a name label per entity type and per
 * relationship type.
 */
public class ConceptualDiagramGenerator implements IDiagramGenerator {

    /** Horizontal distance between nodes until a layout engine positions them. */
    // TODO: remove once ELK is bound in RdmlDiagramModule
    private static final double NODE_SPACING = 200;

    private final ITraceProvider traceProvider;

    /**
     * Creates the generator.
     *
     * @param traceProvider links diagram elements to their source in the RDML file
     */
    @Inject
    public ConceptualDiagramGenerator(ITraceProvider traceProvider) {
        this.traceProvider = traceProvider;
    }

    private static SGraph createGraph() {
        SGraph graph = new SGraph();
        graph.setType(ConceptualModelType.GRAPH.getType());
        graph.setId(ConceptualModelType.GRAPH.getType());
        graph.setChildren(new ArrayList<>());
        return graph;
    }

    /**
     * Strips the quotes the placeholder grammar keeps in IDENTIFIER values ({@code 'Employee'}).
     */
    // TODO: remove when the real grammar strips quotes with a value converter
    private static String unquote(String identifier) {
        return identifier.substring(1, identifier.length() - 1);
    }

    private SLabel createNameLabel(Declaration declaration, ConceptualNodeKind kind, String name, String nodeId, Context context) {
        SLabel label = new SLabel();
        label.setType(kind.getLabel().getType());
        label.setId(context.getIdCache().uniqueId(nodeId + ".name"));
        label.setText(name);
        return traceProvider.trace(label, declaration, RdmlPackage.Literals.DECLARATION__NAME, -1);
    }

    private SNode createNode(Declaration declaration, ConceptualNodeKind kind, int index, Context context) {
        String name = unquote(declaration.getName());
        SNode node = new SNode();
        node.setType(kind.getNode().getType());
        String nodeId = context.getIdCache().uniqueId(declaration, IdProposals.of(kind.getIdPrefix(), name));
        node.setId(nodeId);
        node.setLayout(LayoutContainer.LayoutKind.vbox); // the client sizes the node around its label
        node.setPosition(computePosition(index));
        node.setChildren(List.of(createNameLabel(declaration, kind, name, nodeId, context)));
        return traceProvider.trace(node, declaration);
    }

    // TODO: remove once ELK is bound in RdmlDiagramModule; until then nodes are placed in one row
    private static Point computePosition(int index) {
        return new Point(index * NODE_SPACING, 0);
    }

    private SNode createEntityNode(Entity entity, int index, Context context) {
        return createNode(entity, ConceptualNodeKind.ENTITY, index, context);
    }

    private SNode createRelationshipNode(Relationship relationship, int index, Context context) {
        return createNode(relationship, ConceptualNodeKind.RELATIONSHIP, index, context);
    }

    /**
     * Generates the ER diagram for the RDML file in {@code context}.
     *
     * @param context the parsed resource, the diagram state and helpers for IDs, tracing and issues
     * @return a graph with one node per named entity or relationship (declarations whose name is
     * missing because of a syntax error are skipped); empty if the file has no model
     */
    @Override
    public SModelRoot generate(Context context) {
        SGraph graph = createGraph();
        List<EObject> contents = context.getResource().getContents();
        if (contents.isEmpty() || !(contents.getFirst() instanceof Model model)) {
            return graph; // empty file; Xtext already reports parse errors in the editor
        }
        int index = 0;
        for (Declaration declaration : model.getDeclarations()) {
            if (declaration.getName() == null) {
                continue; // syntax error recovered by Xtext, which already reports it in the editor
            }
            SNode node = switch (declaration) {
                case Entity entity -> createEntityNode(entity, index++, context);
                case Relationship relationship -> createRelationshipNode(relationship, index++, context);
                default -> throw new IllegalStateException("Unexpected declaration: " + declaration.eClass().getName());
            };
            graph.getChildren().add(node);
        }
        return graph;
    }
}
