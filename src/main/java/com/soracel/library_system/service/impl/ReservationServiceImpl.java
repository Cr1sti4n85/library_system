package com.soracel.library_system.service.impl;

import com.soracel.library_system.common.formatter.DateTimeFormat;
import com.soracel.library_system.common.pagination.PaginationUtil;
import com.soracel.library_system.domain.BookLoanStatus;
import com.soracel.library_system.domain.EmailType;
import com.soracel.library_system.domain.ReservationStatus;
import com.soracel.library_system.domain.UserRole;
import com.soracel.library_system.exception.*;
import com.soracel.library_system.mapper.ReservationMapper;
import com.soracel.library_system.model.*;
import com.soracel.library_system.payload.dto.ReservationDTO;
import com.soracel.library_system.payload.request.ReservationRequest;
import com.soracel.library_system.payload.response.PageResponse;
import com.soracel.library_system.repository.BookRepository;
import com.soracel.library_system.repository.ReservationRepository;
import com.soracel.library_system.service.EmailService;
import com.soracel.library_system.service.ReservationService;
import com.soracel.library_system.service.UserService;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.Optional;

@Service
@RequiredArgsConstructor
public class ReservationServiceImpl implements ReservationService {

    private final ReservationRepository reservationRepository;
    private final UserService  userService;
    private final BookRepository bookRepository;
    private final EmailService  emailService;
    private final DateTimeFormat dateTimeFormatter;

    @Override
    public ReservationDTO createReservation(ReservationRequest request) {
        User user = userService.getCurrentUserEntity();
        return createReservationForUser(request, user.getId());
    }

    @Transactional
    public ReservationDTO createReservationForUser(ReservationRequest request, Long userId) {

        User user = userService.getUserById(userId);

        //check if user already has the book
        Optional<BookLoan> bookLoan = user.getBookLoans().stream()
                .filter(bl -> bl.getBook().getId().equals(request.getBookId())
                                            && (bl.getStatus() == BookLoanStatus.CHECKED_OUT
                                            || bl.getStatus() == BookLoanStatus.OVERDUE))
                .findFirst();

        if (bookLoan.isPresent()) {
            throw new LoanException("El usuario ya tiene préstamo activo asociado al libro.");
        }

        //check if user has active subscription
        Subscription activeSub = user.getSubscriptions()
                                .stream()
                                .filter(sub -> sub.getIsActive() == true)
                                .findFirst()
                                .orElseThrow(() -> new SubscriptionException("No tiene suscripciones activas."));


        //check book exists
        Book existingBook = bookRepository.findById(request.getBookId())
                .orElseThrow(() -> new BookException("El libro no está disponible"));

        if (reservationRepository.hasActiveReservation(userId, request.getBookId())){
            throw new ReservationException("Ya tienes reservado este libro");
        }

        //check availability of book
        if (existingBook.getAvailableCopies() > 0){
            throw new ReservationException("El libro ya está disponible");
        }

        //check reservation limit based on plan
        long activeReservations = reservationRepository.countActiveReservationsByUser(userId);
        long reservationLimit = activeSub.getPlan().getMaxReservationLimit();

        if (activeReservations == reservationLimit){
            throw new ReservationException("Has llegado al límite de tus reservaciones: " + reservationLimit);
        }

        //create reservation
        Reservation newReservation = Reservation.builder()
                .user(user)
                .book(existingBook)
                .reservedAt(LocalDateTime.now())
                .notes(request.getNotes())
                .build();

        //queue
        int pendingCount = reservationRepository.countPendingReservationsByBook(existingBook.getId());

        newReservation.setQueuePosition(pendingCount + 1);

        existingBook.addReservation(newReservation);

        bookRepository.save(existingBook);

        return ReservationMapper.toDTO(newReservation);
    }

    @Override
    public ReservationDTO changeReservationStatus(Long reservationId, ReservationStatus status) {
        return switch (status){
            case FULFILLED -> fulfillReservation(reservationId);
            case CANCELED -> cancelReservation(reservationId);
            default -> throw new ReservationException("Valor incorrecto para el parámetro 'status'");
        };
    }

    @Transactional
    public ReservationDTO cancelReservation(Long reservationId) {

        Reservation reservation = reservationRepository.findById(reservationId)
                .orElseThrow(() -> new ReservationException("El id de reservación proporcionado no es correcto"));

        //verify user owns the reservation
        User user = userService.getCurrentUserEntity();
        if(!reservation.getUser().getId().equals(user.getId()) && user.getRole() != UserRole.ADMIN){
            throw new ForbiddenUserException("No tienes permiso para cancelar esta reservación.");
        }

        if (!reservation.canBeCancelled()){
            throw new ReservationException("La reservación expiró, ya se canceló o ya obtuviste el préstamo asociado.");
        }

        reservation.setStatus(ReservationStatus.CANCELED);
        reservation.setCancelledAt(LocalDateTime.now());
        reservation.setQueuePosition(null);
        Reservation  savedReservation = reservationRepository.save(reservation);

        //get book to reorganize its reservation queue
        Long bookId = reservation.getBook().getId();
        reorganizeReservationQueue(bookId);

        return ReservationMapper.toDTO(savedReservation);
    }

    @Transactional

    @Scheduled(cron = "* * 7 * * *")
    public void expireReservation() {
        LocalDateTime now = LocalDateTime.now();
        LocalDateTime threeDaysAgo = now.minusDays(3);
        List<Reservation> reservations = reservationRepository.findExpiredReservations(now, threeDaysAgo);

        if (!reservations.isEmpty()){
            for(Reservation reservation : reservations){

                if (reservation.getStatus() == ReservationStatus.FULFILLED && !reservation.isCheckoutCompleted()){
                    reservation.setStatus(ReservationStatus.EXPIRED);
                    reservationRepository.save(reservation);
                } else if (reservation.getStatus() == ReservationStatus.AVAILABLE) {
                    reservation.setStatus(ReservationStatus.EXPIRED);
                    reservationRepository.save(reservation);
                }

            }

        }
    }

    @Transactional
    public void makeReservationAvailable(Book book) {
        Reservation firstReservationInQueue = reservationRepository
                .findByBookIdAndStatusOrderByQueuePositionAsc(book.getId(), ReservationStatus.PENDING)
                .stream().findFirst().orElse(null);
        if (firstReservationInQueue != null){
            updateAvailability(firstReservationInQueue);
            reorganizeReservationQueue(book.getId());

            String recipient = firstReservationInQueue.getUser().getEmail();

            String availableUntil = dateTimeFormatter
                                    .formatDateTimeForUser(firstReservationInQueue.getAvailableUntil(),
                                    firstReservationInQueue.getUser().getTimeZone());

            emailService.registerEmailData(recipient, EmailType.RESERVATION_AVAILABLE, Map.of(
                                                "name", firstReservationInQueue.getUser().getFullName(),
                                                "bookTitle",  book.getTitle(),
                                                "availableUntil", availableUntil,
                                                "link", "https://library-system.com.mx/reservaciones"));
        }

    }

    private void updateAvailability(Reservation reservation) {
        reservation.setStatus(ReservationStatus.AVAILABLE);
        reservation.setAvailableAt(LocalDateTime.now());
        reservation.setQueuePosition(null);
        reservation.setAvailableUntil(LocalDateTime.now().plusHours(1));
        reservationRepository.save(reservation);
    }

    @Transactional(noRollbackFor = ReservationException.class)
    public ReservationDTO fulfillReservation(Long reservationId) {

        Reservation reservation = reservationRepository.findById(reservationId)
                .orElseThrow(() -> new ReservationException("No existe reserva con ese id"));

        if (reservation.getStatus() ==  ReservationStatus.FULFILLED){
            throw new ReservationException("Ya realizaste el proceso con esta reservación");
        }

        if (reservation.getStatus() == ReservationStatus.PENDING) {
            throw new ReservationException("Tu reservación aún está en estado pendiente");
        }

        if (reservation.hasExpired()) {
            reservation.setStatus(ReservationStatus.EXPIRED);
            reservationRepository.save(reservation);
            throw new ReservationException("El tiempo de reservación ha expirado");
        };

        if (reservation.getBook().getAvailableCopies() == 0){
            throw new ReservationException("No hay copias disponibles para préstamo");
        }

        reservation.setStatus(ReservationStatus.FULFILLED);
        reservation.setFulfilledAt(LocalDateTime.now());
        reservation.setQueuePosition(null);

        Reservation savedReservation = reservationRepository.save(reservation);

        reorganizeReservationQueue(savedReservation.getBook().getId());

        return ReservationMapper.toDTO(savedReservation);
    }

    @Override
    public PageResponse<ReservationDTO> getMyReservations(ReservationStatus status,
                                                          int page, int size, String sortBy, String sortDirection) {
        User user = userService.getCurrentUserEntity();
        return searchReservations(user.getId(), status, page, size, null, sortBy, sortDirection);
    }

    @Override
    public PageResponse<ReservationDTO> searchReservations(Long userId, ReservationStatus status,
                                                           int page, int size,
                                                           Long bookId, String sortBy, String sortDirection) {

        Pageable pageable = PaginationUtil.createPageable(page, size, sortBy, sortDirection);

        Page<Reservation> reservationPage = reservationRepository
                                            .searchReservationWithFilters(
                                                    userId,
                                                    bookId,
                                                    status,
                                                    pageable);
        return PaginationUtil.convertToPageResponse(reservationPage, ReservationMapper::toDTO);
    }


    @Override
    public void updateFulfilledReservation(Long reservationId, Long userId, Long bookId) {
        Reservation reservation = reservationRepository.findByIdAndUserIdAndBookId(reservationId, userId, bookId)
                .orElseThrow(() -> new ReservationException("No existe esa reservación asociada al usuario"));

        if (reservation.getStatus() != ReservationStatus.FULFILLED) {
            throw new ReservationException("Tu proceso de reserva aún no está completo o ya expiró");
        }
        if (reservation.isCheckoutCompleted())
            throw new ReservationException("Ya se realizó el préstamo de esta reserva");
        reservation.setCheckoutCompleted(true);
        reservationRepository.save(reservation);
    }

    @Override
    public void checkFulfilledReservationsForBook(Book book, Long userId){
        List<Reservation> reservationList = reservationRepository
                .findFulfilledReservationsForOtherUsers(book.getId(), userId, ReservationStatus.FULFILLED);

        if (reservationList.size() == book.getAvailableCopies()){
            throw new ReservationException("El libro ya está reservado");
        }

    }

    private void reorganizeReservationQueue(Long bookId) {
        List<Reservation> reservations = reservationRepository
                .findByBookIdAndStatusOrderByQueuePositionAsc(
                        bookId,
                        ReservationStatus.PENDING);
        if (!reservations.isEmpty()){
            for (int i = 0; i < reservations.size(); i++) {
                Reservation reservation = reservations.get(i);
                reservation.setQueuePosition(i + 1);
            }
            reservationRepository.saveAll(reservations);
        }

    }
}
