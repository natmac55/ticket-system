import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import javax.swing.text.AbstractDocument;
import javax.swing.text.AttributeSet;
import javax.swing.text.BadLocationException;
import javax.swing.text.DocumentFilter;
import java.awt.*;
import java.awt.event.ActionEvent;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;

public class TicketForm extends JFrame {

    private static final String DATABASE_URL = "jdbc:sqlite:ticket_database.db";

    private JTextField subjectField;
    private JTextArea descriptionArea;
    private JComboBox<String> categoryBox;
    private JLabel messageLabel;

    private JTable ticketTable;
    private DefaultTableModel ticketTableModel;
    private JTextField searchField;

    public TicketForm() {
        setTitle("Ticketing Platform");
        setSize(1000, 550);
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setLocationRelativeTo(null);

        JTabbedPane tabbedPane = new JTabbedPane();
        tabbedPane.addTab("Submit Ticket", createSubmitTicketPanel());
        tabbedPane.addTab("View Tickets", createViewTicketsPanel());

        add(tabbedPane);

        loadTickets();
    }

    private JPanel createSubmitTicketPanel() {
        JPanel mainPanel = new JPanel(new BorderLayout(10, 10));
        mainPanel.setBorder(
                BorderFactory.createEmptyBorder(20, 20, 20, 20)
        );

        JLabel titleLabel = new JLabel("Support Ticket Form");
        titleLabel.setFont(new Font("Arial", Font.BOLD, 22));

        JLabel instructionLabel =
                new JLabel("Enter the details of your support request below.");

        JPanel headerPanel = new JPanel(new GridLayout(2, 1));
        headerPanel.add(titleLabel);
        headerPanel.add(instructionLabel);

        mainPanel.add(headerPanel, BorderLayout.NORTH);

        JPanel formPanel = new JPanel(new GridLayout(6, 1, 5, 5));

        JLabel subjectLabel = new JLabel("Subject:");
        subjectField = new JTextField();
        setCharacterLimit(subjectField, 140);

        JLabel descriptionLabel = new JLabel("Description:");
        descriptionArea = new JTextArea(6, 20);
        descriptionArea.setLineWrap(true);
        descriptionArea.setWrapStyleWord(true);

        JLabel categoryLabel = new JLabel("Category:");
        categoryBox = new JComboBox<>(new String[]{
                "Select category",
                "Technical Issue",
                "Account Support",
                "General Enquiry"
        });

        formPanel.add(subjectLabel);
        formPanel.add(subjectField);
        formPanel.add(descriptionLabel);
        formPanel.add(new JScrollPane(descriptionArea));
        formPanel.add(categoryLabel);
        formPanel.add(categoryBox);

        mainPanel.add(formPanel, BorderLayout.CENTER);

        JButton submitButton = new JButton("Submit Ticket");
        submitButton.addActionListener(this::submitTicket);

        messageLabel = new JLabel(" ");
        messageLabel.setFont(new Font("Arial", Font.BOLD, 12));

        JPanel bottomPanel = new JPanel(new GridLayout(2, 1, 5, 5));
        bottomPanel.add(submitButton);
        bottomPanel.add(messageLabel);

        mainPanel.add(bottomPanel, BorderLayout.SOUTH);

        return mainPanel;
    }

    private JPanel createViewTicketsPanel() {
        JPanel mainPanel = new JPanel(new BorderLayout(10, 10));
        mainPanel.setBorder(
                BorderFactory.createEmptyBorder(20, 20, 20, 20)
        );

        JLabel titleLabel = new JLabel("Stored Tickets");
        titleLabel.setFont(new Font("Arial", Font.BOLD, 22));

        searchField = new JTextField(25);

        JButton searchButton = new JButton("Search");
        searchButton.addActionListener(event -> searchTickets());

        JButton clearSearchButton = new JButton("Clear Search");
        clearSearchButton.addActionListener(event -> {
            searchField.setText("");
            loadTickets();
        });

        JPanel searchPanel = new JPanel(new FlowLayout(FlowLayout.LEFT));
        searchPanel.add(new JLabel("Search:"));
        searchPanel.add(searchField);
        searchPanel.add(searchButton);
        searchPanel.add(clearSearchButton);

        JPanel topPanel = new JPanel(new BorderLayout());
        topPanel.add(titleLabel, BorderLayout.NORTH);
        topPanel.add(searchPanel, BorderLayout.SOUTH);

        String[] columns = {
                "Ticket ID",
                "Subject",
                "Description",
                "Category",
                "Status",
                "Created At"
        };

        ticketTableModel = new DefaultTableModel(columns, 0);
        ticketTable = new JTable(ticketTableModel);
        ticketTable.setFillsViewportHeight(true);
        ticketTable.setSelectionMode(
                ListSelectionModel.SINGLE_SELECTION
        );

        JScrollPane scrollPane = new JScrollPane(ticketTable);

        JButton refreshButton =
                new JButton("Refresh Tickets");
        refreshButton.addActionListener(
                event -> loadTickets()
        );

        JButton closeButton =
                new JButton("Close Selected Ticket");
        closeButton.addActionListener(
                event -> closeSelectedTicket()
        );

        JButton archiveButton =
                new JButton("Archive Selected Ticket");
        archiveButton.addActionListener(
                event -> archiveSelectedTicket()
        );

        JPanel buttonPanel =
                new JPanel(new FlowLayout(FlowLayout.LEFT));

        buttonPanel.add(refreshButton);
        buttonPanel.add(closeButton);
        buttonPanel.add(archiveButton);

        mainPanel.add(topPanel, BorderLayout.NORTH);
        mainPanel.add(scrollPane, BorderLayout.CENTER);
        mainPanel.add(buttonPanel, BorderLayout.SOUTH);

        return mainPanel;
    }

    private void submitTicket(ActionEvent event) {
        String subject = subjectField.getText().trim();
        String description = descriptionArea.getText().trim();
        String category = (String) categoryBox.getSelectedItem();

        if (!validateTicketInput(subject, description, category)) {
            return;
        }

        int categoryId = getCategoryId(category);

        if (categoryId == 0) {
            messageLabel.setText("Invalid category selected.");
            return;
        }

        boolean saved =
                saveTicketToDatabase(
                        subject,
                        description,
                        categoryId
                );

        if (saved) {
            messageLabel.setText(
                    "Ticket submitted and saved successfully."
            );

            subjectField.setText("");
            descriptionArea.setText("");
            categoryBox.setSelectedIndex(0);

            loadTickets();

        } else {
            messageLabel.setText(
                    "Database error: ticket was not saved."
            );
        }
    }

    private boolean validateTicketInput(
            String subject,
            String description,
            String category
    ) {

        if (subject == null || subject.isEmpty()) {
            messageLabel.setText(
                    "Please enter a ticket subject."
            );
            return false;
        }

        if (subject.length() < 5) {
            messageLabel.setText(
                    "Subject must be at least 5 characters long."
            );
            return false;
        }

        if (description == null || description.isEmpty()) {
            messageLabel.setText(
                    "Please enter a ticket description."
            );
            return false;
        }

        if (description.length() < 10) {
            messageLabel.setText(
                    "Description must be at least 10 characters long."
            );
            return false;
        }

        if (category == null ||
                "Select category".equals(category)) {

            messageLabel.setText(
                    "Please select a category."
            );
            return false;
        }

        return true;
    }

    private int getCategoryId(String category) {
        if ("Technical Issue".equals(category)) {
            return 1;
        } else if ("Account Support".equals(category)) {
            return 2;
        } else if ("General Enquiry".equals(category)) {
            return 3;
        } else {
            return 0;
        }
    }

    private boolean saveTicketToDatabase(
            String subject,
            String description,
            int categoryId
    ) {

        String sql =
                "INSERT INTO tickets " +
                        "(user_id, category_id, status_id, subject, description) " +
                        "VALUES (?, ?, ?, ?, ?)";

        try (
                Connection connection =
                        DriverManager.getConnection(DATABASE_URL);

                PreparedStatement statement =
                        connection.prepareStatement(sql)
        ) {

            statement.setInt(1, 1);

            statement.setInt(2, categoryId);

            statement.setInt(3, 1);

            statement.setString(4, subject);
            statement.setString(5, description);

            statement.executeUpdate();

            return true;

        } catch (SQLException e) {
            e.printStackTrace();
            return false;
        }
    }

    private void loadTickets() {
        if (ticketTableModel == null) {
            return;
        }

        ticketTableModel.setRowCount(0);

        String sql =
                "SELECT " +
                        "t.ticket_id, " +
                        "t.subject, " +
                        "t.description, " +
                        "c.category_name, " +
                        "s.status_name, " +
                        "t.created_at " +
                        "FROM tickets t " +
                        "LEFT JOIN categories c " +
                        "ON t.category_id = c.category_id " +
                        "LEFT JOIN status s " +
                        "ON t.status_id = s.status_id " +
                        "ORDER BY t.ticket_id DESC";

        try (
                Connection connection =
                        DriverManager.getConnection(DATABASE_URL);

                PreparedStatement statement =
                        connection.prepareStatement(sql);

                ResultSet resultSet =
                        statement.executeQuery()
        ) {

            while (resultSet.next()) {
                addTicketRow(resultSet);
            }

        } catch (SQLException e) {
            e.printStackTrace();

            JOptionPane.showMessageDialog(
                    this,
                    "Database error: tickets could not be loaded.",
                    "Database Error",
                    JOptionPane.ERROR_MESSAGE
            );
        }
    }

    private void searchTickets() {
        String searchTerm = searchField.getText().trim();

        if (searchTerm.isEmpty()) {
            loadTickets();
            return;
        }

        ticketTableModel.setRowCount(0);

        String sql =
                "SELECT " +
                        "t.ticket_id, " +
                        "t.subject, " +
                        "t.description, " +
                        "c.category_name, " +
                        "s.status_name, " +
                        "t.created_at " +
                        "FROM tickets t " +
                        "LEFT JOIN categories c " +
                        "ON t.category_id = c.category_id " +
                        "LEFT JOIN status s " +
                        "ON t.status_id = s.status_id " +
                        "WHERE t.subject LIKE ? " +
                        "OR t.description LIKE ? " +
                        "ORDER BY t.ticket_id DESC";

        try (
                Connection connection =
                        DriverManager.getConnection(DATABASE_URL);

                PreparedStatement statement =
                        connection.prepareStatement(sql)
        ) {

            statement.setString(
                    1,
                    "%" + searchTerm + "%"
            );

            statement.setString(
                    2,
                    "%" + searchTerm + "%"
            );

            try (
                    ResultSet resultSet =
                            statement.executeQuery()
            ) {

                while (resultSet.next()) {
                    addTicketRow(resultSet);
                }
            }

        } catch (SQLException e) {
            e.printStackTrace();

            JOptionPane.showMessageDialog(
                    this,
                    "Database error: tickets could not be searched.",
                    "Database Error",
                    JOptionPane.ERROR_MESSAGE
            );
        }
    }

    private void addTicketRow(
            ResultSet resultSet
    ) throws SQLException {

        Object[] row = {
                resultSet.getInt("ticket_id"),
                resultSet.getString("subject"),
                resultSet.getString("description"),
                resultSet.getString("category_name"),
                resultSet.getString("status_name"),
                resultSet.getString("created_at")
        };

        ticketTableModel.addRow(row);
    }

    private int getSelectedTicketId() {
        int selectedRow = ticketTable.getSelectedRow();

        if (selectedRow == -1) {
            JOptionPane.showMessageDialog(
                    this,
                    "Please select a ticket first.",
                    "No Ticket Selected",
                    JOptionPane.WARNING_MESSAGE
            );

            return -1;
        }

        Object ticketIdValue =
                ticketTableModel.getValueAt(selectedRow, 0);

        return Integer.parseInt(
                ticketIdValue.toString()
        );
    }

    private void closeSelectedTicket() {
        int ticketId = getSelectedTicketId();

        if (ticketId == -1) {
            return;
        }

        int confirm =
                JOptionPane.showConfirmDialog(
                        this,
                        "Close ticket ID " + ticketId + "?",
                        "Confirm Close",
                        JOptionPane.YES_NO_OPTION
                );

        if (confirm != JOptionPane.YES_OPTION) {
            return;
        }

        boolean updated =
                updateTicketStatus(ticketId, 4);

        if (updated) {
            JOptionPane.showMessageDialog(
                    this,
                    "Ticket closed successfully.",
                    "Ticket Closed",
                    JOptionPane.INFORMATION_MESSAGE
            );

            loadTickets();

        } else {
            JOptionPane.showMessageDialog(
                    this,
                    "Database error: ticket could not be closed.",
                    "Database Error",
                    JOptionPane.ERROR_MESSAGE
            );
        }
    }

    private boolean updateTicketStatus(
            int ticketId,
            int statusId
    ) {

        String sql =
                "UPDATE tickets " +
                        "SET status_id = ?, " +
                        "updated_at = CURRENT_TIMESTAMP " +
                        "WHERE ticket_id = ?";

        try (
                Connection connection =
                        DriverManager.getConnection(DATABASE_URL);

                PreparedStatement statement =
                        connection.prepareStatement(sql)
        ) {

            statement.setInt(1, statusId);
            statement.setInt(2, ticketId);

            int rowsUpdated =
                    statement.executeUpdate();

            return rowsUpdated > 0;

        } catch (SQLException e) {
            e.printStackTrace();
            return false;
        }
    }

    private void archiveSelectedTicket() {
        int ticketId = getSelectedTicketId();

        if (ticketId == -1) {
            return;
        }

        int confirm =
                JOptionPane.showConfirmDialog(
                        this,
                        "Archive closed ticket ID " +
                                ticketId + "?",
                        "Confirm Archive",
                        JOptionPane.YES_NO_OPTION
                );

        if (confirm != JOptionPane.YES_OPTION) {
            return;
        }

        boolean archived =
                archiveTicketInDatabase(ticketId);

        if (archived) {
            JOptionPane.showMessageDialog(
                    this,
                    "Ticket archived successfully.",
                    "Ticket Archived",
                    JOptionPane.INFORMATION_MESSAGE
            );

            loadTickets();

        } else {
            JOptionPane.showMessageDialog(
                    this,
                    "Ticket could not be archived. " +
                            "Only closed tickets can be archived.",
                    "Archive Failed",
                    JOptionPane.WARNING_MESSAGE
            );
        }
    }

    private boolean archiveTicketInDatabase(
            int ticketId
    ) {

        String archiveSql =
                "INSERT INTO tickets_closed " +
                        "(ticket_id, user_id, category_id, status_id, " +
                        "subject, description, created_at, updated_at) " +
                        "SELECT ticket_id, user_id, category_id, status_id, " +
                        "subject, description, created_at, updated_at " +
                        "FROM tickets " +
                        "WHERE ticket_id = ? " +
                        "AND status_id = 4";

        String removeSql =
                "DELETE FROM tickets " +
                        "WHERE ticket_id = ? " +
                        "AND status_id = 4";

        try (
                Connection connection =
                        DriverManager.getConnection(DATABASE_URL)
        ) {

            connection.setAutoCommit(false);

            try (
                    PreparedStatement archiveStatement =
                            connection.prepareStatement(
                                    archiveSql
                            );

                    PreparedStatement removeStatement =
                            connection.prepareStatement(
                                    removeSql
                            )
            ) {

                archiveStatement.setInt(1, ticketId);

                int rowsArchived =
                        archiveStatement.executeUpdate();

                if (rowsArchived == 0) {
                    connection.rollback();
                    return false;
                }

                removeStatement.setInt(1, ticketId);

                int rowsRemoved =
                        removeStatement.executeUpdate();

                if (rowsRemoved == 0) {
                    connection.rollback();
                    return false;
                }

                connection.commit();

                return true;

            } catch (SQLException e) {
                connection.rollback();
                throw e;
            }

        } catch (SQLException e) {
            e.printStackTrace();
            return false;
        }
    }

    private void setCharacterLimit(
            JTextField textField,
            int limit
    ) {

        ((AbstractDocument) textField
                .getDocument())
                .setDocumentFilter(
                        new DocumentFilter() {

                            @Override
                            public void insertString(
                                    FilterBypass fb,
                                    int offset,
                                    String string,
                                    AttributeSet attr
                            ) throws BadLocationException {

                                if (string == null) {
                                    return;
                                }

                                if (
                                        fb.getDocument().getLength()
                                                + string.length()
                                                <= limit
                                ) {

                                    super.insertString(
                                            fb,
                                            offset,
                                            string,
                                            attr
                                    );
                                }
                            }

                            @Override
                            public void replace(
                                    FilterBypass fb,
                                    int offset,
                                    int length,
                                    String text,
                                    AttributeSet attrs
                            ) throws BadLocationException {

                                if (text == null) {
                                    return;
                                }

                                int currentLength =
                                        fb.getDocument().getLength();

                                int newLength =
                                        currentLength
                                                - length
                                                + text.length();

                                if (newLength <= limit) {
                                    super.replace(
                                            fb,
                                            offset,
                                            length,
                                            text,
                                            attrs
                                    );
                                }
                            }
                        });
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            TicketForm form =
                    new TicketForm();

            form.setVisible(true);
        });
    }
}