package portal.gui;

import portal.model.PortalUser;
import portal.model.UserRole;
import portal.service.AuthService;

import javax.swing.*;
import java.awt.*;
import java.util.Objects;
import java.util.concurrent.ExecutionException;

/** Login and registration screen. JDBC calls are performed by SwingWorker threads. */
public final class LoginFrame extends JFrame {
    private static final Color NAVY = new Color(23, 42, 77);
    private static final Color ACCENT = new Color(40, 105, 230);
    private static final Color CANVAS = new Color(246, 248, 252);
    private final AuthService auth;
    private final JTextField email = new JTextField();
    private final JPasswordField password = new JPasswordField();
    private final JButton signIn = new JButton("Sign in");

    public LoginFrame(AuthService auth) {
        super("Online Job Portal");
        this.auth = Objects.requireNonNull(auth);
        setDefaultCloseOperation(WindowConstants.EXIT_ON_CLOSE);
        setSize(520, 510); setResizable(false); setLocationRelativeTo(null);
        JPanel root = new JPanel(new BorderLayout()); root.setBackground(CANVAS);
        JPanel banner = new JPanel(); banner.setBackground(NAVY); banner.setLayout(new BoxLayout(banner, BoxLayout.Y_AXIS));
        banner.setBorder(BorderFactory.createEmptyBorder(28, 38, 28, 38));
        JLabel brand = new JLabel("CAREER CONNECT"); brand.setForeground(new Color(151,190,255)); brand.setFont(new Font("Segoe UI", Font.BOLD, 12));
        JLabel title = new JLabel("Find your next opportunity"); title.setForeground(Color.WHITE); title.setFont(new Font("Segoe UI", Font.BOLD, 25));
        JLabel intro = new JLabel("Sign in to continue to your job portal."); intro.setForeground(new Color(215,225,242));
        banner.add(brand); banner.add(Box.createVerticalStrut(12)); banner.add(title); banner.add(Box.createVerticalStrut(6)); banner.add(intro);
        JPanel form = new JPanel(new GridLayout(0, 1, 9, 9)); form.setBackground(Color.WHITE);
        form.setBorder(BorderFactory.createCompoundBorder(BorderFactory.createLineBorder(new Color(232,236,243)), BorderFactory.createEmptyBorder(28,38,30,38)));
        email.setPreferredSize(new Dimension(0, 40)); password.setPreferredSize(new Dimension(0, 40));
        form.add(new JLabel("Email")); form.add(email); form.add(new JLabel("Password")); form.add(password);
        JButton register = new JButton("Create account"); form.add(signIn); form.add(register);
        root.add(banner, BorderLayout.NORTH); root.add(form, BorderLayout.CENTER); setContentPane(root);
        signIn.addActionListener(e -> login()); register.addActionListener(e -> register());
        getRootPane().setDefaultButton(signIn);
    }

    private void login() {
        String enteredEmail = email.getText().trim(); char[] secret = password.getPassword();
        setBusy(true);
        new SwingWorker<PortalUser, Void>() {
            @Override protected PortalUser doInBackground() throws Exception { return auth.login(enteredEmail, secret); }
            @Override protected void done() {
                java.util.Arrays.fill(secret, '\0'); setBusy(false);
                try {
                    PortalUser user = get();
                    if (user == null) { showError("Invalid credentials or inactive account."); return; }
                    dispose(); new DashboardFrame(user).setVisible(true);
                } catch (InterruptedException ex) { Thread.currentThread().interrupt(); showError("Sign in was interrupted."); }
                catch (ExecutionException ex) { showError(userMessage(ex.getCause())); }
            }
        }.execute();
    }

    private void register() {
        JTextField name = new JTextField(), newEmail = new JTextField(), company = new JTextField();
        JPasswordField newPassword = new JPasswordField();
        JComboBox<String> role = new JComboBox<>(new String[]{"JOB_SEEKER", "EMPLOYER"});
        Object[] fields = {"Name", name, "Email", newEmail, "Password (minimum 8 characters)", newPassword, "Role", role, "Company name (employers)", company};
        if (JOptionPane.showConfirmDialog(this, fields, "Create account", JOptionPane.OK_CANCEL_OPTION) != JOptionPane.OK_OPTION) return;
        char[] secret = newPassword.getPassword();
        String enteredName=name.getText(), enteredEmail=newEmail.getText(), enteredCompany=company.getText();
        UserRole selectedRole=UserRole.parse((String) role.getSelectedItem());
        setBusy(true);
        new SwingWorker<Void, Void>() {
            @Override protected Void doInBackground() throws Exception {
                auth.register(enteredName, enteredEmail, secret, selectedRole, enteredCompany); return null;
            }
            @Override protected void done() {
                java.util.Arrays.fill(secret, '\0'); setBusy(false);
                try { get(); JOptionPane.showMessageDialog(LoginFrame.this, "Account created. You can now sign in."); }
                catch (InterruptedException ex) { Thread.currentThread().interrupt(); showError("Registration was interrupted."); }
                catch (ExecutionException ex) { showError(userMessage(ex.getCause())); }
            }
        }.execute();
    }

    private void setBusy(boolean busy) { signIn.setEnabled(!busy); signIn.setText(busy ? "Please wait…" : "Sign in"); }
    private void showError(String message) { JOptionPane.showMessageDialog(this, message, "Online Job Portal", JOptionPane.ERROR_MESSAGE); }
    private static String userMessage(Throwable error) {
        if (error instanceof IllegalArgumentException) return error.getMessage();
        System.err.println("Database operation failed: " + error);
        return "Could not complete the database operation. Check MySQL and the database settings.";
    }

    public static void applyTheme() {
        try { for (UIManager.LookAndFeelInfo info : UIManager.getInstalledLookAndFeels()) if ("Nimbus".equals(info.getName())) { UIManager.setLookAndFeel(info.getClassName()); break; } }
        catch (Exception ignored) { }
        UIManager.put("control", CANVAS); UIManager.put("Panel.background", CANVAS); UIManager.put("Label.font", new Font("Segoe UI", Font.PLAIN, 13));
        UIManager.put("Button.font", new Font("Segoe UI", Font.BOLD, 13)); UIManager.put("TextField.font", new Font("Segoe UI", Font.PLAIN, 14));
        UIManager.put("PasswordField.font", new Font("Segoe UI", Font.PLAIN, 14));
    }
}
