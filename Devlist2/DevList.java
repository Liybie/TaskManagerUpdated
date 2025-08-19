import javax.swing.*;                       // Provides Swing components (JFrame, JButton, JTable, etc.) for building the GUI
import javax.swing.table.*;                 // Provides classes for working with tables (JTable, DefaultTableModel, etc.)
import java.awt.*;                          // Provides classes for graphics, layouts, colors, and fonts
import java.util.*;                         // Provides utility classes (ArrayList, HashMap, etc.)
import java.util.List;                      // Explicitly imports the List interface (from java.util)
import java.time.*;                         // Provides modern date/time API (LocalDate, LocalTime, LocalDateTime, etc.)
import java.util.Stack;                     // Provides the Stack class (LIFO structure, useful for undo/redo operations)
import java.util.PriorityQueue;             // Provides the PriorityQueue class (FIFO but ordered by priority instead of insertion order)
import java.util.Comparator;                // Provides the Comparator interface (used to define custom sorting logic, e.g., for PriorityQueue)
import com.toedter.calendar.JDateChooser;   // From JCalendar.jar (used for date picker in +Task dialog)

public class DevList extends JFrame {

    // ==== UI Components ====
    private DefaultTableModel model;          // Table model for active tasks
    private JTable table;                     // Main task table
    private JLabel statsLabel;                // Shows task statistics

    private DefaultTableModel finishedModel;  // Table model for finished tasks
    private JFrame finishedFrame;             // Separate window for finished tasks

    // ==== Task Counters ====
    private int completed = 0, inProgress = 0;

    // ==== Task ID Support ====
    private int taskCounter = 1; // unique ID generator

    // ==== Data Structures ====
    private Stack<Vector> taskStack = new Stack<>();            // LIFO for tasks (date added)
    private PriorityQueue<Vector> priorityQueue;                // Min-Heap for tasks (priority)
    private LinkedList<Vector> taskList = new LinkedList<>();   // LinkedList for tasks (dynamic list na sya guys mababaliw nako)

    /* Initialize App */
    public DevList() {
        super("DevList");

        // Setup Priority Queue (High > Medium > Low)
        List<String> order = Arrays.asList("High", "Medium", "Low");
        priorityQueue = new PriorityQueue<>(Comparator.comparingInt(a -> order.indexOf(a.get(5).toString())));

        setupFrame();           // Setup JFrame properties
        setupTopPanel();        // Setup the top UI panel (logo, stats, buttons)
        setupTable();           // Setup task table panel
        setupFinishedFrame();   // Prepare separate finished-task frame
        updateStats();          // Initialize stats display
    }

    // ==== Frame Setup ====
    private void setupFrame() {
        setSize(950, 600);
        setDefaultCloseOperation(EXIT_ON_CLOSE);
        setLayout(new BorderLayout(10, 10));
    }

    // ==== Top Panel Setup ====
    private void setupTopPanel() {
        JPanel top = new JPanel(new BorderLayout(10, 10));

        //  Left Section Logo + Stats 
        JPanel leftPanel = new JPanel();
        leftPanel.setLayout(new BoxLayout(leftPanel, BoxLayout.Y_AXIS));

        // Logo
        JLabel logo = new JLabel("DevList");
        leftPanel.add(logo);

        // Stats
        statsLabel = new JLabel();
        leftPanel.add(statsLabel);

        top.add(leftPanel, BorderLayout.WEST);

        // Right Panel (Buttons & Sorting Options) 
        top.add(createRightPanel(), BorderLayout.EAST);

        add(top, BorderLayout.NORTH);
    }

    /* Right-side panel for buttons and sorting */
    private JPanel createRightPanel() {
        JPanel right = new JPanel(new GridLayout(3, 1, 5, 5));

        //  Buttons Panel 
        JPanel btnPanel = new JPanel();
        JButton newBtn = new JButton("+ NEW");
        newBtn.addActionListener(e -> openCustomTaskDialog());  // + Task dialog with date picker

        JButton finishedBtn = new JButton("COMPLETED");
        finishedBtn.addActionListener(e -> {
            // === ERROR HANDLING ===
            if (finishedModel.getRowCount() == 0) {
                JOptionPane.showMessageDialog(this, "No completed tasks yet!", "Info", JOptionPane.INFORMATION_MESSAGE);
            } else {
                finishedFrame.setVisible(true);
            }
        });

        btnPanel.add(newBtn);
        btnPanel.add(finishedBtn);

        //  Sorting Panel 
        JPanel sortPanel = new JPanel();
        JButton sortDate = new JButton("Sort by Date Added (Stack)");
        sortDate.addActionListener(e -> sortByStackOrder());
        JButton sortPri = new JButton("Sort by Priority (Queue)");
        sortPri.addActionListener(e -> sortByPriorityQueue());

        sortPanel.add(new JLabel("Sort By:"));
        sortPanel.add(sortDate);
        sortPanel.add(sortPri);

        right.add(btnPanel);
        right.add(sortPanel);

        return right;
    }

    // ==== Task Table Setup ====
    private void setupTable() {
        // Added "Due Date" column
        String[] cols = {"Status", "Task Name", "Description", "Date Added", "Due Date", "Priority", "ID"};
        model = new DefaultTableModel(cols, 0) {
            public Class<?> getColumnClass(int c) { return c == 0 ? Boolean.class : String.class; }
            public boolean isCellEditable(int r, int c) { return c != 6; } // ID not editable
        };

        table = new JTable(model);
        table.setRowHeight(28);
        table.setFillsViewportHeight(true);

        // Hide ID column
        TableColumn idCol = table.getColumnModel().getColumn(6);
        table.removeColumn(idCol);

        // Checkbox listener for completion
        model.addTableModelListener(e -> {
            if (e.getColumn() == 0) {
                boolean checked = (Boolean) model.getValueAt(e.getFirstRow(), 0);
                if (checked) {
                    moveToFinished(e.getFirstRow());
                }
            }
        });

        add(new JScrollPane(table), BorderLayout.CENTER);
    }

    // ==== Finished Task Frame ====
    private void setupFinishedFrame() {
        // Added "Due Date" here also
        finishedModel = new DefaultTableModel(new String[]{"Task Name", "Description", "Date Added", "Due Date", "Priority", "ID"}, 0);
        JTable finishedTable = new JTable(finishedModel);
        finishedTable.setRowHeight(25);

        // Hide ID column
        TableColumn idCol = finishedTable.getColumnModel().getColumn(5);
        finishedTable.removeColumn(idCol);

        finishedFrame = new JFrame("Completed Tasks");
        finishedFrame.setSize(600, 400);
        finishedFrame.add(new JScrollPane(finishedTable));
        finishedFrame.setLocationRelativeTo(this);
    }

    // ==== Move to Finished ====
    private void moveToFinished(int row) {
        Object[] data = new Object[6];
        data[0] = model.getValueAt(row, 1); // Task Name
        data[1] = model.getValueAt(row, 2); // Description
        data[2] = model.getValueAt(row, 3); // Date Added
        data[3] = model.getValueAt(row, 4); // Due Date
        data[4] = model.getValueAt(row, 5); // Priority
        data[5] = model.getValueAt(row, 6); // ID
        finishedModel.addRow(data);

        // Remove from active table
        Vector removedRow = (Vector) ((DefaultTableModel) table.getModel()).getDataVector().get(row);
        taskList.remove(removedRow);   // Remove from LinkedList
        taskStack.remove(removedRow);  // Remove from Stack
        priorityQueue.remove(removedRow); // Remove from PriorityQueue
        model.removeRow(row);

        completed++;
        inProgress--;
        updateStats();
    }

    // ==== Custom Task Dialog ( JDateChooser) ====
    private void openCustomTaskDialog() {
        JPanel panel = new JPanel(new GridLayout(0, 1, 5, 5));
        JTextField nameF = new JTextField(), descF = new JTextField();
        JComboBox<String> prioBox = new JComboBox<>(new String[]{"Low","Medium","High"});

        // Date chooser for due date
        JDateChooser dateChooser = new JDateChooser();
        dateChooser.setMinSelectableDate(new Date());  // Restrictions to today or future galeengg

        panel.add(new JLabel("Task Name:")); panel.add(nameF);
        panel.add(new JLabel("Description:")); panel.add(descF);
        panel.add(new JLabel("Priority:")); panel.add(prioBox);
        panel.add(new JLabel("Due Date:")); panel.add(dateChooser);

        // When user clicks OK
        if (JOptionPane.showConfirmDialog(this, panel, "Add Custom Task",
                JOptionPane.OK_CANCEL_OPTION) == JOptionPane.OK_OPTION) {

            // === ERROR HANDLING ===
            if (nameF.getText().trim().isEmpty()) {
                JOptionPane.showMessageDialog(this, "Task name cannot be empty!", "Error", JOptionPane.ERROR_MESSAGE);
                return; 
            }
            if (descF.getText().trim().isEmpty()) {
                JOptionPane.showMessageDialog(this, "Description cannot be empty!", "Error", JOptionPane.ERROR_MESSAGE);
                return; 
            }
            if (dateChooser.getDate() == null) {
                JOptionPane.showMessageDialog(this, "Please select a due date!", "Error", JOptionPane.ERROR_MESSAGE);
                return; 
            }

            // Format date into yyyy-MM-dd
            String dueDate = new java.text.SimpleDateFormat("yyyy-MM-dd").format(dateChooser.getDate());

            addTaskToTable(nameF.getText(), descF.getText(), prioBox.getSelectedItem().toString(), dueDate);
        }
    }

    // ==== Add Task Helper ( This is part of the Due Date Jdate chooser from the jar) ====
    private void addTaskToTable(String name, String desc, String priority, String dueDate) {
        String added = LocalDate.now().toString();
        int id = taskCounter++;

        Vector row = new Vector(Arrays.asList(false, name, desc, added, dueDate, priority, id));

        // Add to JTable
        model.addRow(row);

        // Pushes to stack, queue, and linked list
        taskStack.push(row);
        priorityQueue.add(row);
        taskList.add(row);

        inProgress++;
        updateStats();
    }

    // ==== Sorting with Stack ====
    private void sortByStackOrder() {
        model.setRowCount(0);
        // Pop all tasks (LIFO )
        Stack<Vector> temp = new Stack<>();
        while (!taskStack.isEmpty()) temp.push(taskStack.pop()); // reverse to maintain order

        while (!temp.isEmpty()) {
            Vector row = temp.pop();
            model.addRow(row);
            taskStack.push(row); 
        }
    }

    // ==== Sorting with Priority Queue ====
    private void sortByPriorityQueue() {
        model.setRowCount(0);
        PriorityQueue<Vector> temp = new PriorityQueue<>(priorityQueue.comparator());
        temp.addAll(priorityQueue);

        while (!temp.isEmpty()) {
            Vector row = temp.poll();
            model.addRow(row);
        }
    }

    // ==== Update Stats ====
    private void updateStats() {
        statsLabel.setText("Tasks: "+model.getRowCount()+" | Completed: "+completed+" | In Progress: "+inProgress);
    }

    // ==== Main Method ====
    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> new DevList().setVisible(true));
    }
}
