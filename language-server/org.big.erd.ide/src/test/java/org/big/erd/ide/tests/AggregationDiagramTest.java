package org.big.erd.ide.tests;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

import java.io.ByteArrayInputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import org.big.erd.ide.EntityRelationshipIdeSetup;
import org.big.erd.ide.diagram.AggregationNode;
import org.big.erd.ide.diagram.DiagramTypes;
import org.big.erd.ide.diagram.ERDiagramGenerator;
import org.big.erd.ide.diagram.ERDiagramLayoutEngine;
import org.big.erd.ide.diagram.ERModel;
import org.big.erd.ide.diagram.EntityNode;
import org.big.erd.ide.diagram.NotationEdge;
import org.big.erd.ide.diagram.RelationshipNode;
import org.eclipse.elk.alg.layered.options.LayeredMetaDataProvider;
import org.eclipse.emf.common.util.URI;
import org.eclipse.emf.ecore.EObject;
import org.eclipse.emf.ecore.resource.Resource;
import org.eclipse.sprotty.Dimension;
import org.eclipse.sprotty.IDiagramState;
import org.eclipse.sprotty.Point;
import org.eclipse.sprotty.SModelElement;
import org.eclipse.sprotty.SModelRoot;
import org.eclipse.sprotty.SNode;
import org.eclipse.sprotty.layout.ElkLayoutEngine;
import org.eclipse.sprotty.util.IdCache;
import org.eclipse.sprotty.xtext.IDiagramGenerator;
import org.eclipse.sprotty.xtext.ls.IssueProvider;
import org.eclipse.xtext.resource.XtextResourceSet;
import org.eclipse.xtext.util.CancelIndicator;
import org.junit.BeforeClass;
import org.junit.Test;

import com.google.inject.Injector;

/**
 * Generates and lays out the diagram of a model with an aggregation, as the language server does.
 * The client computes the node sizes; here they are set to fixed values.
 */
public class AggregationDiagramTest {

	private static final String MODEL = "erdiagram Inscriptions\n"
			+ "%s\n"
			+ "entity Etudiant { id: int key }\n"
			+ "entity Programme { code: varchar(10) key }\n"
			+ "entity Cours { sigle: varchar(10) key }\n"
			+ "relationship Inscrit_A { Etudiant[0..N | \"etudiant\"] -> Programme[0..N | \"inscription\"] }\n"
			+ "aggregation Inscription { Inscrit_A }\n"
			+ "relationship Contient { Inscription[0..N | \"inscription\"] -> Cours[1..N | \"cours\"] }\n";

	private static Injector injector;

	@BeforeClass
	public static void setup() {
		injector = new EntityRelationshipIdeSetup().createInjectorAndDoEMFRegistration();
		ElkLayoutEngine.initialize(new LayeredMetaDataProvider());
	}

	private ERModel generate(String notation) throws Exception {
		XtextResourceSet resourceSet = injector.getInstance(XtextResourceSet.class);
		Resource resource = resourceSet.createResource(URI.createURI("test.erd"));
		resource.load(new ByteArrayInputStream(String.format(MODEL, notation).getBytes(StandardCharsets.UTF_8)), Collections.emptyMap());
		assertTrue(resource.getErrors().toString(), resource.getErrors().isEmpty());

		ERDiagramGenerator generator = injector.getInstance(ERDiagramGenerator.class);
		IDiagramGenerator.Context context = new IDiagramGenerator.Context(resource, new TestState(), new IdCache<EObject>(),
				new IssueProvider(new ArrayList<>()), CancelIndicator.NullImpl);
		return (ERModel) generator.generate(context);
	}

	/** Sets the sizes that the client would compute, then runs the server layout. */
	private void layout(ERModel model) {
		for (SModelElement element : all(model)) {
			if (element instanceof EntityNode) {
				((SNode) element).setSize(new Dimension(120, 60));
			} else if (element instanceof RelationshipNode) {
				((SNode) element).setSize(new Dimension(100, 60));
			}
		}
		injector.getInstance(ERDiagramLayoutEngine.class).layout(model, null);
	}

	private static List<SModelElement> all(SModelElement parent) {
		List<SModelElement> result = new ArrayList<>();
		if (parent.getChildren() != null) {
			for (SModelElement child : parent.getChildren()) {
				result.add(child);
				result.addAll(all(child));
			}
		}
		return result;
	}

	private static <T> List<T> childrenOfType(SModelElement parent, Class<T> type) {
		List<T> result = new ArrayList<>();
		for (SModelElement child : parent.getChildren()) {
			if (type.isInstance(child)) {
				result.add(type.cast(child));
			}
		}
		return result;
	}

	private static Set<String> ids(List<? extends SModelElement> elements) {
		Set<String> result = new HashSet<>();
		for (SModelElement element : elements) {
			result.add(element.getId());
		}
		return result;
	}

	@Test
	public void aggregationBoxContainsItsRelationshipAndEntities() throws Exception {
		ERModel model = generate("");
		List<AggregationNode> aggregations = childrenOfType(model, AggregationNode.class);
		assertEquals(1, aggregations.size());
		AggregationNode box = aggregations.get(0);
		assertEquals("Inscription", box.getName());
		assertEquals(DiagramTypes.NODE_AGGREGATION, box.getType());

		assertEquals(Set.of("Etudiant", "Programme"), ids(childrenOfType(box, EntityNode.class)));
		assertEquals(Set.of("Inscrit_A"), ids(childrenOfType(box, RelationshipNode.class)));
		List<NotationEdge> innerEdges = childrenOfType(box, NotationEdge.class);
		assertEquals(2, innerEdges.size());
		for (NotationEdge edge : innerEdges) {
			assertEquals(DiagramTypes.ROUTER_MANHATTAN, edge.getRouterKind());
		}

		assertEquals(Set.of("Cours"), ids(childrenOfType(model, EntityNode.class)));
		assertEquals(Set.of("Contient"), ids(childrenOfType(model, RelationshipNode.class)));

		Map<String, NotationEdge> rootEdges = new HashMap<>();
		for (NotationEdge edge : childrenOfType(model, NotationEdge.class)) {
			rootEdges.put(edge.getSourceId(), edge);
		}
		NotationEdge toBox = rootEdges.get(box.getId());
		assertNotNull("edge from the aggregation box to its relationship", toBox);
		assertEquals("Contient", toBox.getTargetId());
		assertEquals(DiagramTypes.ROUTER_MANHATTAN, toBox.getRouterKind());
		assertEquals(DiagramTypes.ROUTER_LIBAVOID, rootEdges.get("Contient").getRouterKind());
	}

	@Test
	public void layoutPutsNodesInsideTheBox() throws Exception {
		ERModel model = generate("");
		layout(model);
		AggregationNode box = childrenOfType(model, AggregationNode.class).get(0);
		Dimension size = box.getSize();
		assertNotNull(size);
		for (SNode child : childrenOfType(box, SNode.class)) {
			Point p = child.getPosition();
			Dimension s = child.getSize();
			assertTrue(child.getId() + " below the title", p.getY() >= 35);
			assertTrue(child.getId() + " inside horizontally", p.getX() >= 0 && p.getX() + s.getWidth() <= size.getWidth());
			assertTrue(child.getId() + " inside vertically", p.getY() + s.getHeight() <= size.getHeight());
		}
		// top-level nodes do not overlap the box
		Point boxPos = box.getPosition();
		for (SNode node : childrenOfType(model, SNode.class)) {
			if (node != box) {
				Point p = node.getPosition();
				Dimension s = node.getSize();
				boolean overlaps = p.getX() < boxPos.getX() + size.getWidth() && boxPos.getX() < p.getX() + s.getWidth()
						&& p.getY() < boxPos.getY() + size.getHeight() && boxPos.getY() < p.getY() + s.getHeight();
				assertFalse(node.getId() + " overlaps the aggregation box", overlaps);
			}
		}
		// the edge to the box keeps only its inner bend points
		for (NotationEdge edge : childrenOfType(model, NotationEdge.class)) {
			if (edge.getSourceId().equals(box.getId())) {
				assertNotNull(edge.getRoutingPoints());
			}
		}
	}

	@Test
	public void umlNotationHidesAggregation() throws Exception {
		ERModel model = generate("notation=uml");
		assertTrue(childrenOfType(model, AggregationNode.class).isEmpty());
		for (SModelElement element : all(model)) {
			if (element instanceof NotationEdge) {
				assertFalse(((NotationEdge) element).getSourceId().equals("Inscription"));
				assertFalse(((NotationEdge) element).getTargetId().equals("Inscription"));
			}
		}
		layout(model);
	}

	private static class TestState implements IDiagramState {
		private final SModelRoot current = new SModelRoot();
		private final Set<String> expanded = new HashSet<>();

		TestState() {
			current.setType("NONE");
		}

		@Override
		public Map<String, String> getOptions() {
			return new HashMap<>();
		}

		@Override
		public String getClientId() {
			return "test";
		}

		@Override
		public SModelRoot getCurrentModel() {
			return current;
		}

		@Override
		public Set<String> getExpandedElements() {
			return expanded;
		}

		@Override
		public Set<String> getSelectedElements() {
			return new HashSet<>();
		}
	}
}
