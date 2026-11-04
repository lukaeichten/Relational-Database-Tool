package org.big.erd.generator.nosql

import static extension org.big.erd.util.AggregationUtils.*

import org.big.erd.generator.IErGenerator
import org.big.erd.entityRelationship.Model
import org.big.erd.entityRelationship.Entity
import org.big.erd.entityRelationship.DataType
import org.big.erd.entityRelationship.AttributeType
import org.big.erd.entityRelationship.Attribute
import org.big.erd.entityRelationship.CardinalityType
import org.big.erd.entityRelationship.Relationship
import org.eclipse.emf.ecore.resource.Resource
import org.eclipse.xtext.generator.IFileSystemAccess2
import org.eclipse.xtext.generator.IGeneratorContext

class Neo4jGenerator implements IErGenerator {

	override void generate(Resource resource, IFileSystemAccess2 fsa, IGeneratorContext context) {
		val model = resource.contents.get(0) as Model
		val fileName = (model.name ?: "output") + ".cypher"
		fsa.generateFile(fileName, generate(model))
	}
	
	def String generate(Model model) {
		rejectAggregations(model, "The Neo4j generator")
		return '''
			// entities
			«FOR entity : model.entities»
				«entity.toTable»
			«ENDFOR»
			// relationships
			«FOR relationship : model.relationships»
				«relationship.toTable»
			«ENDFOR»
			// extends relationships (IS_A)
			«FOR entity : model.entities»
				«entity.toTableExtends»
			«ENDFOR»
			// constraints
			«FOR entity : model.entities»
				«entity.uniqueKeyConstraint»
			«ENDFOR»

		'''
	}
	
	private def toTable(Entity entity) {
		return ''' 
				CREATE («entity.name»:«entity.name» {name: "«entity.name»"«FOR attribute : entity.getAllAttrWithExtendsWithNamePrefix », «attribute.name»: "«attribute.datatype.transformDataType»"«ENDFOR»})«'\n'»
			'''
	}

	private def Iterable<Attribute> getAllAttrWithExtendsWithNamePrefix(Entity entity) {
		val attributes = newHashSet
		for (attr : entity.attributes) {
			if (!attr.name.startsWith(entity.name)) {
				attr.name = entity.name + '_' + attr.name
			}
			attributes += attr
		}
		if (entity.extends !== null) {
			attributes.addAll(getAllAttrWithExtendsWithNamePrefix(entity.extends))
		}
		return attributes
	}

	private def Iterable<Attribute> getAllAttrWithExtends(Entity entity) {
		val attributes = newHashSet
		attributes += entity.attributes
		if (entity.extends !== null) {
			attributes.addAll(getAllAttrWithExtendsWithNamePrefix(entity.extends))
		}
		return attributes
	}

	private def uniqueKeyConstraint(Entity entity) {
		val keys = entity.primaryKeys
		if (keys.length > 1)
			return ''' 
				CREATE CONSTRAINT IF NOT EXISTS FOR (x:«entity.name») REQUIRE (x.«keys.map[key | key.name].join(', ')») IS UNIQUE;«'\n'»
			'''
		else
			return ''' 
				CREATE CONSTRAINT IF NOT EXISTS FOR (x:«entity.name») REQUIRE x.«entity.primaryKey.name» IS UNIQUE;«'\n'»
			'''
	}

	private def toTableExtends(Entity entity){
		return '''
			«IF entity?.extends !== null»CREATE («entity?.name»)-[«entity?.name»_IS_A:«entity?.name»_IS_A]->(«entity.extends?.name»)«'\n'»«ENDIF»
		'''
	}
	
	private def toTable(Relationship relationship) {
		var first = relationship.first;
		var second = relationship.second;
		var third = relationship.third;
		if (first.cardinality == CardinalityType.MANY) {
			first = second
			second = relationship.first
		}

		return ''' 
			«IF third?.entity === null»CREATE («first.entity.name»)-[«relationship.name»:«relationship.name»{name: "«relationship.name»"«FOR attribute : relationship.attributes», «relationship.name»_«attribute.name»: "«attribute.datatype.transformDataType»"«ENDFOR» }]->(«second.entity.name»)«'\n'»«ENDIF»
			«IF third?.entity !== null»CREATE («relationship.name»:«relationship.name»{name: "«relationship.name»"«FOR attribute : relationship.attributes», «relationship.name»_«attribute.name»: "«attribute.datatype.transformDataType»"«ENDFOR»})«'\n'»«ENDIF»
			«IF third?.entity !== null»CREATE («relationship.name»)-[«relationship.name»_«first.entity.name»:«relationship.name»_«first.entity.name» {«FOR attribute : relationship.attributes SEPARATOR ','»«attribute.name»: "«attribute.datatype.transformDataType»"«ENDFOR» }]->(«first.entity.name»)«'\n'»«ENDIF»
			«IF third?.entity !== null»CREATE («relationship.name»)-[«relationship.name»_«second.entity.name»:«relationship.name»_«second.entity.name» {«FOR attribute : relationship.attributes SEPARATOR ','»«attribute.name»: "«attribute.datatype.transformDataType»"«ENDFOR» }]->(«second.entity.name»)«'\n'»«ENDIF»
			«IF third?.entity !== null»CREATE («relationship.name»)-[«relationship.name»_«third.entity.name»:«relationship.name»_«third.entity.name» {«FOR attribute : relationship.attributes SEPARATOR ','»«attribute.name»: "«attribute.datatype.transformDataType»"«ENDFOR» }]->(«third.entity.name»)«'\n'»«ENDIF»
		'''
	}

	private def primaryKey(Entity entity) {
		val keyAttributes = entity.attributes?.filter[it.type === AttributeType.KEY]
		// TODO: Fix this
		if (keyAttributes.nullOrEmpty) {
			return entity.attributes.get(0)
		}
			
		return keyAttributes.get(0)
	}

	private def Iterable<Attribute> primaryKeys(Entity entity) {
		val keyAttributes = entity.attributes?.filter[it.type === AttributeType.KEY]
		if (keyAttributes.nullOrEmpty) {
			return entity.attributes
		}
			
		return keyAttributes
	}

	private def getAllKeysName(Relationship relationship) {
		return '''«IF relationship.first?.entity !== null»"«relationship.first?.entity.primaryKey.name»"«ENDIF»«IF relationship.second?.entity !== null», "«relationship.second?.entity.primaryKey.name»"«ENDIF»«IF relationship.third?.entity !== null», "«relationship.third?.entity.primaryKey.name»"«ENDIF»'''
	}

	private def getAllAttributes(Entity entity) {
		val attributes = newHashSet
		attributes += entity.attributes
		return attributes
	}
	
	private def transformDataType(DataType dataType) {
		// default
		if(dataType === null) {
			return 'CHAR(20)'
		}
			
		val type = dataType.type
		var size = dataType.size
		
		if (size != 0) {
			return type +  '(' + size + ')';
		}
		
		return type
	}

}