package org.example;
import java.time.LocalDate;
import java.util.List;

public interface LibraryAPI {
    Book addBook(Book book);

    Book updateBorrowStatus(Long borrowId, String newStatus);

    Reader addReader(Reader reader);

    List<OccupiedBook> getAllOccupiedBooks();

    Reader updateReader(Long readerId, Reader updated);

    List<Book> filterBooksByStatus(String status);

    List<Book> findBooksBorrowedAfterDate(LocalDate date);
}
