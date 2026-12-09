package com.wiremit.transfers.transfer;

import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.net.URI;
import java.util.List;

@RestController
public class TransferController {

    private final TransferService transferService;

    public TransferController(TransferService transferService) {
        this.transferService = transferService;
    }

    @PostMapping("/transfers")
    public ResponseEntity<TransferResponse> create(@Valid @RequestBody CreateTransferRequest request) {
        TransferResponse created = transferService.create(request);
        return ResponseEntity
                .created(URI.create("/transfers/" + created.id()))
                .body(created);
    }

    @GetMapping("/transfers/{id}")
    public TransferResponse getById(@PathVariable Long id) {
        return transferService.getById(id);
    }

    @PatchMapping("/transfers/{id}/cancel")
    public TransferResponse cancel(@PathVariable Long id) {
        return transferService.cancel(id);
    }

    @GetMapping("/customers/{customerId}/transfers")
    public List<TransferResponse> listForCustomer(
            @PathVariable Long customerId,
            @RequestParam(required = false) TransferStatus status) {
        return transferService.listForCustomer(customerId, status);
    }
}