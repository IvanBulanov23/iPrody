package org.example;


import java.time.LocalDate;
import java.util.List;


public class Main {
    public static void main(String[] args) {
        LibraryAPIImpl libraryAPI = new LibraryAPIImpl();

        Book book = new Book("Отцы и дети", "Тургенев И. С.", 1860, "Роман");
        Book savedBook = libraryAPI.addBook(book);
        System.out.println("Добавлена книга: " + savedBook);

        Reader reader = new Reader("Алдонин Е. О.", "aldonin@example.com", "+79991234567");
        Reader addReader = libraryAPI.addReader(reader);
        System.out.println("Добавлен читатель: " + addReader);

        List<OccupiedBook> occupied = libraryAPI.getAllOccupiedBooks();
        System.out.println("\nЗанятые книги: " + occupied.size());
        occupied.forEach(System.out::println);

        List<Book> borrowedBooks = libraryAPI.filterBooksByStatus("borrowed");
        System.out.println("\nКниги в статусе 'borrowed':");
        borrowedBooks.forEach(System.out::println);

        List<Book> afterDate = libraryAPI.findBooksBorrowedAfterDate(LocalDate.of(2025, 12, 26));
        System.out.println("\nКниги, взятые после 26.12.2025:");
        afterDate.forEach(System.out::println);

        Reader updated = new Reader("Алдонин Е. О.", "aldonin.evgen@example.com", "+79991234567");
        Reader result = libraryAPI.updateReader(9l, updated);
        System.out.println("\nОбновлённый читатель: " + result);

         Book returned = libraryAPI.updateBorrowStatus(11L, "returned");
         System.out.println("Книга возвращена: " + returned);
    }
}