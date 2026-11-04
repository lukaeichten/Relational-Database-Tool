package org.big.erd.scoping

import org.eclipse.xtext.scoping.Scopes
import org.big.erd.entityRelationship.Entity
import org.big.erd.entityRelationship.EntityRelationshipPackage
import org.eclipse.emf.ecore.EObject
import org.eclipse.emf.ecore.EReference
import org.eclipse.xtext.EcoreUtil2
import org.big.erd.entityRelationship.Model

import static extension org.eclipse.xtext.EcoreUtil2.*

/**
 * This class contains custom scoping description.
 * 
 * See https://www.eclipse.org/Xtext/documentation/303_runtime_concepts.html#scoping
 * on how and when to use it.
 */
class EntityRelationshipScopeProvider extends AbstractEntityRelationshipScopeProvider {

        override getScope(EObject context, EReference reference) {
            // relationships can connect entities and aggregations
            if (reference == EntityRelationshipPackage.Literals.RELATION_ENTITY__TARGET) {
            	val model = context.getContainerOfType(Model)
            	if (model === null) {
            		return Scopes.scopeFor(emptyList)
            	}
            	return Scopes.scopeFor(model.entities + model.aggregations)
            }
            
            // aggregations group relationships of the same model
            if (reference == EntityRelationshipPackage.Literals.AGGREGATION__RELATIONSHIPS) {
            	return Scopes.scopeFor(context.getContainerOfType(Model)?.relationships ?: emptyList)
            }
            
            // do not suggest self-inheritance
            if ((context instanceof Entity) && (reference == EntityRelationshipPackage.Literals.ENTITY__EXTENDS)) {
                val rootElement = EcoreUtil2.getRootContainer(context);
                val candidates = EcoreUtil2.getAllContentsOfType(rootElement, Entity);
                if (candidates.contains(context)) {
                    candidates.remove(context)
                } 
                return Scopes.scopeFor(candidates)
            }
            super.getScope(context, reference);
        }
}
