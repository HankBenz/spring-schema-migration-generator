package hankbenz.dbmigration

import org.flywaydb.core.api.configuration.FluentConfiguration
import org.springframework.boot.autoconfigure.AutoConfiguration
import org.springframework.boot.autoconfigure.condition.ConditionalOnClass
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty
import org.springframework.boot.context.properties.EnableConfigurationProperties
import org.springframework.boot.flyway.autoconfigure.FlywayConfigurationCustomizer
import org.springframework.context.annotation.Bean

@AutoConfiguration
@ConditionalOnClass(name = ["org.springframework.boot.flyway.autoconfigure.FlywayConfigurationCustomizer"])
@ConditionalOnProperty(prefix = "db.migration", name = ["enabled"], havingValue = "true", matchIfMissing = true)
@EnableConfigurationProperties(SchemaMigrationProperties::class)
open class SchemaMigrationFlywayAutoConfiguration {
	@Bean
	@ConditionalOnProperty(prefix = "db.migration", name = ["owner-role"])
	open fun schemaMigrationOwnerRole(properties: SchemaMigrationProperties): FlywayConfigurationCustomizer =
		FlywayConfigurationCustomizer { configuration ->
			val role = properties.ownerRole.trim()
			if (role.isEmpty()) return@FlywayConfigurationCustomizer
			configuration.initSql(
				ownerRoleInitSql(
					configuration.initSql,
					role,
					flywayHistorySchema(configuration),
					configuration.table?.trim().orEmpty().ifEmpty { "flyway_schema_history" },
				),
			)
		}
}

private fun flywayHistorySchema(configuration: FluentConfiguration): String {
	val named = configuration.defaultSchema?.trim().orEmpty()
	if (named.isNotEmpty()) return named
	val listed = configuration.schemas?.firstOrNull { it.isNotBlank() }?.trim().orEmpty()
	return listed.ifEmpty { "public" }
}

// The history table may already belong to the login role. Hand it to the owner role
// before switching, or that role cannot read the rows Flyway just found.
internal fun ownerRoleInitSql(
	existing: String?,
	role: String,
	historySchema: String = "public",
	historyTable: String = "flyway_schema_history",
): String {
	require(role.matches(ROLE)) { "Refusing to set role: $role" }
	require(historySchema.matches(ROLE)) { "Refusing to qualify schema: $historySchema" }
	require(historyTable.matches(ROLE)) { "Refusing to qualify table: $historyTable" }
	val statement = "set role $role"
	val prior = existing?.trim().orEmpty()
		.lineSequence()
		.filterNot { line -> line.trim().trimEnd(';').equals(statement, ignoreCase = true) }
		.joinToString("\n")
		.trim()
	val withHandoff = if (prior.contains(HANDOFF_MARK)) prior else joinSql(prior, historyOwnerSql(historySchema, historyTable, role))
	return joinSql(withHandoff, statement)
}

private fun joinSql(left: String, right: String): String {
	if (left.isEmpty()) return right
	val base = if (left.endsWith(";")) left else "$left;"
	return "$base\n$right"
}

private fun historyOwnerSql(schema: String, table: String, role: String): String = """
	do ${'$'}flyway_owner${'$'}
	begin
		if exists (
			select 1
			from pg_catalog.pg_class c
			join pg_catalog.pg_namespace n on n.oid = c.relnamespace
			where n.nspname = '$schema'
				and c.relname = '$table'
				and c.relowner <> '$role'::regrole
		) then
			execute format('alter table %I.%I owner to %I', '$schema', '$table', '$role');
		end if;
	end
	${'$'}flyway_owner${'$'}
""".trimIndent()

private val ROLE = Regex("[A-Za-z_][A-Za-z0-9_]*")
private const val HANDOFF_MARK = "\$flyway_owner$"
