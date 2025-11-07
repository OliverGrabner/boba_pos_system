package frontend_java.src;
import java.sql.*;

public class Application {

    private static Application instance;   // Singleton pattern

    public static Application getInstance() {
        if (instance == null) {
            instance = new Application();
        }
        return instance;
    }
    // Main components of this application

    private Connection connection;

    public Connection getDBConnection() {
        return connection;
    }

    private CashierGUI cashierView = new CashierGUI();

    private menuGuiPage managerView = new menuGuiPage();

    public CashierGUI getCashierView() {
        return cashierView;
    }

    public menuGuiPage getManagerView() {
        return managerView;
    }

    public LoginScreen loginScreen = new LoginScreen();

    public LoginScreen getLoginScreen() {
        return loginScreen;
    }

    public LoginController loginController;

    private Application() {
        try {
            Class.forName("org.postgresql.Driver");
            connection = DBUtils.getConnectionFromEnv();
        }
        catch (ClassNotFoundException ex) {
            System.out.println("PostgreSQL is not installed. System exits with error!");
            ex.printStackTrace();
            System.exit(1);
        }
        catch (SQLException ex) {
            System.out.println("PostgreSQL database is not ready. System exits with error! " + ex.getMessage());
            System.exit(2);
        }

        loginController = new LoginController(loginScreen);
    }


    public static void main(String[] args) {
        Application.getInstance().getLoginScreen().setVisible(true);
        Application.getInstance().getCashierView().setVisible(false);
        Application.getInstance().getManagerView().setVisible(false);
    }
}
