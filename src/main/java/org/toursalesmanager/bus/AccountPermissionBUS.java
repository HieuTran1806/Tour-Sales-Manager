package org.toursalesmanager.bus;

import org.toursalesmanager.dao.AccountDAO;
import org.toursalesmanager.dao.AccountPermissionDAO;
import org.toursalesmanager.dto.AccountDTO;
import org.toursalesmanager.enums.Permission;
import org.toursalesmanager.enums.Role;
import org.toursalesmanager.login.SessionManager;
import org.toursalesmanager.security.AuthorizationService;

import java.util.EnumSet;
import java.util.List;
import java.util.Set;

public class AccountPermissionBUS {
    public static final String ACTIVE_STATUS = "ACTIVE";
    public static final String INACTIVE_STATUS = "INACTIVE";

    private final AccountDAO accountDAO;
    private final AccountPermissionDAO accountPermissionDAO;

    public AccountPermissionBUS() {
        this.accountDAO = new AccountDAO();
        this.accountPermissionDAO = new AccountPermissionDAO();
    }

    public List<AccountDTO> getAllAccounts() {
        requireAdmin();
        return accountDAO.getAllAccounts();
    }

    public boolean lockStaffAccount(AccountDTO account) {
        requireAdmin();
        if (!canLockStaffAccount(account)) {
            throw new IllegalArgumentException(
                    "Chỉ có thể khóa tài khoản nhân viên đang hoạt động."
            );
        }
        return accountDAO.updateAccountStatus(
                account.getIdAccount(),
                ACTIVE_STATUS,
                INACTIVE_STATUS
        );
    }

    public boolean unlockAccount(AccountDTO account) {
        requireAdmin();
        if (!canUnlockAccount(account)) {
            throw new IllegalArgumentException(
                    "Tài khoản được chọn không ở trạng thái bị khóa."
            );
        }
        return accountDAO.updateAccountStatus(
                account.getIdAccount(),
                INACTIVE_STATUS,
                ACTIVE_STATUS
        );
    }

    public static boolean canLockStaffAccount(AccountDTO account) {
        return account != null
                && account.getRole() != Role.ADMIN
                && account.getIdStaff() != null
                && !account.getIdStaff().isBlank()
                && (account.getStatus() == null
                || ACTIVE_STATUS.equalsIgnoreCase(account.getStatus().trim()));
    }

    public static boolean canUnlockAccount(AccountDTO account) {
        return account != null
                && account.getStatus() != null
                && INACTIVE_STATUS.equalsIgnoreCase(account.getStatus().trim());
    }

    // Quyền đang có hiệu lực: quyền riêng nếu đã phân quyền, ngược lại là quyền mặc định theo vai trò
    public Set<Permission> getEffectivePermissions(AccountDTO account) {
        return AuthorizationService.resolvePermissions(account);
    }

    public boolean hasCustomPermissions(AccountDTO account) {
        if (account == null || account.getRole() == Role.ADMIN) {
            return false;
        }
        return accountPermissionDAO.getPermissions(account.getIdAccount()) != null;
    }

    public boolean savePermissions(AccountDTO account, Set<Permission> permissions) {
        requireAdmin();
        validateEditableAccount(account);

        if (permissions == null || permissions.isEmpty()) {
            throw new IllegalArgumentException(
                    "Tài khoản phải có ít nhất một quyền"
            );
        }

        return accountPermissionDAO.replacePermissions(
                account.getIdAccount(),
                EnumSet.copyOf(permissions)
        );
    }

    public boolean resetToRoleDefault(AccountDTO account) {
        requireAdmin();
        validateEditableAccount(account);
        return accountPermissionDAO.deletePermissions(account.getIdAccount());
    }

    private void validateEditableAccount(AccountDTO account) {
        if (account == null) {
            throw new IllegalArgumentException("Vui lòng chọn tài khoản");
        }
        if (account.getRole() == Role.ADMIN) {
            throw new IllegalArgumentException(
                    "Không thể thay đổi quyền của tài khoản quản trị viên"
            );
        }
    }

    private void requireAdmin() {
        if (!SessionManager.isAdmin()) {
            throw new SecurityException(
                    "Chỉ quản trị viên mới được phân quyền"
            );
        }
    }
}
