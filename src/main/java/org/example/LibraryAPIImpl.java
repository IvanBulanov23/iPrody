package org.example;
import db.DataBaseConnection;
import java.time.LocalDate;
import java.sql.*;
import java.util.ArrayList;
import java.util.List;

public class LibraryAPIImpl implements LibraryAPI {
    @Override
    public Book addBook(Book book) {
        String sql = "INSERT INTO library.books (title, author, published_year, genre) VALUES (?, ?, ?, ?) RETURNING book_id";
        try (Connection conn = DataBaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setString(1, book.getTitle());
            stmt.setString(2, book.getAuthor());
            stmt.setInt(3, book.getPublishedYear());
            stmt.setString(4, book.getGenre());
            try (ResultSet rs = stmt.executeQuery()) {
                if (rs.next()) {
                    book.setBookId(rs.getLong(1));
                }
            }
            book.setStatus("returned");
            return book;
        } catch (SQLException e) {
            throw new RuntimeException("Ошибка при добавлении книги", e);
        }
    }

    @Override
    public Book updateBorrowStatus(Long borrowId, String newStatus) {
        BorrowedBook borrow = findBorrowRecord(borrowId);
        LocalDate returnDate = "returned".equalsIgnoreCase(newStatus) ? LocalDate.now() : null;
        String sql = "UPDATE library.borrowed_books SET status = ?, return_date = ? WHERE borrow_id = ?";

        try (Connection conn = DataBaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setString(1, newStatus);
            setDateOrNull(ps, 2, returnDate);
            ps.setLong(3, borrowId);
            ps.executeUpdate();

        } catch (SQLException e) {
            throw new RuntimeException("Ошибка при обновлении статуса", e);
        }

        return findBookById(borrow.getBookId());
    }

    @Override
    public Reader addReader(Reader reader) {
        String sql = "INSERT INTO library.readers (name, email, phone) VALUES (?, ?, ?) RETURNING reader_id";

        try (Connection conn = DataBaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setString(1, reader.getName());
            ps.setString(2, reader.getEmail());
            ps.setString(3, reader.getPhone());

            ResultSet rs = ps.executeQuery();
            rs.next();
            reader.setReaderId(rs.getLong("reader_id"));

        } catch (SQLException e) {
            throw new RuntimeException("Ошибка при добавлении читателя", e);
        }
        return reader;
    }

    @Override
    public List<OccupiedBook> getAllOccupiedBooks() {
        List<OccupiedBook> result = new ArrayList<>();

        String sql = """
                SELECT b.book_id, b.title, b.author, b.published_year, b.genre,
                       r.reader_id, r.name, r.email, r.phone,
                       bb.borrow_date
                FROM library.borrowed_books bb
                JOIN library.books b ON bb.book_id = b.book_id
                JOIN library.readers r ON bb.reader_id = r.reader_id
                WHERE bb.status = 'borrowed'
                """;

        try (Connection conn = DataBaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {

            while (rs.next()) {
                Book book = extractBook(rs);
                Reader reader = extractReader(rs);
                LocalDate borrowDate = rs.getDate("borrow_date").toLocalDate();
                result.add(new OccupiedBook(book, reader, borrowDate));
            }

        } catch (SQLException e) {
            throw new RuntimeException("Ошибка при получении занятых книг", e);
        }
        return result;
    }

    @Override
    public Reader updateReader(Long readerId, Reader updated) {
        String sql = "UPDATE library.readers SET name = ?, email = ?, phone = ? WHERE reader_id = ?";

        try (Connection conn = DataBaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setString(1, updated.getName());
            ps.setString(2, updated.getEmail());
            ps.setString(3, updated.getPhone());
            ps.setLong(4, readerId);
            ps.executeUpdate();

            updated.setReaderId(readerId);

        } catch (SQLException e) {
            throw new RuntimeException("Ошибка при обновлении читателя", e);
        }
        return updated;
    }

    @Override
    public List<Book> filterBooksByStatus(String status) {
        List<Book> result = new ArrayList<>();

        String sql = """
                SELECT DISTINCT b.book_id, b.title, b.author, b.published_year, b.genre
                FROM library.books b
                JOIN library.borrowed_books bb ON b.book_id = bb.book_id
                WHERE bb.status = ?
                """;

        try (Connection conn = DataBaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setString(1, status);

            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    result.add(extractBook(rs));
                }
            }

        } catch (SQLException e) {
            throw new RuntimeException("Ошибка при фильтрации книг", e);
        }
        return result;
    }

    @Override
    public List<Book> findBooksBorrowedAfterDate(LocalDate date) {
        List<Book> result = new ArrayList<>();

        String sql = """ 
                SELECT DISTINCT b.book_id, b.title, b.author, b.published_year, b.genre
                FROM library.books b
                JOIN library.borrowed_books bb ON b.book_id = bb.book_id
                WHERE bb.status = 'borrowed' AND bb.borrow_date > ?
                """;

        try (Connection conn = DataBaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setDate(1, Date.valueOf(date));

            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    result.add(extractBook(rs));
                }
            }

        } catch (SQLException e) {
            throw new RuntimeException("Ошибка при поиске книг", e);
        }
        return result;
    }

    private BorrowedBook findBorrowRecord(Long borrowId) {
        String sql = "SELECT * FROM library.borrowed_books WHERE borrow_id = ?";

        try (Connection conn = DataBaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setLong(1, borrowId);

            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    BorrowedBook bb = new BorrowedBook();
                    bb.setBorrowId(rs.getLong("borrow_id"));
                    bb.setBookId(rs.getLong("book_id"));
                    bb.setReaderId(rs.getLong("reader_id"));
                    bb.setBorrowDate(rs.getDate("borrow_date").toLocalDate());
                    Date rd = rs.getDate("return_date");
                    bb.setReturnDate(rd != null ? rd.toLocalDate() : null);
                    bb.setStatus(rs.getString("status"));
                    return bb;
                }
            }

        } catch (SQLException e) {
            throw new RuntimeException("Ошибка при поиске записи о выдаче", e);
        }
        throw new IllegalArgumentException("Запись о выдаче с id=" + borrowId + " не найдена");
    }

    private Book findBookById(Long bookId) {
        String sql = "SELECT * FROM library.books WHERE book_id = ?";

        try (Connection conn = DataBaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setLong(1, bookId);

            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return extractBook(rs);
                }
            }

        } catch (SQLException e) {
            throw new RuntimeException("Ошибка при поиске книги", e);
        }
        throw new IllegalArgumentException("Книга с id=" + bookId + " не найдена");
    }

    private Book extractBook(ResultSet rs) throws SQLException {
        Book book = new Book();
        book.setBookId(rs.getLong("book_id"));
        book.setTitle(rs.getString("title"));
        book.setAuthor(rs.getString("author"));

        int year = rs.getInt("published_year");
        book.setPublishedYear(rs.wasNull() ? null : year);

        book.setGenre(rs.getString("genre"));
        return book;
    }

    private Reader extractReader(ResultSet rs) throws SQLException {
        Reader reader = new Reader();
        reader.setReaderId(rs.getLong("reader_id"));
        reader.setName(rs.getString("name"));
        reader.setEmail(rs.getString("email"));
        reader.setPhone(rs.getString("phone"));
        return reader;
    }

    private void setDateOrNull(PreparedStatement ps, int idx, LocalDate value)
            throws SQLException {
        if (value == null) {
            ps.setNull(idx, Types.DATE);
        } else {
            ps.setDate(idx, Date.valueOf(value));
        }
    }
}