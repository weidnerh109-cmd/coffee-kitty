package de.seuhd.campuscoffee.domain.implementation

import de.seuhd.campuscoffee.domain.exceptions.ValidationException
import de.seuhd.campuscoffee.domain.model.Payment
import de.seuhd.campuscoffee.domain.model.User
import de.seuhd.campuscoffee.domain.ports.api.PaymentService
import de.seuhd.campuscoffee.domain.ports.data.BalanceDataService
import de.seuhd.campuscoffee.domain.ports.data.PaymentDataService
import de.seuhd.campuscoffee.domain.ports.data.UserDataService
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.util.UUID

/**
 * The domain implementation of [PaymentService]
 */
@Service
class PaymentServiceImpl(
    private val paymentDataService: PaymentDataService,
    private val userDataService: UserDataService,
    private val balanceDataService: BalanceDataService,
    private val domainValidator: DomainValidator
) : PaymentService {
    @Transactional
    override fun recordDeposit(
        userId: UUID,
        amountCents: Int,
        note: String?,
        actingUser: User
    ): Payment {
        requireAdmin(actingUser, "raises the balance of the user")
        val user = userDataService.getById(userId)

        if (amountCents < Payment.MIN_DEPOSIT_CENTS) {
            throw ValidationException("Amount cannot be less than ${Payment.MIN_DEPOSIT_CENTS} cents")
        }
        if (amountCents > Payment.MAX_DEPOSIT_CENTS) {
            throw ValidationException("Amount cannot be more than ${Payment.MAX_DEPOSIT_CENTS} cents")
        }

        var payment =
            Payment(
                user = user,
                amountCents = amountCents,
                note = note?.trim()?.ifEmpty { null }
            )
        domainValidator.requireValid(payment)
        payment = paymentDataService.upsert(payment)

        balanceDataService.raiseBalance(userId, amountCents)
        balanceDataService.raiseKittyBalance(amountCents)
        return payment
    }
}
