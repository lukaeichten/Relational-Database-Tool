package io.github.lukaeichten.rdml.ide.diagram;

import com.google.inject.Inject;
import io.github.lukaeichten.rdml.ide.diagram.conceptual.ConceptualDiagramGenerator;
import org.eclipse.sprotty.DiagramOptions;
import org.eclipse.sprotty.SModelRoot;
import org.eclipse.sprotty.xtext.IDiagramGenerator;

import java.util.Map;

/**
 * Chooses the generator for the diagram type the client requested and delegates to it.
 *
 * <p>Sprotty injects a single {@link IDiagramGenerator} into every diagram server, whatever its
 * diagram type, so the choice of view has to happen here. Each view has its own generator class;
 * to add a view, add its type to {@link RdmlDiagramType} and its generator to the map below.
 */
public class RdmlDiagramGenerator implements IDiagramGenerator {

    private final Map<String, IDiagramGenerator> generatorsByDiagramType;

    /**
     * Creates the dispatcher with one generator per diagram type.
     *
     * @param conceptual generator for {@link RdmlDiagramType#CONCEPTUAL}
     */
    @Inject
    public RdmlDiagramGenerator(ConceptualDiagramGenerator conceptual) {
        generatorsByDiagramType = Map.of(RdmlDiagramType.CONCEPTUAL.getType(), conceptual);
    }

    /**
     * Generates the diagram for the diagram type in the client's request options.
     *
     * @param context the parsed resource, the diagram state and helpers for IDs, tracing and issues
     * @return the root of the generated diagram
     * @throws IllegalArgumentException if the diagram type is missing or unknown
     */
    @Override
    public SModelRoot generate(Context context) {
        String diagramType = context.getState().getOptions().get(DiagramOptions.OPTION_DIAGRAM_TYPE);
        IDiagramGenerator generator = generatorsByDiagramType.get(diagramType);
        if (generator == null) {
            // the client sends the diagram type with every model request, so this is a client bug
            throw new IllegalArgumentException("Unknown diagram type: " + diagramType);
        }
        return generator.generate(context);
    }
}
