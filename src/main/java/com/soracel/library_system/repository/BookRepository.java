package com.soracel.library_system.repository;

import com.soracel.library_system.model.Book;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface BookRepository extends JpaRepository<Book, Long> {

    Optional<Book> findByIsbn(String isbn);

    boolean existsByIsbn(String isbn);

    @Query("SELECT b FROM Book b WHERE " +
            "( " +
            ":searchTerm IS NULL OR " +
            "lower(b.title) LIKE lower(concat ('%', :searchTerm, '%')) OR " +
            "lower(b.author) LIKE lower(concat ('%', :searchTerm, '%')) OR " +
            "lower(b.isbn) LIKE lower(concat ('%', :searchTerm, '%')) " +
            ") " +
            "AND (:genreId IS NULL OR b.genre.id = :genreId) " +
            "AND (:available IS NULL " +
            "OR (:available = TRUE AND b.availableCopies > 0)" +
            "OR (:available = FALSE AND b.availableCopies <= 0))" +
            "AND b.active=true")
    Page<Book> searchBooksWithFilters(
            @Param("searchTerm") String searchTerm,
            @Param("genreId") Long genreId,
            @Param("available") Boolean available,
            Pageable pageable
    );

    long countByActiveTrue();

    @Query("SELECT count(b) FROM Book b WHERE b.availableCopies>0 AND b.active=true")
    long countByAvailableBooks();

    @Query("""
    SELECT b FROM Reservation r
    JOIN r.book b
    WHERE b.availableCopies > 0
    AND r.status = 'PENDING'
    ORDER BY r.createdAt ASC
    """)
    List<Book> hasAvailableBookCopies();
}
