package com.geopeople.init

import org.slf4j.LoggerFactory
import org.springframework.beans.factory.annotation.Value
import org.springframework.boot.ApplicationArguments
import org.springframework.boot.ApplicationRunner
import org.springframework.core.annotation.Order
import org.springframework.core.io.Resource
import org.springframework.jdbc.core.JdbcTemplate
import org.springframework.jdbc.datasource.init.ResourceDatabasePopulator
import org.springframework.stereotype.Component
import javax.sql.DataSource

@Component
@Order(1)
class ReferenceDataInitializer(
    private val jdbc: JdbcTemplate,
    private val dataSource: DataSource,
    private val seedState: SeedState,
    @Value("classpath:db/seed_personnages-h2.sql") private val seedPersonnages: Resource,
    @Value("classpath:db/seed_cartes-h2.sql") private val seedCartes: Resource,
) : ApplicationRunner {

    private val log = LoggerFactory.getLogger(javaClass)

    override fun run(args: ApplicationArguments) {
        val count = jdbc.queryForObject("SELECT COUNT(*) FROM personnage", Int::class.java) ?: 0
        if (count > 0) {
            log.info("Donnees de reference deja presentes ({} personnages) : seed ignore.", count)
            return
        }
        log.info("Base vide : chargement des donnees de reference...")
        ResourceDatabasePopulator(seedPersonnages, seedCartes).execute(dataSource)
        seedState.seedExecute = true
        log.info("Donnees de reference chargees.")
    }
}