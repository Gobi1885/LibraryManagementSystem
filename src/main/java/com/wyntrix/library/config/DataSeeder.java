package com.wyntrix.library.config;

import com.wyntrix.library.domain.Book;
import com.wyntrix.library.domain.Loan;
import com.wyntrix.library.domain.Role;
import com.wyntrix.library.domain.User;
import com.wyntrix.library.repository.BookRepository;
import com.wyntrix.library.repository.LoanRepository;
import com.wyntrix.library.repository.UserRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;

import java.time.LocalDate;
import java.util.List;

/** Fills an empty database with sample library data so the UI is usable on first run. */
@Component
public class DataSeeder implements CommandLineRunner {

    private static final Logger log = LoggerFactory.getLogger(DataSeeder.class);

    private final BookRepository books;
    private final UserRepository users;
    private final LoanRepository loans;

    public DataSeeder(BookRepository books, UserRepository users, LoanRepository loans) {
        this.books = books;
        this.users = users;
        this.loans = loans;
    }

    @Override
    public void run(String... args) {
        if (books.count() > 0 || users.count() > 0) {
            return;
        }

        List<Book> savedBooks = List.of(
                book("Clean Code", "Robert C. Martin", "9780132350884", "Technology", "Prentice Hall", 2008, 4,
                        "A handbook of agile software craftsmanship."),
                book("The Pragmatic Programmer", "Andrew Hunt & David Thomas", "9780201616224", "Technology",
                        "Addison-Wesley", 1999, 3, "Your journey to mastery, from journeyman to master."),
                book("Effective Java", "Joshua Bloch", "9780134685991", "Technology", "Addison-Wesley", 2018, 2,
                        "Best practices for the Java platform, third edition."),
                book("Atomic Habits", "James Clear", "9780735211292", "Self Development", "Avery", 2018, 5,
                        "Tiny changes, remarkable results."),
                book("Sapiens", "Yuval Noah Harari", "9780062316097", "History", "Harper", 2015, 3,
                        "A brief history of humankind."),
                book("The Alchemist", "Paulo Coelho", "9780061122415", "Fiction", "HarperOne", 1993, 4,
                        "A fable about following your dream."),
                book("Deep Work", "Cal Newport", "9781455586691", "Productivity", "Grand Central", 2016, 2,
                        "Rules for focused success in a distracted world."),
                book("Introduction to Algorithms", "Thomas H. Cormen", "9780262046305", "Technology", "MIT Press",
                        2022, 2, "The comprehensive reference on algorithms, fourth edition."));

        List<Book> persistedBooks = books.saveAll(savedBooks);

        User aarav = user("Aarav Sharma", "aarav.sharma@example.com", "+91 98765 43210", Role.MEMBER, 220);
        User priya = user("Priya Menon", "priya.menon@example.com", "+91 91234 56780", Role.MEMBER, 150);
        User daniel = user("Daniel Roy", "daniel.roy@example.com", "+44 7700 900123", Role.LIBRARIAN, 400);
        User sofia = user("Sofia Alvarez", "sofia.alvarez@example.com", "+34 612 345 678", Role.MEMBER, 60);
        List<User> persistedUsers = users.saveAll(List.of(aarav, priya, daniel, sofia));

        LocalDate today = LocalDate.now();
        seedLoan(persistedBooks.get(0), persistedUsers.get(0), today.minusDays(10), today.plusDays(4));
        seedLoan(persistedBooks.get(3), persistedUsers.get(1), today.minusDays(25), today.minusDays(11));
        seedLoan(persistedBooks.get(5), persistedUsers.get(3), today.minusDays(18), today.minusDays(4));
        seedLoan(persistedBooks.get(6), persistedUsers.get(0), today.minusDays(3), today.plusDays(11));

        log.info("Seeded library demo data: {} books, {} users", persistedBooks.size(), persistedUsers.size());
    }

    private Book book(String title, String author, String isbn, String category, String publisher,
                      int year, int copies, String description) {
        Book book = new Book();
        book.setTitle(title);
        book.setAuthor(author);
        book.setIsbn(isbn);
        book.setCategory(category);
        book.setPublisher(publisher);
        book.setPublishedYear(year);
        book.setTotalCopies(copies);
        book.setAvailableCopies(copies);
        book.setDescription(description);
        return book;
    }

    private User user(String name, String email, String phone, Role role, int joinedDaysAgo) {
        User user = new User();
        user.setName(name);
        user.setEmail(email);
        user.setPhone(phone);
        user.setRole(role);
        user.setJoinedOn(LocalDate.now().minusDays(joinedDaysAgo));
        return user;
    }

    private void seedLoan(Book book, User user, LocalDate borrowedOn, LocalDate dueOn) {
        loans.save(new Loan(book, user, borrowedOn, dueOn));
        book.setAvailableCopies(Math.max(0, book.getAvailableCopies() - 1));
        books.save(book);
    }
}
