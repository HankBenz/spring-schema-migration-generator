package hankbenz.dbmigration

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class GeneratedColumnScriptTest {
	@Test
	fun `a generated catalog column is compared as a plain column without default changes`() {
		// Arrange
		val required = schema(
			table(
				listOf(ColumnModel("expected_equals_detected", "bool", nullable = false)),
			),
		)
		val actual = schema(
			table(
				listOf(
					ColumnModel(
						name = "expected_equals_detected",
						sqlType = "bool",
						nullable = false,
						defaultSql = "(expected_diagnostics IS NOT DISTINCT FROM detected_diagnostics)",
						generated = true,
					),
				),
			),
		)

		// Act
		val statements = migrationStatements(required, actual)

		// Assert
		assertTrue(statements.isEmpty())
	}

	@Test
	fun `an ordinary default difference still drops the default`() {
		// Arrange
		val required = schema(table(listOf(ColumnModel("flagged", "bool", nullable = false))))
		val actual = schema(
			table(listOf(ColumnModel("flagged", "bool", nullable = false, defaultSql = "false"))),
		)

		// Act
		val statements = migrationStatements(required, actual)

		// Assert
		assertEquals(
			listOf("""alter table "public"."payamak_report" alter column "flagged" drop default;"""),
			statements,
		)
	}

	private fun schema(vararg tables: TableModel) =
		SchemaModel(schemas = setOf("public"), sequences = emptySet(), tables = tables.toList())

	private fun table(columns: List<ColumnModel>) =
		TableModel(schema = "public", name = "payamak_report", columns = columns)
}
