package com.soracel.library_system.controller;

import com.soracel.library_system.domain.FineStatus;
import com.soracel.library_system.domain.FineType;
import com.soracel.library_system.domain.ReservationStatus;
import com.soracel.library_system.payload.dto.*;
import com.soracel.library_system.payload.request.*;
import com.soracel.library_system.payload.response.ApiResponse;
import com.soracel.library_system.payload.response.PageResponse;
import com.soracel.library_system.payments.PaymentService;
import com.soracel.library_system.service.*;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequiredArgsConstructor
@RequestMapping("/api/admin")
public class AdminController {

    private final BookService bookService;
    private final GenreService genreService;
    private final UserService userService;
    private final SubscriptionPlanService subscriptionPlanService;
    private final SubscriptionService subscriptionService;
    private final PaymentService paymentService;
    private final BookLoanService bookLoanService;
    private final FineService fineService;
    private final ReservationService reservationService;

    //USERS
    @GetMapping("/users")
    public ResponseEntity<List<UserDTO>> getAllUsers() {
        return ResponseEntity.ok(userService.getAllUsers());
    }

    //BOOKS
    @PostMapping("/books")
    public ResponseEntity<BookDTO> createBook(@Valid @RequestBody BookDTO bookDTO) {
        BookDTO createdBook = bookService.createBook(bookDTO);
        return ResponseEntity.status(HttpStatus.CREATED).body(createdBook);
    }

    @PostMapping("/books/bulk")
    public ResponseEntity<List<BookDTO>> createBooks(@Valid @RequestBody List<BookDTO> booksDTO) {
        List<BookDTO> createdBooks = bookService.createBooksBulk(booksDTO);
        return ResponseEntity.status(HttpStatus.CREATED).body(createdBooks);
    }

    @PutMapping("/books/{id}")
    public ResponseEntity<BookDTO> updateBook(@PathVariable Long id, @Valid @RequestBody BookDTO bookDTO) {
        BookDTO updatedBook = bookService.updateBook(id, bookDTO);
        return ResponseEntity.status(HttpStatus.OK).body(updatedBook);
    }

    @DeleteMapping("/books/{id}")
    public ResponseEntity<Void> deleteBook(@PathVariable Long id) {
        bookService.deleteBook(id);
        return ResponseEntity.noContent().build();
    }

    @DeleteMapping("/books/{id}/permanent")
    public ResponseEntity<Void> deleteBookPermanently(@PathVariable Long id) {
        bookService.hardDeleteBook(id);
        return ResponseEntity.noContent().build();
    }

    //GENRES

    @PostMapping("/genres")
    public ResponseEntity<GenreDTO> addGenre(@Valid @RequestBody GenreDTO genre) {
        GenreDTO createdGenre = genreService.createGenre(genre);

        return ResponseEntity.status(HttpStatus.CREATED).body(createdGenre);
    }

    @PutMapping("/genres/{genreId}")
    public ResponseEntity<GenreDTO> updateGenre(@PathVariable Long genreId,
                                                @Valid @RequestBody GenreDTO genre) {

        GenreDTO updatedGenre = genreService.updateGenre(genreId, genre);
        return ResponseEntity.status(HttpStatus.OK).body(updatedGenre);
    }

    @DeleteMapping("/genres/{genreId}")
    public ResponseEntity<Void> deleteGenre(@PathVariable Long genreId) {
        genreService.deleteGenre(genreId);
        return ResponseEntity.noContent().build();
    }

    @DeleteMapping("/genres/{genreId}/permanent")
    public ResponseEntity<Void> hardDeleteGenre(@PathVariable Long genreId) {
        genreService.hardDeleteGenre(genreId);
        return ResponseEntity.noContent().build();
    }

    //SUBSCRIPTION PLANS
    @PostMapping("/subscription-plans")
    public ResponseEntity<SubscriptionPlanDTO> createSubscriptionPlan(@Valid  @RequestBody SubscriptionPlanDTO dto) {
        SubscriptionPlanDTO planDto = subscriptionPlanService.createSubscriptionPlan(dto);
        return ResponseEntity.status(HttpStatus.CREATED).body(planDto);
    }

    @PutMapping("/subscription-plans/{planId}")
    public ResponseEntity<SubscriptionPlanDTO> updateSubscriptionPlan(
            @PathVariable Long planId,
            @Valid  @RequestBody SubscriptionPlanDTO dto) {
        SubscriptionPlanDTO planDto = subscriptionPlanService.updateSubscriptionPlan(planId, dto);
        return ResponseEntity.ok(planDto);

    }

    @DeleteMapping("/subscription-plans/{planId}")
    public ResponseEntity<Void> deleteSubscriptionPlan(@PathVariable Long planId) {
        subscriptionPlanService.deleteSubscriptionPlan(planId);
        return ResponseEntity.noContent().build();
    }

    //SUBSCRIPTIONS
    @GetMapping("/subscriptions")
    public ResponseEntity<List<SubscriptionDTO>> getAllSubscriptions() {
        int page = 0;
        int size = 10;
        Pageable pageable = PageRequest.of(page, size);
        List<SubscriptionDTO> dtoList = subscriptionService.getAllSubscriptions(pageable);
        return ResponseEntity.status(HttpStatus.OK).body(dtoList);
    }

    @GetMapping("/subscriptions/deactivate-expired")
    public ResponseEntity<ApiResponse> deactivateExpiredSubscriptions(){
        subscriptionService.deactivateExpiredSubscriptions();
        ApiResponse resp = ApiResponse.builder()
                .message("Las subscripciones que han expirado han sido desactivadas")
                .status(true)
                .build();
        return ResponseEntity.status(HttpStatus.OK).body(resp);
    }

    //PAYMENTS
    @GetMapping("/payments")
    public ResponseEntity<Page<PaymentDTO>> getAllPayments(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size,
            @RequestParam(defaultValue = "createdAt")String sortBy,
            @RequestParam(defaultValue = "DESC") String sortDirection
    ) {
        Sort sort = sortDirection.equalsIgnoreCase("DESC")
                ? Sort.by(sortBy).descending()
                : Sort.by(sortBy).ascending();

        Pageable pageable = PageRequest.of(page, size, sort);
        Page<PaymentDTO> payments = paymentService.getAllPayments(pageable);
        return ResponseEntity.ok(payments);

    }

    //LOANS
    @GetMapping("/loans")
    public ResponseEntity<PageResponse<BookLoanDTO>>  getLoans(@Valid @RequestBody BookLoanSearchRequest request) {

        PageResponse<BookLoanDTO> bookLoans = bookLoanService.getBookLoans(request);
        return ResponseEntity.status(HttpStatus.OK).body(bookLoans);
    }

    @PostMapping("/loans/users/{userId}/checkouts")
    public ResponseEntity<BookLoanDTO>  checkoutBookForUser(@PathVariable Long userId,
                                                            @Valid @RequestBody CheckoutRequest request) {
        BookLoanDTO bookLoanDTO = bookLoanService.checkoutBookForUser(userId, request);
        return ResponseEntity.status(HttpStatus.CREATED).body(bookLoanDTO);
    }

    @PutMapping("/loans/checkins")
    public ResponseEntity<BookLoanDTO>  checkinBook(@Valid @RequestBody CheckinRequest request) {
        BookLoanDTO bookLoanDTO = bookLoanService.checkinBook(request);
        return ResponseEntity.status(HttpStatus.CREATED).body(bookLoanDTO);
    }

//    @PutMapping("/loans/overdue-loans")
//    public ResponseEntity<Map<String, Integer>> updateOverdueBookLoans(){
//        int updateCount = bookLoanService.updateOverdueBookLoan();
//        return ResponseEntity.status(HttpStatus.OK).body(Map.of(
//                "updateCount", updateCount
//        ));
//    }

    @PutMapping("/fines")
    public ResponseEntity<FineDTO> waiveFine(@Valid @RequestBody WaiveFineRequest request) {
        FineDTO dto = fineService.waiveFine(request);
        return  ResponseEntity.status(HttpStatus.OK).body(dto);
    }

    @GetMapping("/fines")
    public ResponseEntity<PageResponse<FineDTO>> getFines(@RequestParam(required = false) FineStatus status,
                                                    @RequestParam(required = false) FineType type,
                                                  @RequestParam(required = false) Long userId,
                                                  @RequestParam(defaultValue = "0") int page,
                                                  @RequestParam(defaultValue = "20") int size) {

       PageResponse<FineDTO> fines = fineService.getAllFines(status, type, userId, page, size);
       return ResponseEntity.status(HttpStatus.OK).body(fines);
    }

    //RESERVATIONS
    @PostMapping("/reservations/users/{userId}")
    public ResponseEntity<ReservationDTO>  createReservation(
            @Valid @RequestBody ReservationRequest request,
            @PathVariable Long userId) {

        ReservationDTO dto = reservationService.createReservationForUser(request, userId);
        return ResponseEntity.status(HttpStatus.CREATED).body(dto);
    }

    @GetMapping("/reservations")
    public ResponseEntity<PageResponse<ReservationDTO>> searchReservations(
                                                                @RequestParam(required = false) ReservationStatus status,
                                                                @RequestParam(required = false) Boolean activeOnly,
                                                                @RequestParam(required = false) Long userId,
                                                                @RequestParam(required = false) Long bookId,
                                                                @RequestParam(defaultValue = "0") int page,
                                                                @RequestParam(defaultValue = "20") int size,
                                                                @RequestParam(defaultValue = "reservedAt") String sortBy,
                                                                @RequestParam(defaultValue = "DESC") String sortDirection

    ) {

        PageResponse<ReservationDTO> pageResponse = reservationService.searchReservations(
                                                                                            userId, status,
                                                                                            activeOnly, page,
                                                                                            size, bookId,
                                                                                            sortBy, sortDirection);
        return ResponseEntity.status(HttpStatus.OK).body(pageResponse);
    }


}
