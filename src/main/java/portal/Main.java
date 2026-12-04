package portal;

import portal.gui.LoginFrame;
import portal.service.AuthService;
import portal.service.AuthServiceImpl;
import portal.service.UserRepository;
import portal.dao.UserDao;

import javax.swing.SwingUtilities;

/** Application entry point. Application wiring lives outside the UI. */
public final class Main {
    private Main() { }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            UserRepository users = new UserDao();
            AuthService auth = new AuthServiceImpl(users);
            LoginFrame.applyTheme();
            new LoginFrame(auth).setVisible(true);
        });
    }
}
