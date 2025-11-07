package frontend_java.src;
import javax.swing.*;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;

public class LoginController implements ActionListener {
    private LoginScreen loginScreen;

    public LoginController(LoginScreen loginScreen) {
        this.loginScreen = loginScreen;
        this.loginScreen.getBtnLogin().addActionListener(this);
    }

    @Override
    public void actionPerformed(ActionEvent e) {
        if (e.getSource() == loginScreen.getBtnLogin()) {
            String username = loginScreen.getTxtUserName().getText().trim();
            String password = loginScreen.getTxtPassword().getText().trim();
            
            if ("cashier1".equals(username) && "password".equals(password)) {
                this.loginScreen.setVisible(false);
                Application.getInstance().getCashierView().setVisible(true);
            }else if("admin".equals(username) && "root".equals(password)){
                this.loginScreen.setVisible(false);
                Application.getInstance().getManagerView().setVisible(true);
            }else{
                JOptionPane.showMessageDialog(null, "This user does not exist!");
            }
        }
    }
}
