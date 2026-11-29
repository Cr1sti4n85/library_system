package com.soracel.library_system.service;

import com.soracel.library_system.domain.FineStatus;
import com.soracel.library_system.domain.FineType;
import com.soracel.library_system.model.BookLoan;
import com.soracel.library_system.model.Fine;
import com.soracel.library_system.payload.dto.FineDTO;
import com.soracel.library_system.payload.request.WaiveFineRequest;
import com.soracel.library_system.payload.response.PageResponse;
import com.soracel.library_system.payments.CheckoutSession;

import java.math.BigDecimal;
import java.util.List;

public interface FineService {

    CheckoutSession payFine(Long fineId);

    FineDTO waiveFine(WaiveFineRequest request);

    List<FineDTO> getUserFines(FineStatus fineStatus, FineType fineType);

    PageResponse<FineDTO>  getAllFines(FineStatus  fineStatus, FineType fineType, Long userId, int page, int pageSize);

    List<Fine> findByUserId(Long id);

    void createFine(BookLoan bookLoan, FineType type, BigDecimal amount, FineStatus status,
                    String reason, String notes);

    void updateOverdueFine(BookLoan bookLoan);

}
