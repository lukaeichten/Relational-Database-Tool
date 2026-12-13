package io.github.lukaeichten.rdml.ide.diagram.conceptual;

import com.google.inject.Injector;
import io.github.lukaeichten.rdml.ide.RdmlIdeSetup;
import io.github.lukaeichten.rdml.rdml.Model;
import org.eclipse.emf.ecore.EcoreFactory;
import org.eclipse.emf.ecore.resource.Resource;
import org.eclipse.emf.common.util.URI;
import org.eclipse.emf.ecore.resource.impl.ResourceSetImpl;
import org.eclipse.lsp4j.Position;
import org.eclipse.lsp4j.Range;
import org.eclipse.sprotty.IDiagramState;
import org.eclipse.sprotty.LayoutContainer;
import org.eclipse.sprotty.Point;
import org.eclipse.sprotty.SGraph;
import org.eclipse.sprotty.SLabel;
import org.eclipse.sprotty.SModelElement;
import org.eclipse.sprotty.SModelRoot;
import org.eclipse.sprotty.SNode;
import org.eclipse.sprotty.util.IdCache;
import org.eclipse.sprotty.xtext.IDiagramGenerator;
import org.eclipse.sprotty.xtext.tracing.XtextTrace;
import org.eclipse.xtext.testing.util.ParseHelper;
import org.eclipse.xtext.util.CancelIndicator;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Unit tests of {@link ConceptualDiagramGenerator}.
 *
 * <p>The generator is taken from the real IDE injector ({@link RdmlIdeSetup}), so tracing uses
 * Sprotty's {@code XtextTraceProvider}; the input is parsed with the real (placeholder) grammar.
 * Only the features the generator supports today are covered: one node with a name label per
 * entity and relationship type, IDs, types, row positions and tracing. No edges, no layout.
 */
class ConceptualDiagramGeneratorTest {

    private static Injector injector;

    @BeforeAll
    static void createInjector() {
        injector = new RdmlIdeSetup().createInjectorAndDoEMFRegistration();
    }

    // ---- helpers ------------------------------------------------------------------------------

    /** Minimal diagram state: the conceptual generator reads nothing from it. */
    private record StubDiagramState() implements IDiagramState {
        @Override public Map<String, String> getOptions() { return Map.of(); }
        @Override public String getClientId() { return "test-client"; }
        @Override public SModelRoot getCurrentModel() { return null; }
        @Override public Set<String> getExpandedElements() { return Set.of(); }
        @Override public Set<String> getSelectedElements() { return Set.of(); }
    }

    private static SGraph generate(Resource resource) {
        IDiagramGenerator.Context context = new IDiagramGenerator.Context(
                resource, new StubDiagramState(), new IdCache<>(), null, CancelIndicator.NullImpl);
        SModelRoot root = injector.getInstance(ConceptualDiagramGenerator.class).generate(context);
        return assertInstanceOf(SGraph.class, root);
    }

    private static SGraph generate(String rdml) throws Exception {
        @SuppressWarnings("unchecked")
        ParseHelper<Model> parseHelper = injector.getInstance(ParseHelper.class);
        Model model = parseHelper.parse(rdml);
        assertNotNull(model, "the snippet should parse to a model");
        return generate(model.eResource());
    }

    private static SNode node(SGraph graph, int index) {
        return assertInstanceOf(SNode.class, graph.getChildren().get(index));
    }

    private static SLabel nameLabel(SNode node) {
        assertEquals(1, node.getChildren().size(), "a node has exactly one child, its name label");
        return assertInstanceOf(SLabel.class, node.getChildren().getFirst());
    }

    private static List<String> ids(SGraph graph) {
        return graph.getChildren().stream().map(SModelElement::getId).toList();
    }

    private static Range range(int startLine, int startChar, int endLine, int endChar) {
        return new Range(new Position(startLine, startChar), new Position(endLine, endChar));
    }

    // ---- graph root ---------------------------------------------------------------------------

    @Test
    void emptyResourceYieldsEmptyGraph() {
        Resource resource = new ResourceSetImpl().createResource(URI.createURI("empty.rdml"));

        SGraph graph = generate(resource);

        assertAll(
                () -> assertEquals("graph", graph.getType()),
                () -> assertEquals("graph", graph.getId()),
                () -> assertTrue(graph.getChildren().isEmpty()));
    }

    @Test
    void resourceWithForeignRootYieldsEmptyGraph() {
        Resource resource = new ResourceSetImpl().createResource(URI.createURI("foreign.rdml"));
        resource.getContents().add(EcoreFactory.eINSTANCE.createEObject());

        assertTrue(generate(resource).getChildren().isEmpty());
    }

    @Test
    void modelWithOnlySettingsYieldsEmptyGraph() throws Exception {
        SGraph graph = generate("""
                #settings {
                    dialect = "postgresql";
                }
                """);

        assertEquals("graph", graph.getType());
        assertTrue(graph.getChildren().isEmpty());
    }

    // ---- nodes and labels ---------------------------------------------------------------------

    @Test
    void entityBecomesEntityNodeWithUnquotedNameLabel() throws Exception {
        SGraph graph = generate("entity 'Employee' { attribute 'name'; }");

        assertEquals(1, graph.getChildren().size());
        SNode node = node(graph, 0);
        SLabel label = nameLabel(node);
        assertAll(
                () -> assertEquals("node:entity", node.getType()),
                () -> assertEquals("entity_Employee", node.getId()),
                () -> assertEquals(LayoutContainer.LayoutKind.vbox.name(), node.getLayout()),
                () -> assertEquals("label:entity-name", label.getType()),
                () -> assertEquals("entity_Employee.name", label.getId()),
                () -> assertEquals("Employee", label.getText()));
    }

    @Test
    void relationshipBecomesRelationshipNodeWithUnquotedNameLabel() throws Exception {
        SGraph graph = generate("""
                entity 'Employee' {}
                relationship 'Supervision' {
                    'Employee' 0:1 'is supervised by';
                    'Employee' 0:N 'supervises';
                }
                """);

        SNode node = node(graph, 1);
        SLabel label = nameLabel(node);
        assertAll(
                () -> assertEquals("node:relationship", node.getType()),
                () -> assertEquals("relationship_Supervision", node.getId()),
                () -> assertEquals("label:relationship-name", label.getType()),
                () -> assertEquals("relationship_Supervision.name", label.getId()),
                () -> assertEquals("Supervision", label.getText()));
    }

    @Test
    void attributesAndParticipantsDoNotBecomeElements() throws Exception {
        SGraph graph = generate("""
                entity 'A' { attribute 'x'; attribute 'y'; }
                entity 'B' {}
                relationship 'R' { 'A' 1:1; 'B' 0:N; }
                """);

        assertEquals(List.of("entity_A", "entity_B", "relationship_R"), ids(graph));
        graph.getChildren().forEach(child -> assertEquals(1, child.getChildren().size()));
    }

    @Test
    void nodesFollowDeclarationOrderInOneRow() throws Exception {
        SGraph graph = generate("""
                entity 'B' {}
                relationship 'R' { 'B' 1:1; }
                entity 'A' {}
                """);

        assertEquals(List.of("entity_B", "relationship_R", "entity_A"), ids(graph));
        assertAll(
                () -> assertEquals(new Point(0, 0), node(graph, 0).getPosition()),
                () -> assertEquals(new Point(200, 0), node(graph, 1).getPosition()),
                () -> assertEquals(new Point(400, 0), node(graph, 2).getPosition()));
    }

    @Test
    void settingsBetweenDeclarationsDoNotShiftPositions() throws Exception {
        SGraph graph = generate("""
                entity 'A' {}
                #settings { case = "pascal"; }
                entity 'B' {}
                """);

        assertEquals(new Point(200, 0), node(graph, 1).getPosition());
    }

    // ---- IDs ----------------------------------------------------------------------------------

    @Test
    void labelKeepsNameVerbatimWhileIdIsSanitised() throws Exception {
        SGraph graph = generate("entity 'date of birth (d.o.b.)' {}");

        SNode node = node(graph, 0);
        assertEquals("entity_date_of_birth__d_o_b__", node.getId());
        assertEquals("date of birth (d.o.b.)", nameLabel(node).getText());
    }

    @Test
    void entityAndRelationshipWithSameNameGetDistinctIds() throws Exception {
        SGraph graph = generate("""
                entity 'Works' {}
                relationship 'Works' { 'Works' 1:1; }
                """);

        assertEquals(List.of("entity_Works", "relationship_Works"), ids(graph));
    }

    @Test
    void namesThatSanitiseToTheSameIdGetUniqueIds() throws Exception {
        SGraph graph = generate("""
                entity 'First Entity' {}
                entity 'First_Entity' {}
                """);

        String first = node(graph, 0).getId();
        String second = node(graph, 1).getId();
        assertAll(
                () -> assertEquals("entity_First_Entity", first),
                () -> assertNotEquals(first, second),
                () -> assertNotEquals(nameLabel(node(graph, 0)).getId(), nameLabel(node(graph, 1)).getId()));
    }

    @Test
    void allIdsInTheGraphAreUnique() throws Exception {
        // 'A' with label "entity_A.name" must not clash with an entity named 'A.name' (sanitised
        // to entity_A_name), and duplicate names must not produce duplicate IDs either
        SGraph graph = generate("""
                entity 'A' {}
                entity 'A' {}
                entity 'A.name' {}
                entity 'A_name' {}
                """);

        List<String> allIds = graph.getChildren().stream()
                .flatMap(child -> Stream.concat(
                        Stream.of(child.getId()),
                        child.getChildren().stream().map(SModelElement::getId)))
                .toList();
        assertEquals(allIds.size(), Set.copyOf(allIds).size(), () -> "duplicate IDs in " + allIds);
    }

    @Test
    void sameModelGeneratesSameIds() throws Exception {
        String rdml = """
                entity 'Employee' {}
                relationship 'Supervision' { 'Employee' 0:1; 'Employee' 0:N; }
                """;

        assertEquals(ids(generate(rdml)), ids(generate(rdml)));
    }

    // ---- tracing ------------------------------------------------------------------------------

    @Test
    void nodeIsTracedToWholeDeclaration() throws Exception {
        SGraph graph = generate("""
                entity 'Employee' {
                    attribute 'name';
                }
                """);

        String trace = node(graph, 0).getTrace();
        assertNotNull(trace);
        XtextTrace parsed = new XtextTrace(trace);
        assertAll(
                () -> assertTrue(parsed.getElementURI().toString().endsWith(".rdml#//@declarations.0"),
                        () -> "unexpected element URI " + parsed.getElementURI()),
                () -> assertEquals(range(0, 0, 2, 1), parsed.getRange()));
    }

    @Test
    void labelIsTracedToTheNameOnly() throws Exception {
        SGraph graph = generate("""
                entity 'A' {}
                relationship 'Supervision' { 'A' 1:1; }
                """);

        String trace = nameLabel(node(graph, 1)).getTrace();
        assertNotNull(trace);
        // 'Supervision' including its quotes: line 1, characters 13 to 26
        assertEquals(range(1, 13, 1, 26), new XtextTrace(trace).getRange());
    }

    // ---- incomplete input (the editor regenerates the diagram while the user types) -----------

    @Test
    void declarationWithoutNameDoesNotBreakTheDiagram() throws Exception {
        @SuppressWarnings("unchecked")
        ParseHelper<Model> parseHelper = injector.getInstance(ParseHelper.class);
        Model model = parseHelper.parse("""
                entity 'A' {}
                entity {}
                entity 'B' {}
                """);
        assertTrue(model.eResource().getErrors().size() > 0, "the snippet should have a syntax error");

        SGraph graph = generate(model.eResource());

        assertTrue(ids(graph).containsAll(List.of("entity_A", "entity_B")), () -> "got " + ids(graph));
    }

    @Test
    void unterminatedDeclarationDoesNotBreakTheDiagram() throws Exception {
        @SuppressWarnings("unchecked")
        ParseHelper<Model> parseHelper = injector.getInstance(ParseHelper.class);
        Model model = parseHelper.parse("""
                entity 'A' {}
                relationship 'R' { 'A' 1:
                """);
        assertTrue(model.eResource().getErrors().size() > 0, "the snippet should have a syntax error");

        SGraph graph = generate(model.eResource());

        assertTrue(ids(graph).contains("entity_A"), () -> "got " + ids(graph));
    }
}
