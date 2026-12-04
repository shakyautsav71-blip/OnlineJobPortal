package portal.gui;

import portal.dao.DashboardDao;
import portal.model.PortalUser;
import portal.service.DashboardService;

import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import javax.swing.table.TableRowSorter;
import java.awt.*;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.concurrent.ExecutionException;

/** Role-aware dashboard. Every database read runs off Swing's event dispatch thread. */
public final class DashboardFrame extends JFrame {
    private static final Color NAVY = new Color(23, 42, 77);
    private static final Color CANVAS = new Color(246, 248, 252);
    private final PortalUser user;
    private final DashboardService dashboard = new DashboardService(new DashboardDao());

    public DashboardFrame(PortalUser user) {
        super("Online Job Portal | " + user.getRole().name().replace('_', ' ') + " Dashboard");
        this.user = user;
        setDefaultCloseOperation(WindowConstants.EXIT_ON_CLOSE); setMinimumSize(new Dimension(980, 640)); setSize(1180, 760); setLocationRelativeTo(null);
        JPanel header = new JPanel(new BorderLayout()); header.setBackground(NAVY); header.setBorder(BorderFactory.createEmptyBorder(18,26,18,26));
        JLabel title = new JLabel(user.getRole().name().replace('_',' ') + " Dashboard  ·  Welcome, " + user.getName()); title.setForeground(Color.WHITE); title.setFont(new Font("Segoe UI", Font.BOLD, 21));
        JButton logout = new JButton("Log out"); logout.addActionListener(e -> { dispose(); new LoginFrame(new portal.service.AuthServiceImpl(new portal.dao.UserDao())).setVisible(true); });
        header.add(title, BorderLayout.CENTER); header.add(logout, BorderLayout.EAST);
        JTabbedPane tabs = new JTabbedPane(); tabs.setFont(new Font("Segoe UI", Font.BOLD, 13));
        for (String section : user.getDashboardSections()) tabs.addTab(section, createTableTab(section));
        JPanel content = new JPanel(new BorderLayout()); content.setBackground(CANVAS); content.add(tabs);
        add(header, BorderLayout.NORTH); add(content, BorderLayout.CENTER);
    }

    private JPanel createTableTab(String section) {
        JPanel panel = new JPanel(new BorderLayout(12,12)); panel.setBorder(BorderFactory.createEmptyBorder(16,18,14,18));
        DefaultTableModel model = new DefaultTableModel() { @Override public boolean isCellEditable(int row, int column) { return false; } };
        JTable table = new JTable(model); table.setRowHeight(30); table.setFillsViewportHeight(true); table.getTableHeader().setReorderingAllowed(false);
        JTextField search = new JTextField(); JButton refresh = new JButton("Refresh");
        JPanel top = new JPanel(new BorderLayout(8,0)); top.add(new JLabel("Search  "), BorderLayout.WEST); top.add(search, BorderLayout.CENTER); top.add(refresh, BorderLayout.EAST);
        panel.add(top, BorderLayout.NORTH); panel.add(new JScrollPane(table), BorderLayout.CENTER);
        Runnable load = () -> {
            refresh.setEnabled(false);
            new SwingWorker<DashboardDao.TableData, Void>() {
                @Override protected DashboardDao.TableData doInBackground() throws Exception { return dashboard.load(section, user); }
                @Override protected void done() {
                    refresh.setEnabled(true);
                    try {
                        DashboardDao.TableData data = get(); model.setRowCount(0); model.setColumnCount(0);
                        for (String column : data.columns()) model.addColumn(column);
                        for (Object[] row : data.rows()) model.addRow(row);
                    } catch (InterruptedException ex) { Thread.currentThread().interrupt(); showError("Loading was interrupted."); }
                    catch (ExecutionException ex) { showError("Could not load this section. Check the database connection and schema."); System.err.println("Dashboard load failed: " + ex.getCause()); }
                }
            }.execute();
        };
        refresh.addActionListener(e -> load.run());
        JPanel actions = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        for(String action: actionsFor(section)) {
            JButton button = new JButton(action);
            button.addActionListener(e -> performAction(section, action, table, model, load, button));
            actions.add(button);
        }
        if(actions.getComponentCount()>0) panel.add(actions,BorderLayout.SOUTH);
        search.getDocument().addDocumentListener(new javax.swing.event.DocumentListener() {
            private void filter() { TableRowSorter<DefaultTableModel> sorter = new TableRowSorter<>(model); table.setRowSorter(sorter); String term = search.getText().trim(); sorter.setRowFilter(term.isEmpty() ? null : RowFilter.regexFilter("(?i)" + java.util.regex.Pattern.quote(term))); }
            public void insertUpdate(javax.swing.event.DocumentEvent e) { filter(); }
            public void removeUpdate(javax.swing.event.DocumentEvent e) { filter(); }
            public void changedUpdate(javax.swing.event.DocumentEvent e) { filter(); }
        });
        load.run(); return panel;
    }

    private String[] actionsFor(String section) {
        return switch (section) {
            case "Search Jobs" -> new String[]{"Apply"};
            case "My Jobs" -> new String[]{"Post job","Close job","Delete job"};
            case "Jobs" -> new String[]{"Set job status","Delete job"};
            case "Applications" -> new String[]{"Set application status"};
            case "Users" -> new String[]{"Set user status","Delete user"};
            case "Profile" -> new String[]{"Update profile"};
            case "Messages" -> new String[]{"Send message"};
            case "Settings" -> new String[]{"Update setting"};
            default -> new String[0];
        };
    }

    private void performAction(String section,String action,JTable table,DefaultTableModel model,Runnable reload,JButton actionButton) {
        Map<String,String> values = new LinkedHashMap<>();
        try {
            if(action.equals("Apply")) {
                values.put("Job ID", input("Job ID")); values.put("Cover letter", input("Cover letter (optional)"));
            } else if(action.equals("Post job")) {
                for(String label:new String[]{"Title","Description","Requirements","Skills","Salary","Location","Job type","Experience","Deadline (YYYY-MM-DD)"}) values.put(label,input(label));
            } else if(action.equals("Update profile")) {
                for(String label:new String[]{"Phone","Address","Skills","Education","Experience","Resume path"}) values.put(label,input(label));
            } else if(action.equals("Send message")) {
                for(String label:new String[]{"Recipient user ID","Subject","Message"}) values.put(label,input(label));
            } else if(action.equals("Update setting")) {
                int row=table.getSelectedRow(); if(row<0) throw new IllegalArgumentException("Select a setting first.");
                values.put("Setting name",String.valueOf(model.getValueAt(table.convertRowIndexToModel(row),0))); values.put("New value",input("New value"));
            } else {
                int row=table.getSelectedRow(); if(row<0) throw new IllegalArgumentException("Select a row first.");
                values.put("ID",String.valueOf(model.getValueAt(table.convertRowIndexToModel(row),0)));
                if(action.equals("Set job status")) values.put("Status",choose("Job status",new String[]{"APPROVED","REJECTED","CLOSED"}));
                if(action.equals("Set application status")) values.put("Status",choose("Application status",new String[]{"APPLIED","UNDER_REVIEW","SHORTLISTED","INTERVIEW","SELECTED","REJECTED"}));
                if(action.equals("Set user status")) values.put("Status",choose("Account status",new String[]{"ACTIVE","SUSPENDED"}));
            }
            if(action.startsWith("Delete") && JOptionPane.showConfirmDialog(this,"Delete this selected record?","Confirm deletion",JOptionPane.YES_NO_OPTION)!=JOptionPane.YES_OPTION) return;
        } catch(IllegalArgumentException ex) { if(ex.getMessage()!=null&&!ex.getMessage().equals("Cancelled")) showError(ex.getMessage()); return; }
        for(String value:values.values()) if(value==null) return;
        actionButton.setEnabled(false);
        new SwingWorker<Void,Void>() {
            @Override protected Void doInBackground() throws Exception { dashboard.perform(section,action,user,values); return null; }
            @Override protected void done() {
                actionButton.setEnabled(true);
                try { get(); JOptionPane.showMessageDialog(DashboardFrame.this,"Action completed successfully."); reload.run(); }
                catch(InterruptedException ex) { Thread.currentThread().interrupt(); showError("Operation was interrupted."); }
                catch(ExecutionException ex) { Throwable cause=ex.getCause(); showError(cause instanceof IllegalArgumentException?cause.getMessage():"Could not complete the database operation. Check the database connection."); System.err.println("Dashboard action failed: "+cause); }
            }
        }.execute();
    }

    private String input(String prompt) {
        String value=JOptionPane.showInputDialog(this,prompt);
        if(value==null) throw new IllegalArgumentException("Cancelled");
        return value;
    }
    private String choose(String prompt,String[] options) {
        Object choice=JOptionPane.showInputDialog(this,prompt,prompt,JOptionPane.QUESTION_MESSAGE,null,options,options[0]);
        if(choice==null) throw new IllegalArgumentException("Cancelled");
        return choice.toString();
    }

    private void showError(String message) { JOptionPane.showMessageDialog(this, message, "Online Job Portal", JOptionPane.ERROR_MESSAGE); }
}
