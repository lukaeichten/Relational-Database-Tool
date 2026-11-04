package org.big.erd.util;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import org.big.erd.entityRelationship.Aggregation;
import org.big.erd.entityRelationship.Entity;
import org.big.erd.entityRelationship.Model;
import org.big.erd.entityRelationship.Participant;
import org.big.erd.entityRelationship.RelationEntity;
import org.big.erd.entityRelationship.Relationship;

/**
 * Helpers for ER aggregations.
 *
 * An aggregation lists one or more relationships. Its member entities are the entities
 * that take part in those relationships. The aggregation can itself take part in other
 * relationships, like an entity.
 */
public final class AggregationUtils {

	private AggregationUtils() {}

	/** The non-null participants (first, second, third) of a relationship, in order. */
	public static List<RelationEntity> getParticipants(Relationship relationship) {
		List<RelationEntity> participants = new ArrayList<>();
		for (RelationEntity participant : new RelationEntity[] {relationship.getFirst(), relationship.getSecond(), relationship.getThird()}) {
			if (participant != null) {
				participants.add(participant);
			}
		}
		return participants;
	}

	/** The resolved member relationships of an aggregation, without duplicates. */
	public static List<Relationship> getMemberRelationships(Aggregation aggregation) {
		Set<Relationship> result = new LinkedHashSet<>();
		for (Relationship relationship : aggregation.getRelationships()) {
			if (relationship != null && !relationship.eIsProxy()) {
				result.add(relationship);
			}
		}
		return new ArrayList<>(result);
	}

	/** The entities that take part in the member relationships of an aggregation. */
	public static Set<Entity> getMemberEntities(Aggregation aggregation) {
		Set<Entity> result = new LinkedHashSet<>();
		for (Relationship relationship : getMemberRelationships(aggregation)) {
			for (RelationEntity participant : getParticipants(relationship)) {
				Participant target = participant.getTarget();
				if (target instanceof Entity && !target.eIsProxy()) {
					result.add((Entity) target);
				}
			}
		}
		return result;
	}

	/**
	 * Maps each entity and relationship to the aggregation that contains it.
	 * If an element is (invalidly) contained in several aggregations, the first one wins.
	 */
	public static Map<Object, Aggregation> getMembership(Model model) {
		Map<Object, Aggregation> membership = new HashMap<>();
		for (Aggregation aggregation : model.getAggregations()) {
			for (Relationship relationship : getMemberRelationships(aggregation)) {
				membership.putIfAbsent(relationship, aggregation);
			}
			for (Entity entity : getMemberEntities(aggregation)) {
				membership.putIfAbsent(entity, aggregation);
			}
		}
		return membership;
	}

	/** The participant as an entity, or null if it is an aggregation (or unresolved). */
	public static Entity getEntity(RelationEntity participant) {
		Participant target = participant.getTarget();
		return target instanceof Entity ? (Entity) target : null;
	}

	/**
	 * Throws an exception with a readable message if the model contains aggregations.
	 * Used by generators that do not support aggregations.
	 */
	public static void rejectAggregations(Model model, String generatorName) {
		if (model != null && !model.getAggregations().isEmpty()) {
			throw new IllegalArgumentException(generatorName + " does not support aggregations, remove the 'aggregation' elements");
		}
	}

	/** True if any participant of the relationship is an aggregation. */
	public static boolean referencesAggregation(Relationship relationship) {
		for (RelationEntity participant : getParticipants(relationship)) {
			if (participant.getTarget() instanceof Aggregation) {
				return true;
			}
		}
		return false;
	}
}
