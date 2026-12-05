package hankbenz.dbmigration

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertThrows
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class OwnerRoleInitSqlTest {
	@Test
	fun `gives the history table to the role before switching`() {
		val sql = ownerRoleInitSql(null, "cat_ddl")

		assertTrue(sql.contains("alter table %I.%I owner to %I"))
		assertTrue(sql.contains("'flyway_schema_history'"))
		assertTrue(sql.trimEnd().endsWith("set role cat_ddl"))
	}

	@Test
	fun `keeps existing init sql ahead of the handoff`() {
		val sql = ownerRoleInitSql("set search_path to public", "cat_ddl", "cat", "schema_history")

		assertTrue(sql.startsWith("set search_path to public;"))
		assertTrue(sql.contains("'cat'"))
		assertTrue(sql.contains("'schema_history'"))
		assertTrue(sql.trimEnd().endsWith("set role cat_ddl"))
	}

	@Test
	fun `does not append a role that is already set`() {
		val sql = ownerRoleInitSql("SET ROLE cat_ddl;", "cat_ddl")

		assertEquals(1, Regex("(?i)set role cat_ddl").findAll(sql).count())
		assertTrue(sql.indexOf("\$flyway_owner$") < sql.lastIndexOf("set role", ignoreCase = true))
	}

	@Test
	fun `rejects a role that is not a plain identifier`() {
		assertThrows(IllegalArgumentException::class.java) {
			ownerRoleInitSql(null, "cat_ddl; drop schema public")
		}
	}
}
