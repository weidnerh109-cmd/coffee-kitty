package de.seuhd.campuscoffee.data.implementation

import de.seuhd.campuscoffee.data.integration.AbstractDataIntegrationTest
import de.seuhd.campuscoffee.domain.exceptions.DataConstraintException
import de.seuhd.campuscoffee.domain.model.User
import de.seuhd.campuscoffee.domain.model.persistedId
import de.seuhd.campuscoffee.domain.ports.data.CoffeeConsumptionDataService
import de.seuhd.campuscoffee.domain.ports.data.UserDataService
import de.seuhd.campuscoffee.domain.tests.TestFixtures
import org.assertj.core.api.Assertions.assertThat
import org.assertj.core.api.Assertions.assertThatThrownBy
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.dao.DataIntegrityViolationException
import org.springframework.jdbc.core.JdbcTemplate

/**
 * The integration tests of the data adapter [CoffeeConsumptionDataServiceImpl] against PostgreSQL, with the
 * consumptions of [TestFixtures]. Every consumption needs a stored user. Before each test, the base class cleans the
 * database, and [storeUser] then stores a user fixture.
 */
class UserDataServiceIntegrationTest : AbstractDataIntegrationTest() {
    @Autowired
    private lateinit var userDataService: UserDataService

    @Autowired
    private lateinit var coffeeConsumptionDataService: CoffeeConsumptionDataService

    @Autowired
    private lateinit var jdbcTemplate: JdbcTemplate

    private lateinit var user: User

    private fun countCoffeeTimeRows(): Int? =
        jdbcTemplate.queryForObject("SELECT count(*) FROM coffee_times", Int::class.java)

    @Test
    fun `test lower bound of mail 3`() {
        val user = userDataService.upsert(TestFixtures.user3())

        val storedMail = jdbcTemplate.queryForObject(
            "SELECT email_address FROM users WHERE id = ?",
            String::class.java,
            user.id,
        )

        assertThat(storedMail).isEqualTo(TestFixtures.user3().emailAddress)
        assertThat(storedMail!!.length).isEqualTo(3)
        assertThat(userDataService.getById(user.id!!).emailAddress).isEqualTo(storedMail)
    }

    @Test
    fun `test upper bound of mail 254`() {
        val user = userDataService.upsert(TestFixtures.user254())

        val storedMail = jdbcTemplate.queryForObject(
            "SELECT email_address FROM users WHERE id = ?",
            String::class.java,
            user.id,
        )

        assertThat(storedMail).isEqualTo(TestFixtures.user254().emailAddress)
        assertThat(storedMail!!.length).isEqualTo(254)
        assertThat(userDataService.getById(user.id!!).emailAddress).isEqualTo(storedMail)
    }

    @Test
    fun `test mail with two letters is rejected`() {
        val user = TestFixtures.user2()

        assertThatThrownBy { userDataService.upsert(user) }
            .isInstanceOf(DataConstraintException::class.java)
    }

    @Test
    fun `test mail with 255 letters is rejected`() {
        val user = TestFixtures.user255()

        assertThatThrownBy { userDataService.upsert(user) }
            .isInstanceOf(DataConstraintException::class.java)
    }

}
