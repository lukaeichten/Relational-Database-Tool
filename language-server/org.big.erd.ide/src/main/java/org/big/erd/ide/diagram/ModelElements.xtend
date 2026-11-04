package org.big.erd.ide.diagram

import org.eclipse.sprotty.SNode
import org.eclipse.sprotty.SEdge
import org.eclipse.xtend.lib.annotations.Accessors
import org.eclipse.sprotty.SGraph
import org.eclipse.sprotty.PreRenderedElement

@Accessors
class ERModel extends SGraph {
	String name
	String notation

	new() { }
	new((ERModel) => void initializer) {
		initializer.apply(this);
	}
}

@Accessors
class EntityNode extends SNode {
	boolean expanded
	boolean weak
	boolean isUml

	new() { }
	new((EntityNode) => void initializer) {
		initializer.apply(this)
	}
}

@Accessors
class RelationshipNode extends SNode {
	boolean weak

	new() { }
	new((RelationshipNode) => void initializer) {
		initializer.apply(this)
	}
}

/** Box around the relationships and entities of an ER aggregation. */
@Accessors
class AggregationNode extends SNode {
	String name

	new() { }
	new((AggregationNode) => void initializer) {
		initializer.apply(this)
	}
}

@Accessors
class NotationEdge extends SEdge {
	Boolean isSource
	String connectivity
	String notation
	Integer relationshipType
	String routerKind

	new() { }
	new((NotationEdge) => void initializer) {
		initializer.apply(this)
	}
}

@Accessors
class InheritanceEdge extends SEdge {
	String routerKind

	new() { }
	new((InheritanceEdge) => void initializer) {
		initializer.apply(this)
	}
}

@Accessors
class PopupButton extends PreRenderedElement {
	String target
	String kind

	new() { }
	new((PopupButton) => void initializer) {
		initializer.apply(this)
	}
}
