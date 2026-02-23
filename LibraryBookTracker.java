import java.io.*;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.*;

public class LibraryBookTracker {
    private static int validRecords = 0;
    private static int searchResults = 0;
    private static int booksAdded = 0;
    private static int errorsEncountered = 0;


    public static void main(String[] args) {
        
        try {

            if (args.length < 2) {
                throw new InsufficientArgumentsException("Tow arguments required");
            }

            String fileName = args[0];
            if (!fileName.endsWith(".txt")) {
                throw new InvalidFileNameException("File name must end with .txt");
            }

            String command = args[1];

            File file = new File(fileName);
            if (file.getParentFile() != null) {
                file.getParentFile().mkdirs();
            }
            if (!file.exists()) {
            file.createNewFile();
            }


            List<Book> books = readBooks(file);
            validRecords = books.size();

            if (command.matches("\\d{13}")){
                searchResults = searchByISBN(books, command);
            } else if (command.contains(":")) {
                booksAdded = addBook(books, command, file);
            } else {
                searchResults = searchByTitle(books, command);
            }

            
           
        } catch (InsufficientArgumentsException | InvalidFileNameException | MalformedBookEntryException | DuplicateISBNException e) {
            System.err.println("Error: " + e.getMessage());
            errorsEncountered++;
            logError(new File(args[0]), e.getMessage());
        } catch (IOException e) {
            System.err.println("IO Error: " + e.getMessage());
            errorsEncountered++;
            logError(new File(args[0]), e.getMessage());
        }
        catch (Exception e) {
            System.err.println("Unexpected Error: " + e.getMessage());
            errorsEncountered++;
            logError(new File(args[0]), e.getMessage());
        }
        finally {
            System.out.println("Valid records processed: " + validRecords);
            System.out.println("Search results found: " + searchResults);
            System.out.println("Books added: " + booksAdded);
            System.out.println("Errors encountered: " + errorsEncountered);
            System.out.println("Thank you for using the Library Book Tracker.");
        }
    }

    

    private static List<Book> readBooks(File file) throws IOException, MalformedBookEntryException, InvalidISBNException {
        List<Book> books = new ArrayList<>();
        try (BufferedReader reader = new BufferedReader(new FileReader(file))) {
            String line;
            while ((line = reader.readLine()) != null) {
                String[] parts = line.split(":");
                if (parts.length != 4) {
                    throw new MalformedBookEntryException("Malformed book entry: " + line);
                }
                String title = parts[0].trim(); // .trim() to remove leading and trailing whitespace
                String author = parts[1].trim();
                String isbn = parts[2].trim();
                if (!isbn.matches("\\d{13}")) { 
                    throw new InvalidISBNException("Invalid ISBN: " + isbn);
                }
                int numCopies = 0;
                try {
                    numCopies = Integer.parseInt(parts[3].trim());
                } catch (NumberFormatException e) {
                    throw new MalformedBookEntryException("Invalid number of copies: " + parts[3].trim());
                }
                books.add(new Book(title, author, isbn, numCopies));
                validRecords++;
            }
        }
        return books;
    }

    private static int searchByISBN(List<Book> books, String isbn) throws DuplicateISBNException {
    System.out.printf("%-30s %-20s %-15s %5s%n", "Title", "Author", "ISBN", "Copies");

    Book foundBook = null;
    int results = 0;
    for (Book book : books) {
        if (book.getIsbn().equals(isbn)) {
            if (foundBook != null) {
                throw new DuplicateISBNException("Duplicate ISBN found: " + isbn);
            }
            foundBook = book;
            results++;

        }
    }
    if (foundBook != null) {
        System.out.printf("%-30s %-20s %-15s %5d%n", foundBook.getTitle(), foundBook.getAuthor(), foundBook.getIsbn(), foundBook.getNumCopies());   
        searchResults++; 
    } else {
        System.out.println("No book found with ISBN: " + isbn);
    }
    return results;
}
    
    private static int searchByTitle(List<Book> books, String title) {
        System.out.printf("%-30s %-20s %-15s %5s%n", "Title", "Author", "ISBN", "Copies");
        int results = 0;
        for (Book book : books) {
            if (book.getTitle().toLowerCase().contains(title.toLowerCase())) {
                 System.out.printf("%-30s %-20s %-15s %5d%n",
                        book.getTitle(), book.getAuthor(), book.getIsbn(), book.getNumCopies());
                searchResults++;
                results++;
            }
        }
        if (results == 0) {
            System.out.println("No book found with title: " + title);
        }
        return results;
    }


    private static int addBook(List<Book> books, String record, File file) throws IOException, MalformedBookEntryException, InvalidISBNException {
        String[] parts = record.split(":");
        if (parts.length != 4) throw new MalformedBookEntryException("Malformed book entry: " + record);

        String title = parts[0].trim();
        String author = parts[1].trim();
        String isbn = parts[2].trim();
        String copies = parts[3].trim();

        if (title.isEmpty() || author.isEmpty()) throw new MalformedBookEntryException("Title and author cannot be empty");
        if (!isbn.matches("\\d{13}")) throw new InvalidISBNException("ISBN must be a 13-digit number");
        if (!copies.matches("\\d+") || Integer.parseInt(copies) <= 0)
            throw new MalformedBookEntryException("Number of copies must be greater than 0");

        books.add(new Book(title, author, isbn, Integer.parseInt(copies)));
        booksAdded++;
        Collections.sort(books, Comparator.comparing(Book::getTitle));

        BufferedWriter writer = new BufferedWriter(new FileWriter(file));
        for (Book b : books) {
            writer.write(b.toFileString());
            writer.newLine();
        }
        writer.close();

        System.out.println("Book added successfully: " + record);
        int numCopies = Integer.parseInt(copies);
        System.out.printf("%-30s %-20s %-15s %5d%n", title, author, isbn, numCopies);
        return 1;
    }

    private static void logError(File catalogFile, String message) {
        try {
            File logFile = new File(catalogFile.getParent(), "errors.log");
            DateTimeFormatter dtf = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");
            String timestamp = dtf.format(LocalDateTime.now());
            try (BufferedWriter bw = new BufferedWriter(new FileWriter(logFile, true))) {
                bw.write("[" + timestamp + "] " + message);
                bw.newLine();
            }
        } catch (IOException e) {
            System.err.println("Failed to write log.");
        }
    }
}

    

