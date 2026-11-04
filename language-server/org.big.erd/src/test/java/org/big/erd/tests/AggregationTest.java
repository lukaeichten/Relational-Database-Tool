package org.big.erd.tests;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import org.big.erd.entityRelationship.Aggregation;
import org.big.erd.entityRelationship.EntityRelationshipPackage;
import org.big.erd.entityRelationship.Model;
import org.big.erd.generator.nosql.MongoDbGenerator;
import org.big.erd.generator.sql.SqlGenerator;
import org.big.erd.generator.sql.SqlSchema;
import org.big.erd.generator.sql.SqlSchema.Column;
import org.big.erd.generator.sql.SqlSchema.ForeignKey;
import org.big.erd.generator.sql.SqlSchema.Table;
import org.big.erd.validation.EntityRelationshipValidator;
import org.big.erd.validation.NamingValidator;
import org.eclipse.xtext.testing.InjectWith;
import org.eclipse.xtext.testing.extensions.InjectionExtension;
import org.eclipse.xtext.testing.util.ParseHelper;
import org.eclipse.xtext.testing.validation.ValidationTestHelper;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import com.google.inject.Inject;

/**
 * Tests ER aggregations: parsing, validation and the SQL mapping.
 */
@ExtendWith(InjectionExtension.class)
@InjectWith(EntityRelationshipInjectorProvider.class)
public class AggregationTest {

	private static final EntityRelationshipPackage PKG = EntityRelationshipPackage.eINSTANCE;

	private static final String ENTITIES = "erdiagram Inscriptions\n"
			+ "entity Etudiant { id: int key }\n"
			+ "entity Programme { code: varchar(10) key }\n"
			+ "entity Cours { sigle: varchar(10) key }\n"
			+ "entity Universite { uid: int key }\n";

	/** The example: students enrolled in programmes; an enrollment contains courses. */
	private static final String INSCRIPTION = ENTITIES
			+ "relationship Inscrit_A { Etudiant[0..N | \"etudiant\"] -> Programme[0..N | \"inscription\"] }\n"
			+ "aggregation Inscription { Inscrit_A }\n"
			+ "relationship Contient { Inscription[0..N | \"inscription\"] -> Cours[1..N | \"cours\"] }\n";

	@Inject
	private ParseHelper<Model> parseHelper;

	@Inject
	private ValidationTestHelper validationTestHelper;

	private Model parse(String text) throws Exception {
		Model model = parseHelper.parse(text);
		assertTrue(model.eResource().getErrors().isEmpty(), model.eResource().getErrors().toString());
		return model;
	}

	private SqlSchema schema(String text) throws Exception {
		Model model = parse(text);
		validationTestHelper.assertNoErrors(model);
		return new SqlGenerator().buildSchema(model);
	}

	private static Column column(Table table, String name) {
		for (Column column : table.getColumns()) {
			if (column.getName().equals(name)) {
				return column;
			}
		}
		return null;
	}

	private static ForeignKey foreignKeyTo(Table table, String refTable) {
		for (ForeignKey foreignKey : table.getForeignKeys()) {
			if (foreignKey.getRefTable().equals(refTable)) {
				return foreignKey;
			}
		}
		return null;
	}

	// ---------------------------------------------------------------------
	// parsing and scoping
	// ---------------------------------------------------------------------

	@Test
	public void aggregationCanTakePartInRelationship() throws Exception {
		Model model = parse(INSCRIPTION);
		Aggregation inscription = model.getAggregations().get(0);
		assertEquals("Inscription", inscription.getName());
		assertEquals(List.of(model.getRelationships().get(0)), inscription.getRelationships());
		assertSame(inscription, model.getRelationships().get(1).getFirst().getTarget());
		validationTestHelper.assertNoIssues(model);
	}

	// ---------------------------------------------------------------------
	// validation
	// ---------------------------------------------------------------------

	@Test
	public void emptyAggregationIsAnError() throws Exception {
		Model model = parse(ENTITIES + "aggregation Empty { }");
		validationTestHelper.assertError(model, PKG.getAggregation(), EntityRelationshipValidator.EMPTY_AGGREGATION);
	}

	@Test
	public void relationshipListedTwiceIsAnError() throws Exception {
		Model model = parse(ENTITIES
				+ "relationship R { Etudiant[N] -> Programme[N] }\n"
				+ "aggregation A { R R }");
		validationTestHelper.assertError(model, PKG.getAggregation(), EntityRelationshipValidator.DUPLICATE_AGGREGATION_MEMBER);
	}

	@Test
	public void relationshipInTwoAggregationsIsAnError() throws Exception {
		Model model = parse(ENTITIES
				+ "relationship R { Etudiant[N] -> Programme[N] }\n"
				+ "aggregation A { R }\n"
				+ "aggregation B { R }");
		validationTestHelper.assertError(model, PKG.getAggregation(), EntityRelationshipValidator.RELATIONSHIP_IN_MULTIPLE_AGGREGATIONS);
	}

	@Test
	public void entityInTwoAggregationsIsAnError() throws Exception {
		Model model = parse(ENTITIES
				+ "relationship R1 { Etudiant[N] -> Programme[N] }\n"
				+ "relationship R2 { Etudiant[N] -> Cours[N] }\n"
				+ "aggregation A { R1 }\n"
				+ "aggregation B { R2 }");
		validationTestHelper.assertError(model, PKG.getAggregation(), EntityRelationshipValidator.ENTITY_IN_MULTIPLE_AGGREGATIONS);
	}

	@Test
	public void nestedAggregationIsAnError() throws Exception {
		Model model = parse(INSCRIPTION + "aggregation Outer { Contient }");
		validationTestHelper.assertError(model, PKG.getAggregation(), EntityRelationshipValidator.NESTED_AGGREGATION);
	}

	@Test
	public void weakRelationshipInAggregationIsAnError() throws Exception {
		Model model = parse(ENTITIES
				+ "weak entity Room { nr: int partial-key }\n"
				+ "weak relationship Has { Programme[1] -> Room[N] }\n"
				+ "aggregation A { Has }");
		validationTestHelper.assertError(model, PKG.getAggregation(), EntityRelationshipValidator.WEAK_RELATIONSHIP_IN_AGGREGATION);
	}

	@Test
	public void weakRelationshipWithAggregationIsAnError() throws Exception {
		Model model = parse(INSCRIPTION
				+ "weak entity Note { nr: int partial-key }\n"
				+ "weak relationship Has { Inscription[1] -> Note[N] }");
		validationTestHelper.assertError(model, PKG.getRelationship(), EntityRelationshipValidator.WEAK_RELATIONSHIP_WITH_AGGREGATION);
	}

	@Test
	public void recursiveRelationshipInLargerAggregationIsAnError() throws Exception {
		Model model = parse(ENTITIES
				+ "relationship Prerequisite { Cours[N] -> Cours[N] }\n"
				+ "relationship Offers { Programme[N] -> Cours[N] }\n"
				+ "aggregation A { Prerequisite Offers }");
		validationTestHelper.assertError(model, PKG.getAggregation(), EntityRelationshipValidator.AMBIGUOUS_AGGREGATION_ENTITY);
	}

	@Test
	public void disconnectedAggregationIsAWarning() throws Exception {
		Model model = parse(ENTITIES
				+ "entity Salle { nr: int key }\n"
				+ "relationship R1 { Etudiant[N] -> Programme[N] }\n"
				+ "relationship R2 { Cours[N] -> Salle[N] }\n"
				+ "aggregation A { R1 R2 }");
		validationTestHelper.assertWarning(model, PKG.getAggregation(), EntityRelationshipValidator.AGGREGATION_NOT_CONNECTED);
	}

	@Test
	public void umlNotationWarnsThatAggregationIsHidden() throws Exception {
		Model model = parse(INSCRIPTION.replace("erdiagram Inscriptions\n", "erdiagram Inscriptions\nnotation=uml\n"));
		validationTestHelper.assertWarning(model, PKG.getAggregation(), EntityRelationshipValidator.AGGREGATION_IN_UML);
	}

	@Test
	public void aggregationNameMustBeUnique() throws Exception {
		Model model = parse(ENTITIES
				+ "relationship R { Etudiant[N] -> Programme[N] }\n"
				+ "aggregation Cours { R }");
		validationTestHelper.assertError(model, PKG.getAggregation(), NamingValidator.DUPLICATE_AGGREGATION_NAME);

		model = parse(ENTITIES
				+ "relationship R { Etudiant[N] -> Programme[N] }\n"
				+ "aggregation R { R }");
		validationTestHelper.assertError(model, PKG.getAggregation(), NamingValidator.DUPLICATE_AGGREGATION_NAME);
	}

	// ---------------------------------------------------------------------
	// SQL
	// ---------------------------------------------------------------------

	@Test
	public void relationshipWithAggregationReferencesItsTable() throws Exception {
		SqlSchema schema = schema(INSCRIPTION);
		assertNull(schema.getTable("Inscrit_A"));
		assertNull(schema.getTable("Inscription"), "an aggregation with one relationship needs no extra table");

		Table inscription = schema.getTable("Inscription_Inscrit_A");
		assertEquals(List.of("etudiant_id", "inscription_code"), inscription.getPrimaryKey());

		Table contient = schema.getTable("Contient");
		assertEquals(List.of("inscription_etudiant_id", "inscription_code", "cours_sigle"), contient.getPrimaryKey());
		ForeignKey fk = foreignKeyTo(contient, "Inscription_Inscrit_A");
		assertNotNull(fk);
		assertEquals(List.of("inscription_etudiant_id", "inscription_code"), fk.getColumns());
		assertEquals(List.of("etudiant_id", "inscription_code"), fk.getRefColumns());
		assertEquals("CASCADE", fk.getOnDelete());
		assertNotNull(foreignKeyTo(contient, "Cours"));
	}

	@Test
	public void oneToManyRelationshipInAggregationGetsOwnTable() throws Exception {
		SqlSchema schema = schema(ENTITIES
				+ "relationship Inscrit_A { Programme[1] -> Etudiant[N] }\n"
				+ "aggregation Inscription { Inscrit_A }\n"
				+ "relationship Contient { Inscription[N] -> Cours[N] }\n");
		assertNull(column(schema.getTable("Etudiant"), "programme_code"), "no foreign key column in the entity table");
		Table inscription = schema.getTable("Inscription_Inscrit_A");
		assertEquals(List.of("etudiant_id"), inscription.getPrimaryKey(), "each student is enrolled once");

		ForeignKey fk = foreignKeyTo(schema.getTable("Contient"), "Inscription_Inscrit_A");
		assertEquals(List.of("inscription_etudiant_id"), fk.getColumns());
		assertEquals(List.of("etudiant_id"), fk.getRefColumns());
	}

	@Test
	public void oneToManyRelationshipCanReferenceAggregation() throws Exception {
		SqlSchema schema = schema(INSCRIPTION
				+ "entity Diplome { nr: int key }\n"
				+ "relationship Obtient { Inscription[0..1] -> Diplome[N] }\n");
		Table diplome = schema.getTable("Diplome");
		ForeignKey fk = foreignKeyTo(diplome, "Inscription_Inscrit_A");
		assertEquals(List.of("inscription_etudiant_id", "inscription_code"), fk.getColumns());
		assertEquals(Boolean.TRUE, column(diplome, "inscription_etudiant_id").getNullable());
	}

	@Test
	public void aggregationWithSeveralRelationshipsGetsOwnTable() throws Exception {
		SqlSchema schema = schema(ENTITIES
				+ "relationship Inscrit_A { Etudiant[N] -> Programme[N] }\n"
				+ "relationship Offert_Par { Programme[N] -> Universite[1] }\n"
				+ "aggregation Inscription { Inscrit_A Offert_Par }\n"
				+ "relationship Contient { Inscription[N] -> Cours[N] }\n");
		Table offertPar = schema.getTable("Inscription_Offert_Par");
		assertEquals(List.of("programme_code"), offertPar.getPrimaryKey());
		assertEquals(List.of(List.of("programme_code", "universite_uid")), offertPar.getUniqueKeys(),
				"superkey needed so that the aggregation table can reference both columns");

		Table inscription = schema.getTable("Inscription");
		assertEquals(List.of("etudiant_id", "programme_code", "universite_uid"), inscription.getPrimaryKey());
		ForeignKey toInscritA = foreignKeyTo(inscription, "Inscription_Inscrit_A");
		assertEquals(List.of("etudiant_id", "programme_code"), toInscritA.getColumns());
		ForeignKey toOffertPar = foreignKeyTo(inscription, "Inscription_Offert_Par");
		assertEquals(List.of("programme_code", "universite_uid"), toOffertPar.getColumns());
		assertFalse(toInscritA.getName().equals(toOffertPar.getName()));

		ForeignKey fk = foreignKeyTo(schema.getTable("Contient"), "Inscription");
		assertEquals(List.of("inscription_etudiant_id", "inscription_programme_code", "inscription_universite_uid"), fk.getColumns());

		// aggregation tables are created before the relationships that use them
		List<String> order = schema.getTables().stream().map(Table::getName).toList();
		assertTrue(order.indexOf("Inscription") < order.indexOf("Contient"));
	}

	@Test
	public void renderedSqlContainsCompositeForeignKey() throws Exception {
		String sql = new SqlGenerator().generate(parse(INSCRIPTION));
		assertTrue(sql.contains("CREATE TABLE Inscription_Inscrit_A"), sql);
		assertTrue(sql.contains("FOREIGN KEY (inscription_etudiant_id, inscription_code) REFERENCES Inscription_Inscrit_A (etudiant_id, inscription_code)"), sql);
	}

	@Test
	public void exampleFileIsValid() throws Exception {
		Path example = Path.of("..", "..", "examples", "aggregation.erd");
		Model model = parse(Files.readString(example));
		validationTestHelper.assertNoIssues(model);
		String sql = new SqlGenerator().generate(model);
		assertTrue(sql.contains("REFERENCES Inscription_Inscrit_A"), sql);
	}

	@Test
	public void otherGeneratorsRejectAggregations() throws Exception {
		Model model = parse(INSCRIPTION);
		IllegalArgumentException error = assertThrows(IllegalArgumentException.class, () -> new MongoDbGenerator().generate(model));
		assertTrue(error.getMessage().contains("aggregation"));
	}
}
