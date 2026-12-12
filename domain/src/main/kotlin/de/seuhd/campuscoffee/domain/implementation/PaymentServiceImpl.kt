package de.seuhd.campuscoffee.domain.implementation

import de.seuhd.campuscoffee.domain.model.Payment
import de.seuhd.campuscoffee.domain.model.User
import de.seuhd.campuscoffee.domain.ports.api.PaymentService
import de.seuhd.campuscoffee.domain.ports.data.BalanceDataService
import de.seuhd.campuscoffee.domain.ports.data.CoffeeConsumptionDataService
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.util.UUID

/**
 * The domain implementation of [PaymentService]
 */
@Service
class PaymentServiceImpl(
    private val coffeeConsumptionDataService: CoffeeConsumptionDataService,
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
        val current = coffeeConsumptionDataService.getByUserIdForUpdate(userId)
        val payment =
            Payment(
                user = current.user,
                amountCents = amountCents,
            )
        domainValidator.requireValid(payment)

        balanceDataService.raiseBalance(userId, amountCents)
        balanceDataService.raiseKittyBalance(amountCents)
        return payment
    }
}
