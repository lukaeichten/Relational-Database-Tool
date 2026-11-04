package org.big.erd.ide.diagram

import org.eclipse.sprotty.SModelRoot
import org.eclipse.sprotty.layout.ElkLayoutEngine
import org.eclipse.sprotty.layout.SprottyLayoutConfigurator
import org.eclipse.elk.core.options.CoreOptions
import org.eclipse.sprotty.Action
import org.eclipse.elk.alg.layered.options.LayeredOptions
import org.eclipse.elk.core.options.Direction
import org.apache.log4j.Logger
import org.big.erd.entityRelationship.NotationType
import org.eclipse.elk.core.options.HierarchyHandling
import org.eclipse.elk.core.math.ElkPadding
import org.eclipse.sprotty.SEdge
import org.eclipse.elk.graph.ElkEdge


class ERDiagramLayoutEngine extends ElkLayoutEngine {

	static val LOG = Logger.getLogger(ERDiagramLayoutEngine)

	/** space inside an aggregation box: the name is shown at the top */
	def static ElkPadding aggregationPadding() {
		return new ElkPadding(40, 25, 25, 25)
	}

	override layout(SModelRoot root, Action cause) {

		if (root instanceof ERModel) {
			LOG.debug("Applying macro layout for model with id: '" + root.id + "'")
			val configurator = new SprottyLayoutConfigurator

			val graphConfig = configurator.configureByType('graph')
				.setProperty(CoreOptions.DIRECTION, Direction.RIGHT)
				.setProperty(CoreOptions.SPACING_NODE_NODE, 50.0)
				.setProperty(LayeredOptions.SPACING_NODE_NODE_BETWEEN_LAYERS, root.notation.equals(NotationType.UML.toString)? 100.0 : 50.0)
				.setProperty(CoreOptions.SPACING_PORT_PORT, 50.0)

			// aggregation boxes contain nodes: lay out all levels together, so that edges can cross the box border
			if (root.children.exists[it instanceof AggregationNode]) {
				graphConfig.setProperty(CoreOptions.HIERARCHY_HANDLING, HierarchyHandling.INCLUDE_CHILDREN)
				configurator.configureByType(DiagramTypes.NODE_AGGREGATION)
					.setProperty(CoreOptions.PADDING, aggregationPadding)
					.setProperty(CoreOptions.SPACING_NODE_NODE, 50.0)
					.setProperty(LayeredOptions.SPACING_NODE_NODE_BETWEEN_LAYERS, 50.0)
			}

			layout(root, configurator, cause)
			LOG.debug("Finished computing macro layout.")
		}
	}

	/**
	 * Edges routed by the client along the server layout only need the inner bend points:
	 * the client computes the end points on the node borders itself.
	 */
	override protected transferEdgeLayout(SEdge sedge, ElkEdge elkEdge, ElkLayoutEngine.LayoutContext context) {
		super.transferEdgeLayout(sedge, elkEdge, context)
		val routerKind = switch sedge {
			NotationEdge: sedge.routerKind
			InheritanceEdge: sedge.routerKind
		}
		val points = sedge.routingPoints
		if (DiagramTypes.ROUTER_MANHATTAN.equals(routerKind) && points !== null && points.size >= 2) {
			sedge.routingPoints = points.subList(1, points.size - 1).toList
		}
	}
}
