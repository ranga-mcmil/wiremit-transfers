package com.wiremit.transfers.transfer;

import com.wiremit.transfers.customer.CustomerRepository;
import com.wiremit.transfers.error.BadRequestException;
import com.wiremit.transfers.error.ConflictException;
import com.wiremit.transfers.error.NotFoundException;
import com.wiremit.transfers.recipient.RecipientRepository;

import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class TransferService {

    private final TransferRepository transfers;
    private final CustomerRepository customers;
    private final RecipientRepository recipients;

    public TransferService(TransferRepository transfers,
                           CustomerRepository customers,
                           RecipientRepository recipients) {
        this.transfers = transfers;
        this.customers = customers;
        this.recipients = recipients;
    }

    @Transactional
    public TransferResponse create(CreateTransferRequest request) {
        Long customerId = request.customerId();
        Long recipientId = request.recipientId();

        if (!customers.existsById(customerId)) {
            throw new BadRequestException("Customer " + customerId + " does not exist");
        }
        if (!recipients.existsByIdAndCustomerId(recipientId, customerId)) {
            throw new BadRequestException(
                    "Recipient " + recipientId + " does not exist or does not belong to customer " + customerId);
        }

        long amountCents = Money.toCents(request.amount());
        long feeCents = FeeCalculator.calculateFeeCents(amountCents);

        Transfer saved = transfers.save(new Transfer(customerId, recipientId, amountCents, feeCents));
        return TransferResponse.from(saved);
    }

    @Transactional(readOnly = true)
    public TransferResponse getById(Long id) {
        return TransferResponse.from(findOrThrow(id));
    }

    @Transactional
    public TransferResponse cancel(Long id) {
        int updated = transfers.updateStatusIfCurrent(
                id, TransferStatus.PENDING, TransferStatus.CANCELLED);

        Transfer transfer = findOrThrow(id);   // 404 if the transfer never existed

        if (updated == 0) {
            throw new ConflictException("Transfer " + id
                    + " cannot be cancelled because its status is " + transfer.getStatus());
        }
        return TransferResponse.from(transfer);
    }

    @Transactional(readOnly = true)
    public List<TransferResponse> listForCustomer(Long customerId, TransferStatus status) {
        if (!customers.existsById(customerId)) {
            throw new NotFoundException("Customer " + customerId + " not found");
        }

        List<Transfer> found = (status == null)
                ? transfers.findByCustomerIdOrderByCreatedAtDesc(customerId)
                : transfers.findByCustomerIdAndStatusOrderByCreatedAtDesc(customerId, status);

        return found.stream().map(TransferResponse::from).toList();
    }

    private Transfer findOrThrow(Long id) {
        return transfers.findById(id)
                .orElseThrow(() -> new NotFoundException("Transfer " + id + " not found"));
    }
}