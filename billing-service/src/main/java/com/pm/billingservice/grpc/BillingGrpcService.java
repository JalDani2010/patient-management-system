package com.pm.billingservice.grpc;

import billing.BillingRequest;
import billing.BillingResponse;
import billing.BillingServiceGrpc.BillingServiceImplBase;
import io.grpc.Status;
import io.grpc.stub.StreamObserver;
import net.devh.boot.grpc.server.service.GrpcService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.UUID;

@GrpcService
public class BillingGrpcService extends BillingServiceImplBase {

    private static final Logger log = LoggerFactory.getLogger(BillingGrpcService.class);

    @Override
    public void createBillingAccount(
            BillingRequest billingRequest,
            StreamObserver<BillingResponse> responseObserver) {

        log.info("createBillingAccount request received: {}", billingRequest);

        try {

            // ✅ Validate input
            if (billingRequest.getPatientId() == null || billingRequest.getPatientId().isBlank()) {
                responseObserver.onError(
                        Status.INVALID_ARGUMENT
                                .withDescription("Patient ID is required")
                                .asRuntimeException()
                );
                return;
            }

            // ✅ Generate unique account ID
            String accountId = UUID.randomUUID().toString();

            // ✅ Build response
            BillingResponse response = BillingResponse.newBuilder()
                    .setAccountId(accountId)
                    .setStatus("ACTIVE")
                    .build();

            // ✅ Send response
            responseObserver.onNext(response);
            responseObserver.onCompleted();

            log.info("Billing account created successfully with ID: {}", accountId);

        } catch (Exception e) {

            log.error("Error while creating billing account", e);

            responseObserver.onError(
                    Status.INTERNAL
                            .withDescription("Failed to create billing account")
                            .asRuntimeException()
            );
        }
    }
}
