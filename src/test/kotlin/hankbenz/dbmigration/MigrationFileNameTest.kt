package hankbenz.dbmigration

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class MigrationFileNameTest {
	@Test
	fun `keeps a normal branch name`() {
		assertEquals(
			"V00012__261202_1210_init.sql",
			migrationFileName(12, "261202_1210", "init"),
		)
	}

	@Test
	fun `replaces path separators with underscores`() {
		assertEquals(
			"V00012__261202_1210_feature_payamak.sql",
			migrationFileName(12, "261202_1210", "feature/payamak"),
		)
	}

	@Test
	fun `falls back when the branch sanitizes to an empty suffix`() {
		assertEquals(
			"V00012__261202_1210_branch.sql",
			migrationFileName(12, "261202_1210", "_"),
		)
		assertEquals(
			"V00012__261202_1210_branch.sql",
			migrationFileName(12, "261202_1210", "///"),
		)
	}
}
