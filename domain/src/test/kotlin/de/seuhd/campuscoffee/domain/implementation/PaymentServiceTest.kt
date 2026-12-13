package de.seuhd.campuscoffee.domain.implementation

import de.seuhd.campuscoffee.domain.exceptions.ForbiddenException
import de.seuhd.campuscoffee.domain.exceptions.ValidationException
import de.seuhd.campuscoffee.domain.model.Payment
import de.seuhd.campuscoffee.domain.ports.data.BalanceDataService
import de.seuhd.campuscoffee.domain.ports.data.PaymentDataService
import de.seuhd.campuscoffee.domain.ports.data.UserDataService
import de.seuhd.campuscoffee.domain.tests.TestFixtures
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.Arguments
import org.junit.jupiter.params.provider.MethodSource
import org.mockito.kotlin.any
import org.mockito.kotlin.mock
import org.mockito.kotlin.verify
import org.mockito.kotlin.whenever
import java.util.UUID

/**
 * The unit tests for [PaymentServiceImpl] with Mockito mocks.
 */
class PaymentServiceTest {
    private val dataService: PaymentDataService = mock()
    private val userService: UserDataService = mock()
    private val balanceDataService: BalanceDataService = mock()

    private val service =
        PaymentServiceImpl(
            dataService,
            userService,
            balanceDataService,
            domainValidator()
        )

    private val userId: UUID = UUID(0L, 1L)

    private val user = TestFixtures.regularUser().copy(id = userId)

    private val admin = TestFixtures.admin().copy(id = UUID(0L, 2L))

    private val noAdmin = TestFixtures.regularUser().copy(id = UUID(0L, 2L))

    private fun stubRecordDeposit() {
        whenever(userService.getById(userId)).thenReturn(user)
        whenever(dataService.upsert(any())).thenAnswer { it.arguments[0] as Payment }
    }

    @Test
    fun `stores payment with trimmed null note and updates balances`() {
        stubRecordDeposit()

        service.recordDeposit(userId, 250, "  ", admin)

        verify(dataService).upsert(Payment(user = user, amountCents = 250))
        verify(balanceDataService).raiseBalance(userId, 250)
        verify(balanceDataService).raiseKittyBalance(250)
    }

    @ParameterizedTest
    @MethodSource("validPaymentInputs")
    fun `stores payment with valid boundary amount and note unchanged`(
        amountCents: Int,
        note: String?
    ) {
        stubRecordDeposit()

        service.recordDeposit(userId, amountCents, note, admin)

        verify(dataService).upsert(Payment(user = user, amountCents = amountCents, note = note))
    }

    @Test
    fun `throws ForbiddenException when actingUser is not an admin`() {
        stubRecordDeposit()
        assertThrows<ForbiddenException> { service.recordDeposit(userId, 0, null, noAdmin) }
    }

    @ParameterizedTest
    @MethodSource("invalidPaymentInputs")
    fun `throws ValidationException for invalid amount or note`(
        amountCents: Int,
        note: String?
    ) {
        stubRecordDeposit()
        assertThrows<ValidationException> { service.recordDeposit(userId, amountCents, note, admin) }
    }

    companion object {
        @JvmStatic
        fun validPaymentInputs() =
            listOf(
                Arguments.of(1, null),
                Arguments.of(100000, "a".repeat(500))
            )

        @JvmStatic
        fun invalidPaymentInputs() =
            listOf(
                Arguments.of(0, null),
                Arguments.of(100001, null),
                Arguments.of(250, "a".repeat(501))
            )
    }
}
